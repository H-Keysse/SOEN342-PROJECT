import java.util.*;

public class Main {
    private static Scanner in = new Scanner(System.in);

    private static ClinicalLocationDB clinicDB = new ClinicalLocationDB();
    private static MedicalSpecialtyDB specialtyDB = new MedicalSpecialtyDB();
    private static ResourceDB resourceDB = new ResourceDB();
    private static HealthcareProfessionalDB professionalDB = new HealthcareProfessionalDB();
    private static PatientDB patientDB = new PatientDB();
    private static ClinicalRecordDB recordDB = new ClinicalRecordDB();
    private static ScheduleDB scheduleDB = new ScheduleDB();
    private static ReferralDB referralDB = new ReferralDB();
    private static AppointmentDB appointmentDB = new AppointmentDB();
    private static ConsultationDB consultationDB = new ConsultationDB();
    private static WaitlistDB waitlistDB = new WaitlistDB();

    private static BookingController booking = new BookingController(patientDB, scheduleDB, appointmentDB, resourceDB);
    private static RescheduleController reschedule = new RescheduleController(scheduleDB, appointmentDB, resourceDB, waitlistDB);
    private static ConsultationController consultation = new ConsultationController(appointmentDB, recordDB, consultationDB);
    private static ReferralController referrals = new ReferralController(referralDB);
    private static ExportController export = new ExportController(appointmentDB);

    public static void main(String[] args) throws Exception {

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

        boolean session = true;
        while (session) {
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
            System.out.println("10. Patient Consultation");
            System.out.println("11. Request Referral");
            System.out.println("12. Export Appointments to Calendar (.ics)");
            System.out.println("0. Exit");
            System.out.print("Choice: ");
            String c = in.nextLine().trim();
            try {
                switch (c) {
                    case "1": bookAppointment(); break;
                    case "2": searchAvailability(); break;
                    case "3": makeAvailability(); break;
                    case "4":
                        System.out.print("CSV file path: ");
                        System.out.println(scheduleDB.importCsv(in.nextLine().trim(), professionalDB, specialtyDB, clinicDB) + " slot(s) imported.");
                        break;
                    case "5":
                        System.out.print("Output file path: ");
                        System.out.println(scheduleDB.exportCsv(in.nextLine().trim()) + " slot(s) exported.");
                        break;
                    case "6": registerArrival(); break;
                    case "7": rescheduleAppointment(); break;
                    case "8": cancelAppointment(); break;
                    case "9": waitingList(); break;
                    case "10": patientConsultation(); break;
                    case "11": requestReferral(); break;
                    case "12": exportCalendar(); break;
                    case "0": session = false; break;
                    default: System.out.println("Please choose 0-12.");
                }
            } catch (Exception e) {
                System.out.println("Invalid input: " + e.getMessage());
            }
        }
        System.out.println("Session ending...");
    }

    private static Patient choosePatient(boolean canAdd) throws Exception {
        System.out.print("Search patient by name: ");
        ArrayList<Patient> matches = booking.searchPatient(in.nextLine().trim());
        for (int i = 0; i < matches.size(); i++) System.out.println((i + 1) + ". " + matches.get(i).getName() + " (" + matches.get(i).patientID + ")");
        System.out.print(canAdd ? "Choose patient number or 0 to enter a new patient: " : "Choose patient number: ");
        int n = Integer.parseInt(in.nextLine().trim());
        if (n > 0) return matches.get(n - 1);
        System.out.print("First name: ");
        String first = in.nextLine().trim();
        System.out.print("Last name: ");
        String last = in.nextLine().trim();
        System.out.print("Birth date (YYYY-MM-DD): ");
        String birth = in.nextLine().trim();
        System.out.print("Telephone: ");
        Patient p = patientDB.addPatient(first, last, birth, in.nextLine().trim());
        System.out.println("Patient " + p.patientID + " registered.");
        return p;
    }

