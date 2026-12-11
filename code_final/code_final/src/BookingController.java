// Controller responsible for UC1 (Booking an Appointment)
// Coordinates the patient search, availability, referral verification and confirmation
// Responsibilities are given to the appropriate objects following the GRASP Controller pattern

import java.sql.Connection;
import java.util.ArrayList;

public class BookingController {
    PatientDB patientDB;
    ScheduleDB scheduleDB;
    AppointmentDB appointmentDB;
    ResourceDB resourceDB;
    ReferralController referrals;
    WaitlistDB waitlistDB;

    // Information kept throughout the booking process
    Patient selectedPatient;
    MedicalService selectedService;
    Appointment current; // appointment currently being requested (not confirmed yet)

    
    public BookingController(PatientDB patientDB, ScheduleDB scheduleDB, AppointmentDB appointmentDB,
                             ResourceDB resourceDB, ReferralController referrals, WaitlistDB waitlistDB) {
        this.patientDB = patientDB;
        this.scheduleDB = scheduleDB;
        this.appointmentDB = appointmentDB;
        this.resourceDB = resourceDB;
        this.referrals = referrals;
        this.waitlistDB = waitlistDB;
    }

    // Search for a patient based on the information given by the administrative staff
    ArrayList<Patient> searchPatient(String text) {
        return patientDB.searchPatient(text);
    }
    // Selection of the patient and medical service before searching for availability
    ArrayList<Schedule> selectPatientAndService(Patient p, MedicalService service, String specialty) {
        current = null;  // reset the previous booking attempt
        selectedPatient = null; 
        selectedService = service == null ? null : MedicalService.find(service.name);

        // Make sure the patient and medical service selected are valid
        if (p == null || selectedService == null) {
            throw new IllegalArgumentException("Select a patient and a predefined service.");
        }
        selectedPatient = p;
        return scheduleDB.findAvailableSlots(2, specialty, appointmentDB, null); // Available slots are retrieved based on the selected specialty
    }
    
    // Creation of the appointment based on the schedule selected by the staff
    String selectAppointment(Schedule s) {
        current = null; 
        // Check wether the patient was selected and the slot is still available
        if (selectedPatient == null || !scheduleDB.isAvailable(s)) return "Select an available slot for the patient."; 

        current = new Appointment(selectedPatient, selectedService, s);  // status initialized to REQUESTED in Appointment constructor
        OCL.allocateResource(current, resourceDB, appointmentDB);
        return OCL.checkAppointment(current, appointmentDB);  // validation of appointment constraints
    }

    // Verification of the referral before associating it with the appointment
    String verifyReferral(Referral r) {
        String error = referrals.checkBooking(current, r);
        current.referral = error == null ? r : null;
        return error;
    }


    // Confirmation of the current appointment (regular booking without a waiting list entry)
    Appointment confirmAppointment() throws Exception {
        Appointment booked = confirmAppointment(current, null);
        current = null; // reset current booking after confirmation
        return booked;
    }
    
    // Validation of both referral and appointment constraints before booking
    String checkBooking(Appointment a) {
        String error = referrals.checkBooking(a, a.referral);
        return error == null ? OCL.checkAppointment(a, appointmentDB) : error;
    }
    
    // Used for both regular bookings and bookings coming from the waiting list
    Appointment confirmAppointment(Appointment booked, WaitingListEntry entry) throws Exception {
        // Verify again that the schedule is available before confirming the appointment
         if (booked == null || !scheduleDB.isAvailable(booked.schedule)) {
        throw new IllegalArgumentException("Select an available slot.");
        }
         // If the booking is from the waiting list, make sure the patient and schedule match the entry
        if (entry != null && (booked.patient != entry.patient || !entry.wants(booked.schedule))) {
            throw new IllegalArgumentException("The waiting-list entry is no longer eligible.");
        }
        String error = checkBooking(booked); // final validation of booking constraints
        if (error != null) throw new IllegalArgumentException(error);


        // Database transaction so that all the changes are saved together
        Connection transaction = Database.begin();
        boolean committed = false;
        try {
            Integer referralID = referrals.saveForBooking(booked.referral); // save pending referral if there is one
            int appointmentID = appointmentDB.addAppointment(booked, referralID);
            scheduleDB.setBooked(booked.schedule, true);

            // Update the waiting list entry if the appointment was booked through it
            if (entry != null) waitlistDB.updateEntry(entry, entry.priority, "BOOKED", appointmentID);
            transaction.commit();
            committed = true;

            // Update the objects in memory only after the database transaction succeeds
            referrals.finishBooking(booked.referral, referralID);
            booked.appointmentID = appointmentID;
            booked.status = "CONFIRMED"; 
            booked.schedule.booked = true;
            appointmentDB.appointments.add(booked);
            if (entry != null) {
                entry.status = "BOOKED";
                entry.appointment = booked; // association between waiting list entry and the confirmed appointment
            }
            return booked;
        } finally {
            // Rollback the changes if the transaction was not successful
            Database.finish(transaction, committed);
        }
    }

    // Manual selection of resources for a current booking or an existing appointment
    String allocateResources(Appointment a, ArrayList<Resource> resources) throws Exception {
        if (a == null || (a == current ? !scheduleDB.isAvailable(a.schedule)
                : appointmentDB.find(a.appointmentID) != a || !a.isChangeable())) {
            return "Select a current booking or an upcoming confirmed appointment.";
        }
        // Make sure all resources selected exist in ResourceDB
        for (Resource r : resources) if (!resourceDB.resources.contains(r)) return "Select a listed resource.";
        ArrayList<Resource> previous = a.resources; // keep the previous resources in case validation fails
        a.resources = new ArrayList<>(resources);
        Connection transaction = null;
        boolean saved = false;
        try {
            String error = OCL.checkAppointment(a, appointmentDB);
            if (error != null) return error;
            if (a != current) {
                transaction = Database.begin();
                appointmentDB.saveResources(a.appointmentID, a.resources);
                transaction.commit();
            }
            saved = true;
            return null;
        } finally {
            if (!saved) a.resources = previous;
            if (transaction != null) Database.finish(transaction, saved);
        }
    }
}
