
import java.io.Console;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.Instant;
import java.util.*;

// Console interface of the appointment tracking system (inputs, menus and staff access)
public class Main {
    static Scanner in = new Scanner(System.in);
    // Staff member currently signed in
    static Staff actor;

    // Initialization of the DB classes
    static ClinicalLocationDB clinicDB = new ClinicalLocationDB();
    static MedicalSpecialtyDB specialtyDB = new MedicalSpecialtyDB();
    static ResourceDB resourceDB = new ResourceDB();
    static HealthcareProfessionalDB professionalDB = new HealthcareProfessionalDB();
    static PatientDB patientDB = new PatientDB();
    static ClinicalRecordDB recordDB = new ClinicalRecordDB();
    static ScheduleDB scheduleDB = new ScheduleDB();
    static ReferralDB referralDB = new ReferralDB();
    static AppointmentDB appointmentDB = new AppointmentDB();
    static ConsultationDB consultationDB = new ConsultationDB();
    static WaitlistDB waitlistDB = new WaitlistDB();

    // Initialization of the controllers using the same DB instances
    static ReferralController referrals = new ReferralController(referralDB, appointmentDB);
    static BookingController booking = new BookingController(patientDB, scheduleDB, appointmentDB, resourceDB, referrals, waitlistDB);
    static RescheduleController reschedule = new RescheduleController(scheduleDB, appointmentDB, resourceDB, waitlistDB, booking);
    static ConsultationController consultation = new ConsultationController(appointmentDB, recordDB, consultationDB);
    static ExportController export = new ExportController(appointmentDB);

    public static void main(String[] args) throws Exception {
        // Keep the database connection open for the duration of the session
        try (Connection connection = Database.get()) {
            run();
        } catch (NoSuchElementException endOfInput) {
            // A closed input stream ends the console session.
        } finally {
            if (actor != null) audit("SIGN_OUT", "");
        }
        System.out.println("Session ending...");
    }