    private static HealthcareProfessional chooseProfessional(boolean optional) {
        ArrayList<HealthcareProfessional> list = professionalDB.getProfessionals();
        for (int i = 0; i < list.size(); i++) System.out.println((i + 1) + ". " + list.get(i).getName() + " (" + list.get(i).getSpecialty() + ")");
        System.out.print(optional ? "Professional number (0 for none): " : "Professional number: ");
        int n = Integer.parseInt(in.nextLine().trim());
        return n == 0 ? null : list.get(n - 1);
    }

    private static MedicalSpecialty chooseSpecialty() {
        for (int i = 0; i < specialtyDB.specialties.size(); i++) System.out.println((i + 1) + ". " + specialtyDB.specialties.get(i).name);
        System.out.print("Specialty number (0 for none): ");
        int n = Integer.parseInt(in.nextLine().trim());
        return n == 0 ? null : specialtyDB.specialties.get(n - 1);
    }

    private static MedicalService chooseService() {
        ArrayList<MedicalService> list = MedicalService.list();
        for (int i = 0; i < list.size(); i++) System.out.println((i + 1) + ". " + list.get(i).name + (list.get(i).referralNeeded ? " (needs a referral)" : ""));
        System.out.print("Medical service number: ");
        return list.get(Integer.parseInt(in.nextLine().trim()) - 1);
    }

    private static Appointment chooseAppointment(ArrayList<Appointment> list) {
        if (list.isEmpty()) {
            System.out.println("No upcoming appointments.");
            return null;
        }
        for (int i = 0; i < list.size(); i++) System.out.println((i + 1) + ". " + list.get(i).describe());
        System.out.print("Choose appointment number: ");
        return list.get(Integer.parseInt(in.nextLine().trim()) - 1);
    }

    private static Schedule chooseSlot(ArrayList<Schedule> slots) {
        if (slots.isEmpty()) {
            System.out.println("No available slots.");
            return null;
        }
        for (int i = 0; i < slots.size(); i++) System.out.println((i + 1) + ". " + slots.get(i).describe());
        System.out.print("Choose slot number: ");
        return slots.get(Integer.parseInt(in.nextLine().trim()) - 1);
    }

    private static void bookAppointment() throws Exception {
        Patient patient = choosePatient(true);
        MedicalService service = chooseService();
        MedicalSpecialty sp = chooseSpecialty();
        Schedule slot = chooseSlot(booking.selectPatientAndService(patient, service, sp == null ? "" : sp.name));
        if (slot == null) {
            System.out.print("Add the patient to the waiting list? (y/n): ");
            if (in.nextLine().trim().equals("y")) addToWaitingList(patient);
            return;
        }
        String err = booking.selectAppointment(slot);
        if (err == null && service.referralNeeded) {
            for (Referral r : referralDB.referrals) if (r.patient == patient) System.out.println(r.referralID + ". " + r.type + " - " + r.reason);
            System.out.print("Referral ID: ");
            err = booking.verifyReferral(referralDB.find(Integer.parseInt(in.nextLine().trim())));
        }
        if (err != null) {
            System.out.println("Not booked: " + err);
            return;
        }
        System.out.print("Confirm appointment? (y/n): ");
        if (in.nextLine().trim().equals("y")) System.out.println("Appointment CONFIRMED: " + booking.confirmAppointment().describe());
        else System.out.println("Booking cancelled.");
    }

    private static void searchAvailability() {
        System.out.print("Filter: 0 = none, 1 = professional name, 2 = specialty, 3 = date (YYYY-MM-DD): ");
        int filter = Integer.parseInt(in.nextLine().trim());
        String value = "";
        if (filter != 0) {
            System.out.print("Search for: ");
            value = in.nextLine().trim();
        }
        for (Schedule s : scheduleDB.findAvailableSlots(filter, value)) System.out.println(s.describe());
    }

