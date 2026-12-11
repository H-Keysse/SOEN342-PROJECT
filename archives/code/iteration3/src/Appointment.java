import java.util.ArrayList;

public class Appointment {
    int appointmentID;
    String arrivalTime, status, additionalNotes, startTime, endTime;
    MedicalService service;
    Patient patient;
    HealthcareProfessional professional;
    ClinicalLocation location;
    Schedule schedule;
    Referral referral;
    ArrayList<Resource> resources = new ArrayList<>();

    public Appointment(Patient patient, MedicalService service, Schedule s) {
        this.patient = patient;
        this.service = service;
        status = "REQUESTED";
        useSchedule(s);
    }

    public void useSchedule(Schedule s) {
        schedule = s;
        professional = s.professional;
        location = s.location;
        startTime = s.availableFrom;
        endTime = s.availableTo;
    }

    public boolean overlaps(Appointment other) {
        return startTime.compareTo(other.endTime) < 0 && other.startTime.compareTo(endTime) < 0;
    }

    public String describe() {
        return "#" + appointmentID + " " + patient.getName() + " | " + service.name + " | " + startTime.substring(0, 16)
                + "-" + endTime.substring(11, 16) + " | " + professional.getName() + " | " + status;
    }
}