    // Load the objects in order since some classes depend on associations to other objects
    private static void run() throws Exception {
        clinicDB.load();
        specialtyDB.load();
        resourceDB.load();
        professionalDB.load(specialtyDB, clinicDB);
        patientDB.load();
        recordDB.load(patientDB);
        scheduleDB.load(professionalDB, clinicDB);
        referralDB.load(patientDB, professionalDB, specialtyDB);
        appointmentDB.load(patientDB, scheduleDB, referralDB, resourceDB, professionalDB, clinicDB);
        consultationDB.load(appointmentDB, recordDB);
        waitlistDB.load(patientDB, professionalDB, specialtyDB, appointmentDB);

        // Main menu runs until the staff exits the application
        boolean session = true;
        while (session) {
            // A staff member has to sign in before using the menu
            if (actor == null && !signIn()) return;
            System.out.println("\n Clinic Appointment System");
            System.out.println("---------------------------------");
            System.out.println("1. Book Appointment");
            System.out.println("2. Search Availability");
            System.out.println("3. Make Availability");
            System.out.println("4. Import Availability from CSV");
            System.out.println("5. Export Availability to CSV");
            System.out.println("6. Register Patient Arrival");
            System.out.println("7. Reschedule Appointment");
            System.out.println("8. Cancel Appointment");
            System.out.println("9. Waiting List");
            System.out.println("10. Patient Consultation / View Clinical Record");
            System.out.println("11. Request Referral");
            System.out.println("12. Export Appointments to Calendar (.ics)");
            System.out.println("R. Allocate Resources");
            System.out.println("S. Switch Staff");
            System.out.println("0. Exit");
            System.out.print("Choice: ");
            String c = in.nextLine().trim().toUpperCase(Locale.ROOT);
            // Role based validation before allowing an operation to run
            boolean allowed = switch (c) {
                // Only healthcare professionals can access consultations and request referrals
                case "10", "11" -> actor instanceof HealthcareProfessional;
                // Both roles can search and make availability, switch staff or exit
                case "0", "2", "3", "S" -> true;
                // The remaining operations are for administrative staff
                default -> actor instanceof Administration;
            };
            if (!allowed) {
                System.out.println("This operation is restricted to the appropriate staff role.");
                audit("DENIED", "");
                continue;
            }
            // Call the method corresponding to the option selected by the staff
            try {
                switch (c) {
                    case "1": bookAppointment(); break;
                    case "2": searchAvailability(); break;
                    case "3": makeAvailability(); break;
                    case "4":
                        // Select the clinic to use for the imported availability
                        ClinicalLocation clinic = clinicDB.clinics.isEmpty() ? null : chooseClinic(clinicDB.clinics);
                        System.out.print("CSV file path: ");
                        System.out.println(scheduleDB.importCsv(in.nextLine().trim(), clinic, professionalDB, specialtyDB, clinicDB) + " slot(s) imported.");
                        audit("IMPORT_AVAILABILITY", "");
                        break;
                    case "5":
                        System.out.print("Output file path: ");
                        System.out.println(scheduleDB.exportCsv(in.nextLine().trim()) + " slot(s) exported.");
                        audit("EXPORT_AVAILABILITY", "");
                        break;
                    case "6": registerArrival(); break;
                    case "7": rescheduleAppointment(); break;
                    case "8": cancelAppointment(); break;
                    case "9": waitingList(); break;
                    case "10": patientConsultation(); break;
                    case "11": requestReferral(); break;
                    case "12": exportCalendar(); break;
                    case "R":
                        // For manual allocation outside of a booking, select an existing appointment
                        Patient patient = choosePatient(false);
                        if (patient != null) {
                            Appointment appointment = chooseAppointment(appointmentDB.findUpcoming(patient));
                            if (appointment != null) allocateResources(appointment);
                        }
                        break;
                    // Switch staff without closing the program, clear the current booking and consultation
                    case "S":
                        audit("SIGN_OUT", "");
                        actor = null;
                        booking.current = null;
                        consultation.current = null;
                        break;
                    case "0": session = false; break;
                    default: System.out.println("Please choose 0-12.");
                }
            } catch (NoSuchElementException endOfInput) {
                throw endOfInput;
            // Handle errors without closing the application
            } catch (SQLException e) {
                System.out.println("The database operation failed.");
                audit("DATABASE_FAILURE", "");
            } catch (IOException e) {
                System.out.println("Could not read or write the file.");
            } catch (Exception e) {
                System.out.println("Invalid input: " + e.getMessage());
            }
        }
    }

    // Authentication of staff using the staff ID and password
    private static boolean signIn() {
        while (actor == null) {
            System.out.print("Staff ID (0 to exit): ");
            String id = in.nextLine().trim();
            if (id.equals("0")) return false;
            Staff member = professionalDB.findStaff(id);
            // Passwords are read from the environment instead of hard coding them
            String expected = member == null ? null : System.getenv("SOEN342_PASSWORD_" + id);
            Console console = System.console();
            char[] password;
            // Hide the password when a console is available
            if (console == null) {
                System.out.print("Password: ");
                password = in.nextLine().toCharArray();
            } else password = console.readPassword("Password: ");
            if (password == null) return false;
            boolean valid = expected != null && !expected.isBlank() && Arrays.equals(expected.toCharArray(), password);
            // Clear the password array after checking it
            Arrays.fill(password, '\0');
            // Only assign the staff member to actor if authentication succeeds
            if (valid) {
                actor = member;
                audit("SIGN_IN", "");
            } else {
                audit("SIGN_IN_DENIED", "");
                System.out.println("Sign-in failed.");
            }
        }
        return true;
    }

