// The consulation class, with all the attributes inside it

public class Consultation {
    int consultationID;
    String startTime, endTime, observation, diagnosis, treatmentRec, followUpReq, status;
    Appointment appointment;
    ClinicalRecord record;
    // initializing everything
    public Consultation(int id, String startTime, String endTime, String observation, String diagnosis, String treatmentRec,
                        String followUpReq, String status, Appointment appointment, ClinicalRecord record) {
        consultationID = id;
        this.startTime = startTime;
        this.endTime = endTime;
        this.observation = observation;
        this.diagnosis = diagnosis;
        this.treatmentRec = treatmentRec;
        this.followUpReq = followUpReq;
        this.status = status;
        this.appointment = appointment;
        this.record = record;
    }
}
