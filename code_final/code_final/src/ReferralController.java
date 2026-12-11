import java.sql.Connection;
import java.util.ArrayList;

// Controller responsible for creating referrals and verifying them during booking (GRASP Controller)
public class ReferralController {
    ReferralDB referralDB;
    AppointmentDB appointmentDB;
    // Referral kept temporarily until the first matching appointment is booked
    Referral pending;

    public ReferralController(ReferralDB referralDB, AppointmentDB appointmentDB) {
        this.referralDB = referralDB;
        this.appointmentDB = appointmentDB;
    }

    // Validation and creation of a referral for an existing or future appointment
    String createReferral(Referral r, Appointment a, HealthcareProfessional issuer) throws Exception {
        // Check whether the referral has a referring professional and at least one target
        String err = OCL.checkReferral(r);
        if (err != null) return err;
        if (referralDB.referrals.contains(r) || r.referringProfessional != issuer || r.patient == null
                || r.reason == null || r.reason.isBlank()
                || r.type == null || r.type.isBlank() || r.priority < 1 || !"OPEN".equals(r.status)) {
            return "A registered patient, signed-in issuer, reason, type and positive priority are required.";
        }
        // Make sure the selected professional has the requested specialty if both are selected
        if (r.requestedProfessional != null && !r.appliesTo(r.patient, r.requestedProfessional)) {
            return "The requested professional must have the requested specialty.";
        }
        // No appointment selected yet, keep the referral in memory
        if (a == null) {
            if (pending != null && pending.referringProfessional != issuer) {
                return "A referral from another clinician is already awaiting its first booking.";
            }
            // Not saved in the database until a matching booking is confirmed
            pending = r;
            return null;
        }
        if (!receivingAppointments(r).contains(a)) return "Choose an eligible appointment for this patient and target.";
        // Save the referral and its appointment association together
        Connection transaction = Database.begin();
        boolean committed = false;
        try {
            int id = referralDB.addReferral(r);
            appointmentDB.linkReferral(a, id);
            transaction.commit();
            committed = true;
            // Update the in memory objects after the transaction succeeds
            r.referralID = id;
            referralDB.referrals.add(r);
            a.referral = r;
        } finally {
            Database.finish(transaction, committed);
        }
        return null;
    }

    // Find booked appointments for the patient that match the referral and dont already have one
    ArrayList<Appointment> receivingAppointments(Referral r) {
        ArrayList<Appointment> matches = new ArrayList<>();
        for (Appointment a : appointmentDB.appointments) {
            if (a.isBooked() && a.referral == null && r.appliesTo(a.patient, a.professional)) matches.add(a);
        }
        return matches;
    }

    // Check whether the selected service needs a referral and whether the referral applies to the booking
    String checkBooking(Appointment a, Referral r) {
        if (r == null) return a.service.referralNeeded ? "This service needs a referral." : null;
        if ((r != pending && !referralDB.referrals.contains(r)) || !"OPEN".equals(r.status)
                || OCL.checkReferral(r) != null || !r.appliesTo(a.patient, a.professional)) {
            return "The referral must belong to this patient and match the selected professional and specialty.";
        }
        return null;
    }

    // Insert a pending referral or use the ID of an already saved referral
    Integer saveForBooking(Referral r) throws Exception {
        if (r == null) return null;
        return r == pending ? referralDB.addReferral(r) : r.referralID;
    }

    // Update the pending referral after the booking transaction succeeds
    void finishBooking(Referral r, Integer id) {
        if (r != null && r == pending) {
            r.referralID = id;
            referralDB.referrals.add(r);
            // Referral is no longer pending
            pending = null;
        }
    }
}