    private static void makeAvailability() throws Exception {
        HealthcareProfessional hp = chooseProfessional(false);
        if (hp.clinics.isEmpty()) {
            System.out.println(hp.getName() + " does not work at any clinic.");
            return;
        }
        System.out.print("Start date (YYYY-MM-DD): ");
        String from = in.nextLine().trim();
        System.out.print("End date (YYYY-MM-DD): ");
        String to = in.nextLine().trim();
        System.out.print("Repetition: 1 = no repetition, 2 = weekly, 3 = monthly: ");
        int pattern = Integer.parseInt(in.nextLine().trim());
        String days = "";
        int dayNum = 0;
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
        System.out.println(scheduleDB.makeAvailability(hp, from, to, pattern, days, dayNum, start, end) + " slot(s) of 30 minutes created.");
    }

    private static void registerArrival() throws Exception {
        Appointment a = chooseAppointment(appointmentDB.findUpcoming(choosePatient(false)));
        if (a == null) return;
        reschedule.registerArrival(a);
        System.out.println("Arrival recorded at " + a.arrivalTime + ".");
    }

    private static void rescheduleAppointment() throws Exception {
        Appointment a = chooseAppointment(appointmentDB.findUpcoming(choosePatient(false)));
        if (a == null) return;
        MedicalSpecialty sp = chooseSpecialty();
        Schedule slot = chooseSlot(scheduleDB.findAvailableSlots(2, sp == null ? "" : sp.name));
        if (slot == null) return;
        String err = reschedule.rescheduleAppointment(a, slot);
        System.out.println(err == null ? "Rescheduled: " + a.describe() : "Not rescheduled: " + err);
    }

    private static void cancelAppointment() throws Exception {
        Appointment a = chooseAppointment(appointmentDB.findUpcoming(choosePatient(false)));
        if (a == null) return;
        Schedule freeSlot = reschedule.cancelAppointment(a);
        System.out.println("Appointment cancelled. The slot is free again.");

        ArrayList<WaitingListEntry> matches = waitlistDB.findWaiting(freeSlot);
        if (matches.isEmpty()) return;
        System.out.println("Eligible waiting-list patients (call in this order):");
        for (int i = 0; i < matches.size(); i++) System.out.println((i + 1) + ". " + matches.get(i).describe());
        System.out.print("Offer the slot to patient number (0 to skip): ");
        int n = Integer.parseInt(in.nextLine().trim());
        if (n == 0) return;
        WaitingListEntry e = matches.get(n - 1);
        System.out.print("Did the patient accept? (y/n): ");
        if (in.nextLine().trim().equals("y")) {
            MedicalService service = chooseService();
            Referral r = null;
            if (service.referralNeeded) {
                for (Referral ref : referralDB.referrals) if (ref.patient == e.patient) System.out.println(ref.referralID + ". " + ref.type + " - " + ref.reason);
                System.out.print("Referral ID: ");
                r = referralDB.find(Integer.parseInt(in.nextLine().trim()));
            }
            String err = reschedule.acceptOffer(e, freeSlot, service, r);
            System.out.println(err == null ? "Appointment booked for " + e.patient.getName() + "." : "Not booked: " + err);
        } else {
            System.out.print("Remove the patient from the waiting list? (y/n): ");
            if (in.nextLine().trim().equals("y")) reschedule.removeFromWaitingList(e);
        }
    }

    private static void waitingList() throws Exception {
        System.out.print("1 = view, 2 = add patient, 3 = change priority, 4 = remove patient: ");
        String c = in.nextLine().trim();
        if (c.equals("2")) {
            addToWaitingList(choosePatient(true));
            return;
        }
        ArrayList<WaitingListEntry> list = waitlistDB.findWaiting(null);
        for (int i = 0; i < list.size(); i++) System.out.println((i + 1) + ". " + list.get(i).describe());
        if (c.equals("3") || c.equals("4")) {
            System.out.print("Entry number: ");
            WaitingListEntry e = list.get(Integer.parseInt(in.nextLine().trim()) - 1);
            if (c.equals("4")) {
                reschedule.removeFromWaitingList(e);
                return;
            }
            System.out.print("New priority (1-10): ");
            int priority = Integer.parseInt(in.nextLine().trim());
            if (priority < 1 || priority > 10) {
                System.out.println("Priority must be between 1 and 10.");
                return;
            }
            reschedule.changePriority(e, priority);
        }
    }