    // Keep track of staff activity without writing clinical details to the log
    private static void audit(String action, String id) {
        String staff = actor == null ? "-" : actor.staffID + " " + actor.getType();
        try {
            // Append to the log so previous staff activity is kept
            Files.writeString(Path.of("database", "activity.log"), Instant.now() + "\t" + staff + "\t" + action + "\t" + id + "\n",
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            System.err.println("Could not record the activity.");
        }
    }

    // Search for a patient and allow registration when the caller permits it
    static Patient choosePatient(boolean canAdd) throws Exception {
        System.out.print("Search patient by name, birth date or telephone: ");
        ArrayList<Patient> matches = booking.searchPatient(in.nextLine().trim());
        audit("SEARCH_PATIENT", "");
        // If registration is not allowed, return when no patient is found
        if (matches.isEmpty() && !canAdd) {
            System.out.println("No matching patient.");
            return null;
        }
        for (int i = 0; i < matches.size(); i++) System.out.println((i + 1) + ". " + matches.get(i).getName() + " (" + matches.get(i).patientID + ")");
        System.out.print(canAdd ? "Choose patient number or 0 to enter a new patient: " : "Choose patient number: ");
        int n = Integer.parseInt(in.nextLine().trim());
        if (n < 0 || n > matches.size()) throw new IllegalArgumentException("Select a listed patient.");
        // Menu numbers start at 1 but the array list starts at 0
        if (n > 0) return matches.get(n - 1);
        if (!canAdd) return null;
        // Collect the information needed to register a new patient
        System.out.print("First name: ");
        String first = in.nextLine().trim();
        System.out.print("Last name: ");
        String last = in.nextLine().trim();
        System.out.print("Birth date (YYYY-MM-DD): ");
        String birth = in.nextLine().trim();
        System.out.print("Telephone: ");
        Patient p = patientDB.addPatient(first, last, birth, in.nextLine().trim());
        audit("REGISTER_PATIENT", p.patientID);
        System.out.println("Patient " + p.patientID + " registered.");
        return p;
    }

    // Selection of the receiving or treating professional
    static HealthcareProfessional chooseProfessional(boolean optional) {
        ArrayList<HealthcareProfessional> list = professionalDB.getProfessionals();
        for (int i = 0; i < list.size(); i++) System.out.println((i + 1) + ". " + list.get(i).getName() + " [" + list.get(i).staffID + "]");
        System.out.print(optional ? "Professional number (0 for none): " : "Professional number: ");
        int n = Integer.parseInt(in.nextLine().trim());
        if (n == 0 && optional) return null;
        if (n < 1 || n > list.size()) throw new IllegalArgumentException("Select a listed professional.");
        return list.get(n - 1);
    }

    // Selection of a specialty (can be optional)
    static MedicalSpecialty chooseSpecialty() {
        if (specialtyDB.specialties.isEmpty()) return null;
        for (int i = 0; i < specialtyDB.specialties.size(); i++) System.out.println((i + 1) + ". " + specialtyDB.specialties.get(i).name);
        System.out.print("Specialty number (0 for none): ");
        int n = Integer.parseInt(in.nextLine().trim());
        return n == 0 ? null : specialtyDB.specialties.get(n - 1);
    }

    // Selection of the clinic (no need to ask if there is only one)
    static ClinicalLocation chooseClinic(ArrayList<ClinicalLocation> clinics) {
        if (clinics.size() == 1) return clinics.get(0);
        for (int i = 0; i < clinics.size(); i++) System.out.println((i + 1) + ". " + clinics.get(i).clinicName);
        System.out.print("Clinic number: ");
        return clinics.get(Integer.parseInt(in.nextLine().trim()) - 1);
    }

    // Display the predefined medical services and which ones need a referral
    static MedicalService chooseService() {
        ArrayList<MedicalService> list = MedicalService.list();
        for (int i = 0; i < list.size(); i++) System.out.println((i + 1) + ". " + list.get(i).name + (list.get(i).referralNeeded ? " (needs a referral)" : ""));
        System.out.print("Medical service number: ");
        return list.get(Integer.parseInt(in.nextLine().trim()) - 1);
    }

    // Display the appointments passed to this method and return the selected instance
    static Appointment chooseAppointment(ArrayList<Appointment> list) {
        if (list.isEmpty()) {
            System.out.println("No upcoming appointments.");
            return null;
        }
        for (int i = 0; i < list.size(); i++) System.out.println((i + 1) + ". " + list.get(i).describe());
        System.out.print("Choose appointment number: ");
        return list.get(Integer.parseInt(in.nextLine().trim()) - 1);
    }

    // Selection of an available schedule from the list returned by the search
    static Schedule chooseSlot(ArrayList<Schedule> slots) {
        if (slots.isEmpty()) {
            System.out.println("No available slots.");
            return null;
        }
        for (int i = 0; i < slots.size(); i++) System.out.println((i + 1) + ". " + slots.get(i).describe());
        System.out.print("Choose slot number: ");
        return slots.get(Integer.parseInt(in.nextLine().trim()) - 1);
    }

    // UC1 - booking an appointment, from patient selection to confirmation
    static void bookAppointment() throws Exception {
        Patient patient = choosePatient(true);
        MedicalService service = chooseService();
        MedicalSpecialty sp = chooseSpecialty();
        // Search by specialty, or use an empty search value if none was selected
        Schedule slot = chooseSlot(booking.selectPatientAndService(patient, service, sp == null ? "" : sp.name));
        // If there are no slots the patient can join the waiting list instead
        if (slot == null) {
            System.out.print("Add the patient to the waiting list? (y/n): ");
            if (in.nextLine().trim().equals("y")) addToWaitingList(patient);
            return;
        }
        // Create the requested appointment and check its referral before confirming
        String err = booking.selectAppointment(slot);
        // Only look for a referral if the initial appointment validation succeeds
        if (err == null) err = booking.verifyReferral(chooseReferral(patient, slot.professional));
        if (err != null) {
            System.out.println("Not booked: " + err);
            return;
        }
        // Staff can change the automatically allocated resources before confirming
        System.out.print("Select resources manually? (y/n): ");
        if (in.nextLine().trim().equalsIgnoreCase("y")) allocateResources(booking.current);
        System.out.print("Confirm appointment? (y/n): ");
        // The appointment is only confirmed and saved if the staff accepts the booking
        if (in.nextLine().trim().equals("y")) {
            Appointment booked = booking.confirmAppointment();
            System.out.println("Appointment CONFIRMED: " + booked.describe());
            audit("BOOK_APPOINTMENT", Integer.toString(booked.appointmentID));
        } else System.out.println("Booking cancelled.");
    }

    // Show matching referrals including a pending referral if one exists
    static Referral chooseReferral(Patient patient, HealthcareProfessional professional) {
        boolean found = false;
        // Only display open referrals matching the patient and selected professional
        for (Referral r : referralDB.referrals) {
            if ("OPEN".equals(r.status) && r.appliesTo(patient, professional)) {
                System.out.println("Available referral #" + r.referralID);
                found = true;
            }
        }
        // A pending referral has not been given a database ID yet
        if (referrals.pending != null && referrals.pending.appliesTo(patient, professional)) {
            System.out.println("D. Pending referral for this booking");
            found = true;
        }
        if (!found) return null;
        System.out.print("Referral ID (blank for none): ");
        String id = in.nextLine().trim();
        if (id.isEmpty()) return null;
        // D is used for a pending referral, otherwise search using the referral ID
        Referral r = id.equalsIgnoreCase("D") ? referrals.pending : referralDB.find(Integer.parseInt(id));
        if (r == null) throw new IllegalArgumentException("Select a listed referral.");
        return r;
    }

    // Show the available resources and let the staff select them manually
    static void allocateResources(Appointment a) throws Exception {
        // Get the resources that are available during the appointments time interval
        ArrayList<Resource> available = OCL.availableResources(a, resourceDB, appointmentDB);
        for (int i = 0; i < available.size(); i++) {
            Resource r = available.get(i);
            System.out.println((i + 1) + ". " + r.name + " (" + r.type + ")");
        }
        System.out.print("Resource numbers separated by commas (0 for none, blank to keep): ");
        String input = in.nextLine().trim();
        // Blank keeps the current resources while 0 selects an empty list
        if (input.isEmpty()) return;
        ArrayList<Resource> selected = new ArrayList<>();
        if (!input.equals("0")) {
            // Convert the comma separated menu numbers into Resource instances
            for (String number : input.split(",", -1)) selected.add(available.get(Integer.parseInt(number.trim()) - 1));
        }
        String error = booking.allocateResources(a, selected);
        if (error != null) throw new IllegalArgumentException(error);
        // Only log the resource change here if it is for an existing appointment
        if (a != booking.current) audit("ALLOCATE_RESOURCES", Integer.toString(a.appointmentID));
    }

    // Availability search with different filters
    static void searchAvailability() {
        System.out.print("Filter: 0 = none, 1 = professional name, 2 = specialty, 3 = date (YYYY-MM-DD): ");
        int filter = Integer.parseInt(in.nextLine().trim());
        String value = "";
        // No search value is needed when there is no filter
        if (filter != 0) {
            System.out.print("Search for: ");
            value = in.nextLine().trim();
        }
        for (Schedule s : scheduleDB.findAvailableSlots(filter, value, appointmentDB, null)) {
            // Healthcare professionals only see their own availability
            if (actor instanceof Administration || actor == s.professional) System.out.println(s.describe());
        }
    }

    // Create availability using the date range and recurrence selected by the staff
    static void makeAvailability() throws Exception {
        // Healthcare professionals make their own availability, admin can choose a professional
        HealthcareProfessional hp = actor instanceof HealthcareProfessional professional ? professional : chooseProfessional(false);
        if (hp.clinics.isEmpty()) {
            System.out.println(hp.getName() + " does not work at any clinic.");
            return;
        }
        ClinicalLocation clinic = chooseClinic(hp.clinics);
        System.out.print("Start date (YYYY-MM-DD): ");
        String from = in.nextLine().trim();
        System.out.print("End date (YYYY-MM-DD): ");
        String to = in.nextLine().trim();
        System.out.print("Repetition: 1 = no repetition, 2 = weekly, 3 = monthly: ");
        int pattern = Integer.parseInt(in.nextLine().trim());
        String days = "";
        int dayNum = 0;
        // Ask for the days of the week or day of the month depending on repetition
        if (pattern == 2) {
            System.out.print("Weekday(s), for example MON,WED: ");
            days = in.nextLine().trim();
        }
        if (pattern == 3) {
            System.out.print("Day of month (1-31): ");
            dayNum = Integer.parseInt(in.nextLine().trim());
        }
        System.out.print("Daily start time (HH:mm): ");
        String start = in.nextLine().trim();
        System.out.print("Daily end time (HH:mm): ");
        String end = in.nextLine().trim();
        // ScheduleDB creates the 30 minute slots for the selected date and time range
        System.out.println(scheduleDB.makeAvailability(hp, clinic, from, to, pattern, days, dayNum, start, end) + " slot(s) of 30 minutes created.");
        audit("MAKE_AVAILABILITY", hp.staffID);
    }

    // Register arrival before the healthcare professional can start a consultation
    static void registerArrival() throws Exception {
        Patient patient = choosePatient(false);
        if (patient == null) return;
        String now = Database.now();
        ArrayList<Appointment> due = new ArrayList<>();
        // Only show appointments for the selected patient that are due for arrival today
        for (Appointment a : appointmentDB.appointments) if (a.patient == patient && a.arrivalDueToday(now)) due.add(a);
        Appointment a = chooseAppointment(due);
        if (a == null) return;
        reschedule.registerArrival(a);
        audit("REGISTER_ARRIVAL", Integer.toString(a.appointmentID));
        System.out.println("Arrival recorded at " + a.arrivalTime + ".");
    }

    // UC3 - selection of an existing appointment and a replacement slot
    static void rescheduleAppointment() throws Exception {
        Patient patient = choosePatient(false);
        if (patient == null) return;
        Appointment a = chooseAppointment(appointmentDB.findUpcoming(patient));
        if (a == null) return;
        MedicalSpecialty sp = chooseSpecialty();
        // Pass the original appointment so its own booking is excluded from overlap checks
        Schedule slot = chooseSlot(scheduleDB.findAvailableSlots(2, sp == null ? "" : sp.name, appointmentDB, a));
        // If no replacement slot is found the original appointment remains unchanged
        if (slot == null) return;
        String err = reschedule.rescheduleAppointment(a, slot);
        if (err == null) audit("RESCHEDULE_APPOINTMENT", Integer.toString(a.appointmentID));
        System.out.println(err == null ? "Rescheduled: " + a.describe() : "Not rescheduled: " + err);
    }

    // UC3 - cancel the appointment and offer the released slot to the waiting list
    static void cancelAppointment() throws Exception {
        Patient patient = choosePatient(false);
        if (patient == null) return;
        Appointment a = chooseAppointment(appointmentDB.findUpcoming(patient));
        if (a == null) return;
        // The controller cancels the appointment and returns its original schedule
        Schedule freeSlot = reschedule.cancelAppointment(a);
        audit("CANCEL_APPOINTMENT", Integer.toString(a.appointmentID));
        System.out.println("Appointment cancelled. The slot is free again.");
        offerWaitingList(freeSlot);
    }

    // Offer an available slot to eligible patients in order of priority
    static void offerWaitingList(Schedule freeSlot) throws Exception {
        // Make sure the released slot is still available before offering it
        if (!scheduleDB.isAvailable(freeSlot) || appointmentDB.professionalBusy(freeSlot.professional,
                freeSlot.availableFrom, freeSlot.availableTo, null)) return;
        ArrayList<WaitingListEntry> matches = waitlistDB.findWaiting(freeSlot);
        if (matches.isEmpty()) {
            System.out.println("No eligible waiting-list entries.");
            return;
        }
        // Go through the eligible patients (already ordered by priority)
        for (WaitingListEntry e : matches) {
            System.out.println(e.describe());
            System.out.print("Offer outcome (a accepted, r refused, s skip, q stop): ");
            String outcome = in.nextLine().trim().toLowerCase(Locale.ROOT);
            if (outcome.equals("s")) continue;
            // If the patient refuses, staff can remove their entry and move to the next patient
            if (outcome.equals("r")) {
                System.out.print("Remove the patient from the waiting list? (y/n): ");
                if (in.nextLine().trim().equals("y")) reschedule.removeFromWaitingList(e);
                audit("REFUSE_OFFER", Integer.toString(e.entryID));
                continue;
            }
            // If the patient accepts, select the service and referral needed for booking
            if (outcome.equals("a")) {
                MedicalService service = chooseService();
                Referral r = chooseReferral(e.patient, freeSlot.professional);
                String err = reschedule.acceptOffer(e, freeSlot, service, r);
                if (err == null) audit("ACCEPT_OFFER", Integer.toString(e.appointment.appointmentID));
                System.out.println(err == null ? "Appointment booked for " + e.patient.getName() + "." : "Not booked: " + err);
            }
            // Stop after an acceptance attempt or if staff chooses to stop
            return;
        }
    }

    // Menu for viewing, adding, removing and changing waiting list entries
    static void waitingList() throws Exception {
        System.out.print("1 = view, 2 = add patient, 3 = change priority, 4 = remove patient, 5 = offer a slot: ");
        String c = in.nextLine().trim();
        // Staff can also offer an available slot without first cancelling an appointment
        if (c.equals("5")) {
            offerWaitingList(chooseSlot(scheduleDB.findAvailableSlots(0, "", appointmentDB, null)));
            return;
        }
        if (c.equals("2")) {
            addToWaitingList(choosePatient(true));
            return;
        }
        // Retrieve all waiting entries when no specific schedule is given
        ArrayList<WaitingListEntry> list = waitlistDB.findWaiting(null);
        for (int i = 0; i < list.size(); i++) System.out.println((i + 1) + ". " + list.get(i).describe());
        if (c.equals("3") || c.equals("4")) {
            System.out.print("Entry number: ");
            WaitingListEntry e = list.get(Integer.parseInt(in.nextLine().trim()) - 1);
            if (c.equals("4")) {
                reschedule.removeFromWaitingList(e);
                audit("REMOVE_FROM_WAITLIST", Integer.toString(e.entryID));
                return;
            }
            System.out.print("New priority (1-10): ");
            int priority = Integer.parseInt(in.nextLine().trim());
            reschedule.changePriority(e, priority);
            audit("CHANGE_WAITLIST_PRIORITY", Integer.toString(e.entryID));
        }
    }

    // A waiting list entry is independent of an appointment until a booking is made
    static void addToWaitingList(Patient p) throws Exception {
        System.out.print("Priority (1 = highest, up to 10): ");
        int priority = Integer.parseInt(in.nextLine().trim());
        // Professional, specialty and date range can be left unspecified
        HealthcareProfessional hp = chooseProfessional(true);
        MedicalSpecialty specialty = chooseSpecialty();
        System.out.print("From date (YYYY-MM-DD, blank for none): ");
        String from = in.nextLine().trim();
        String to = null;
        if (from.isEmpty()) from = null;
        else {
            System.out.print("To date (YYYY-MM-DD): ");
            to = in.nextLine().trim();
        }
        // No appointment is associated with the entry until a slot is booked
        WaitingListEntry e = new WaitingListEntry(0, priority, from, to, "WAITING", p, hp, specialty, null);
        waitlistDB.addEntry(e);
        audit("ADD_TO_WAITLIST", Integer.toString(e.entryID));
        System.out.println("Added to the waiting list: " + e.describe());
    }

    // UC2 - consultation or read only access to the clinical record
    static void patientConsultation() throws Exception {
        HealthcareProfessional hp = (HealthcareProfessional) actor;
        System.out.print("1 = consultation, 2 = view clinical record: ");
        String operation = in.nextLine().trim();
        if (!operation.equals("1") && !operation.equals("2")) throw new IllegalArgumentException("Select 1 or 2.");
        // Viewing the record does not start a consultation
        boolean readOnly = operation.equals("2");
        ArrayList<Appointment> list = new ArrayList<>();
        // Only show the signed in professionals booked appointments, ARRIVED for consultation
        for (Appointment a : appointmentDB.appointments) {
            if (a.professional == hp && a.isBooked() && (readOnly || a.status.equals("ARRIVED"))) list.add(a);
        }
        Appointment a = chooseAppointment(list);
        if (a == null) return;
        // Retrieve past consultations and start a new one if needed
        ArrayList<Consultation> history = readOnly ? consultation.viewClinicalRecord(a, hp) : consultation.openPatientRecord(a, hp);
        audit("VIEW_CLINICAL_RECORD", Integer.toString(a.appointmentID));
        System.out.println("Clinical record of " + a.patient.getName());
        // Display the previous consultations and their follow-up requirements if there are any
        for (Consultation c : history) {
            System.out.println(c.startTime.substring(0, 10) + " | " + c.diagnosis + " | " + c.observation + " | " + c.treatmentRec);
            if (c.followUpReq != null) System.out.println("Follow-up " + c.followUpReq);
            if (c.appointment.additionalNotes != null && !c.appointment.additionalNotes.isBlank()) {
                System.out.println("Additional notes " + c.appointment.additionalNotes);
            }
        }
        // Only ask for clinical information when doing a consultation
        if (readOnly) return;
        System.out.print("Diagnosis: ");
        String diagnosis = in.nextLine().trim();
        System.out.print("Observation: ");
        String observation = in.nextLine().trim();
        System.out.print("Treatment: ");
        consultation.recordClinicalInformation(diagnosis, observation, in.nextLine().trim());
        audit("RECORD_CLINICAL_INFORMATION", Integer.toString(a.appointmentID));
        System.out.print("Follow-up requirements (blank for none): ");
        String followup = in.nextLine().trim();
        // Follow-up is optional and does not create a new appointment
        if (!followup.isEmpty()) {
            consultation.requestFollowUp(followup);
            audit("REQUEST_FOLLOW_UP", Integer.toString(a.appointmentID));
        }
        // Additional notes are recorded when ending the consultation
        System.out.print("Additional notes (blank for none): ");
        consultation.endConsultation(in.nextLine().trim());
        audit("END_CONSULTATION", Integer.toString(a.appointmentID));
        System.out.println("Consultation ended. The appointment is COMPLETED.");
    }

    // UC4 - request a referral for a patient
    static void requestReferral() throws Exception {
        HealthcareProfessional referring = (HealthcareProfessional) actor;
        Patient p = choosePatient(false);
        if (p == null) return;
        System.out.print("Reason: ");
        String reason = in.nextLine().trim();
        System.out.print("Priority: ");
        int priority = Integer.parseInt(in.nextLine().trim());
        System.out.print("Referral type (for example Specialist referral): ");
        String type = in.nextLine().trim();
        // Select a receiving professional and/or specialty for the referral
        System.out.println("Requested professional:");
        HealthcareProfessional requested = chooseProfessional(true);
        // Create the temporary referral with the information entered by the professional
        Referral r = new Referral(0, reason, priority, type, "OPEN", p, referring, requested, chooseSpecialty());
        Appointment receiving = null;
        ArrayList<Appointment> eligible = referrals.receivingAppointments(r);
        // Option to link the referral to an existing matching appointment
        if (!eligible.isEmpty()) {
            System.out.print("Link to an existing eligible appointment? (y/n): ");
            if (in.nextLine().trim().equalsIgnoreCase("y")) receiving = chooseAppointment(eligible);
        }
        // Ask before replacing a pending referral from the same professional
        if (receiving == null && referrals.pending != null && referrals.pending.referringProfessional == referring) {
            System.out.print("Replace your pending referral? (y/n): ");
            if (!in.nextLine().trim().equalsIgnoreCase("y")) return;
        }
        // Pass null for the receiving appointment if the referral is for a future booking
        String err = referrals.createReferral(r, receiving, referring);
        if (err != null) System.out.println("Referral declined. " + err);
        else if (receiving == null) {
            audit("PREPARE_REFERRAL", "");
            System.out.println("Referral prepared for the first matching booking in this run.");
        } else {
            audit("CREATE_REFERRAL", Integer.toString(r.referralID));
            System.out.println("Referral #" + r.referralID + " created.");
        }
    }

    // Calendar export options and destination of the .ics file
    static void exportCalendar() throws Exception {
        System.out.print("Export by: 1 = professional, 2 = patient, 3 = referral type: ");
        int by = Integer.parseInt(in.nextLine().trim());
        // The value used for filtering depends on the export type selected
        String value;
        if (by == 1) value = chooseProfessional(false).staffID;
        else if (by == 2) {
            Patient p = choosePatient(false);
            if (p == null) return;
            value = p.patientID;
        } else if (by == 3) {
            System.out.print("Referral type: ");
            value = in.nextLine().trim();
        } else throw new IllegalArgumentException("Select calendar export option 1, 2 or 3.");
        System.out.print("Start date (YYYY-MM-DD, blank for today): ");
        String start = in.nextLine().trim();
        System.out.print("Output file (for example appointments.ics): ");
        String path = in.nextLine().trim();
        // Pass the criteria to the controller which handles filtering and calendar export
        System.out.println(export.exportAppointments(by, value, start, path) + " appointment(s) exported to " + path + ".");
        audit("EXPORT_CALENDAR", "");
    }
}
