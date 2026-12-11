import java.util.ArrayList;

public class ConsultationController {
    private AppointmentDB appointmentDB;
    private ClinicalRecordDB recordDB;
    private ConsultationDB consultationDB;
    private Consultation current;

    public ConsultationController(AppointmentDB appointmentDB, ClinicalRecordDB recordDB, ConsultationDB consultationDB) {
        this.appointmentDB = appointmentDB;
        this.recordDB = recordDB;
        this.consultationDB = consultationDB;
    }

    public ArrayList<Consultation> openPatientRecord(Appointment a) throws Exception {
        ClinicalRecord record = recordDB.getRecord(a.patient);
        ArrayList<Consultation> past = consultationDB.findByRecord(record);
        current = new Consultation(0, Database.now(), null, null, null, null, null, "IN_PROGRESS", a, record);
        consultationDB.addConsultation(current);
        return past;
    }

    public void recordClinicalInformation(String diagnosis, String observation, String treatment) throws Exception {
        current.diagnosis = diagnosis;
        current.observation = observation;
        current.treatmentRec = treatment;
        consultationDB.updateConsultation(current);
    }

    public void requestFollowUp(String requirements) throws Exception {
        current.followUpReq = requirements;
        consultationDB.updateConsultation(current);
    }

    public void endConsultation(String additionalNotes) throws Exception {
        current.endTime = Database.now();
        current.status = "COMPLETED";
        consultationDB.updateConsultation(current);
        current.appointment.status = "COMPLETED";
        current.appointment.additionalNotes = additionalNotes;
        appointmentDB.updateAppointment(current.appointment);
    }
}