    private static void addToWaitingList(Patient p) throws Exception {
        System.out.print("Priority (1 = highest, up to 10): ");
        int priority = Integer.parseInt(in.nextLine().trim());
        if (priority < 1 || priority > 10) {
            System.out.println("Priority must be between 1 and 10.");
            return;
        }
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
        WaitingListEntry e = new WaitingListEntry(0, priority, from, to, "WAITING", p, hp, specialty, null);
        waitlistDB.addEntry(e);
        System.out.println("Added to the waiting list: " + e.describe());
    }

    private static void patientConsultation() throws Exception {
        HealthcareProfessional hp = chooseProfessional(false);
        ArrayList<Appointment> list = new ArrayList<>();
        for (Appointment a : appointmentDB.appointments) {
            if (a.professional == hp && (a.status.equals("CONFIRMED") || a.status.equals("ARRIVED"))) list.add(a);
        }
        Appointment a = chooseAppointment(list);
        if (a == null) return;
        System.out.println("Clinical record of " + a.patient.getName() + ":");
        for (Consultation c : consultation.openPatientRecord(a)) System.out.println("  " + c.startTime.substring(0, 10) + " | " + c.diagnosis + " | " + c.treatmentRec);
        System.out.print("Diagnosis: ");
        String diagnosis = in.nextLine().trim();
        System.out.print("Observation: ");
        String observation = in.nextLine().trim();
        System.out.print("Treatment: ");
        consultation.recordClinicalInformation(diagnosis, observation, in.nextLine().trim());
        System.out.print("Follow-up requirements (blank for none): ");
        String followup = in.nextLine().trim();
        if (!followup.isEmpty()) consultation.requestFollowUp(followup);
        System.out.print("Additional notes (blank for none): ");
        consultation.endConsultation(in.nextLine().trim());
        System.out.println("Consultation ended. The appointment is COMPLETED.");
    }

    private static void requestReferral() throws Exception {
        System.out.println("Referring professional:");
        HealthcareProfessional referring = chooseProfessional(false);
        Patient p = choosePatient(false);
        System.out.print("Reason: ");
        String reason = in.nextLine().trim();
        System.out.print("Priority: ");
        int priority = Integer.parseInt(in.nextLine().trim());
        System.out.print("Referral type (for example Specialist referral): ");
        String type = in.nextLine().trim();
        System.out.println("Requested professional:");
        HealthcareProfessional requested = chooseProfessional(true);
        Referral r = new Referral(0, reason, priority, type, "OPEN", p, referring, requested, chooseSpecialty());
        String err = referrals.createReferral(r);
        System.out.println(err == null ? "Referral #" + r.referralID + " created." : "Not created: " + err);
    }

    private static void exportCalendar() throws Exception {
        System.out.print("Export by: 1 = professional, 2 = patient, 3 = referral type: ");
        int by = Integer.parseInt(in.nextLine().trim());
        String value;
        if (by == 1) value = chooseProfessional(false).staffID;
        else if (by == 2) value = choosePatient(false).patientID;
        else {
            System.out.print("Referral type: ");
            value = in.nextLine().trim();
        }
        System.out.print("Start date (YYYY-MM-DD, blank for today): ");
        String start = in.nextLine().trim();
        if (start.isEmpty()) start = Database.now().substring(0, 10);
        System.out.print("Output file (for example appointments.ics): ");
        String path = in.nextLine().trim();
        System.out.println(export.exportAppointments(by, value, start, path) + " appointment(s) exported to " + path + ".");
    }
}
