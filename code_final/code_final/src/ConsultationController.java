import java.sql.Connection;
import java.util.ArrayList;

// Controller responsible for patient consultations and access to clinical records (GRASP Controller)
public class ConsultationController {
    AppointmentDB appointmentDB;
    ClinicalRecordDB recordDB;
    ConsultationDB consultationDB;
    // Consultation currently in progress
    Consultation current;

    public ConsultationController(AppointmentDB appointmentDB, ClinicalRecordDB recordDB, ConsultationDB consultationDB) {
        this.appointmentDB = appointmentDB;
        this.recordDB = recordDB;
        this.consultationDB = consultationDB;
    }

    // Only the professional assigned to the booked appointment can view its clinical record
    ArrayList<Consultation> viewClinicalRecord(Appointment a, HealthcareProfessional actor) {
        if (actor == null || a.professional != actor || !a.isBooked()) {
            throw new SecurityException("Select a booked appointment assigned to you.");
        }
        return consultationDB.findByRecord(recordDB.findByPatient(a.patient));
    }

    // Open the clinical record and start the consultation
    ArrayList<Consultation> openPatientRecord(Appointment a, HealthcareProfessional actor) throws Exception {
        current = null;
        ArrayList<Consultation> past = viewClinicalRecord(a, actor);
        if (!"ARRIVED".equals(a.status)) throw new IllegalArgumentException("Register arrival before starting the consultation.");
        // Check if a consultation was already started for this appointment (avoid creating another one)
        for (Consultation c : consultationDB.consultations) {
            if (c.appointment == a) {
                if (!"IN_PROGRESS".equals(c.status)) throw new IllegalArgumentException("This consultation is already closed.");
                current = c;
                return past;
            }
        }
        // Keep the original number of records in case the transaction fails
        int recordCount = recordDB.records.size();
        // Save both status changes in the same transaction
        Connection transaction = Database.begin();
        boolean committed = false;
        try {
            // Get the patients clinical record or create one if it doesnt exist
            ClinicalRecord record = recordDB.getRecord(a.patient);
            // Appointment stays ARRIVED while the consultation is IN_PROGRESS
            Consultation started = new Consultation(0, Database.now(), null, null, null, null, null, "IN_PROGRESS", a, record);
            consultationDB.addConsultation(started);
            transaction.commit();
            committed = true;
            // Add the consultation to memory after it is saved in SQLite
            consultationDB.consultations.add(started);
            current = started;
            return past;
        } finally {
            // Remove the newly created record from memory if saving fails
            if (!committed) recordDB.records.subList(recordCount, recordDB.records.size()).clear();
            Database.finish(transaction, committed);
        }
    }

    // Recording the mandatory clinical information
    void recordClinicalInformation(String diagnosis, String observation, String treatment) throws Exception {
        requireInProgress();
        requireClinicalFields(diagnosis, observation, treatment);
        // Keep the previous values so they can be restored if saving fails
        String oldDiagnosis = current.diagnosis, oldObservation = current.observation, oldTreatment = current.treatmentRec;
        current.diagnosis = diagnosis;
        current.observation = observation;
        current.treatmentRec = treatment;
        try {
            consultationDB.updateConsultation(current);
        } catch (Exception failure) {
            current.diagnosis = oldDiagnosis;
            current.observation = oldObservation;
            current.treatmentRec = oldTreatment;
            throw failure;
        }
    }

    // Follow up requirements are optional, this does not book another appointment
    void requestFollowUp(String requirements) throws Exception {
        requireInProgress();
        String previous = current.followUpReq;
        current.followUpReq = requirements;
        try {
            consultationDB.updateConsultation(current);
        } catch (Exception failure) {
            current.followUpReq = previous;
            throw failure;
        }
    }

    // Closing the consultation and its associated appointment
    void endConsultation(String additionalNotes) throws Exception {
        requireInProgress();
        requireClinicalFields(current.diagnosis, current.observation, current.treatmentRec);
        String previousEnd = current.endTime, previousNotes = current.appointment.additionalNotes;
        Connection transaction = Database.begin();
        boolean committed = false;
        try {
            current.endTime = Database.now();
            current.status = "COMPLETED";
            consultationDB.updateConsultation(current);
            current.appointment.status = "COMPLETED";
            // Additional notes are stored with the appointment, not the consultation
            current.appointment.additionalNotes = additionalNotes;
            appointmentDB.updateAppointment(current.appointment);
            transaction.commit();
            committed = true;
            current = null;
        } finally {
            // Restore the previous state if one of the updates failed
            if (!committed) {
                current.status = "IN_PROGRESS";
                current.endTime = previousEnd;
                current.appointment.status = "ARRIVED";
                current.appointment.additionalNotes = previousNotes;
            }
            Database.finish(transaction, committed);
        }
    }

    // Make sure there is an active consultation before modifying it
    private void requireInProgress() {
        if (current == null || !"IN_PROGRESS".equals(current.status) || !"ARRIVED".equals(current.appointment.status)) {
            throw new IllegalArgumentException("Open an in-progress consultation first.");
        }
    }

    // Validation of the mandatory clinical fields
    private void requireClinicalFields(String diagnosis, String observation, String treatment) {
        if (diagnosis == null || diagnosis.isBlank() || observation == null || observation.isBlank()
                || treatment == null || treatment.isBlank()) throw new IllegalArgumentException("Diagnosis, observation and treatment are required.");
    }
}
