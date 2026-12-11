import java.time.LocalDateTime;
import java.util.ArrayList;

// Represents a requested or existing appointment and its associations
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
        // Selecting the slot does not confirm the appointment yet
        status = "REQUESTED";
        useSchedule(s);
    }

    // Used during booking and rescheduling to update the information from the schedule
    public void useSchedule(Schedule s) {
        schedule = s;
        professional = s.professional;
        location = s.location;
        startTime = s.availableFrom;
        endTime = s.availableTo;
    }

    public boolean overlaps(Appointment other) {
        return overlaps(other.startTime, other.endTime);
    }

    // Check for overlapping time intervals (back to back appointments are allowed)
    boolean overlaps(String from, String to) {
        return LocalDateTime.parse(startTime.replace(' ', 'T')).isBefore(LocalDateTime.parse(to.replace(' ', 'T')))
                && LocalDateTime.parse(from.replace(' ', 'T')).isBefore(LocalDateTime.parse(endTime.replace(' ', 'T')));
    }

    // Cancelled and requested appointments are not considered booked
    boolean isBooked() {
        return schedule != null && ("CONFIRMED".equals(status) || "ARRIVED".equals(status) || "COMPLETED".equals(status));
    }

    // Only confirmed appointments that have not ended can be modified
    boolean isChangeable() {
        return "CONFIRMED".equals(status) && schedule != null && schedule.booked && endTime.compareTo(Database.now()) > 0;
    }

    // Arrival can only be registered on the day of the appointment
    boolean arrivalDueToday(String now) {
        return "CONFIRMED".equals(status) && schedule != null && schedule.booked
                && startTime.startsWith(now.substring(0, 10));
    }

    public String describe() {
        return "#" + appointmentID + " " + patient.getName() + " | " + service.name + " | " + startTime.substring(0, 16)
                + "-" + endTime.substring(11, 16) + " | " + professional.getName() + " | " + status;
    }
}
