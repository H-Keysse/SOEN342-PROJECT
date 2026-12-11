// Represents a request for an appointment that has not been booked yet
public class WaitingListEntry {
    int entryID, priority;
    String requestedFrom, requestedTo, status;
    Patient patient;
    HealthcareProfessional professional;
    MedicalSpecialty specialty;
    Appointment appointment;
    // Constructor initializing all parameters
    public WaitingListEntry(int entryID, int priority, String requestedFrom, String requestedTo, String status,
                            Patient patient, HealthcareProfessional professional, MedicalSpecialty specialty,
                            Appointment appointment) {
        this.entryID = entryID;
        this.priority = priority;
        this.requestedFrom = requestedFrom;
        this.requestedTo = requestedTo;
        this.status = status;
        this.patient = patient;
        this.professional = professional;
        this.specialty = specialty;
        this.appointment = appointment;
    }

    // Check whether the released slot matches the patients preferences and date range
    public boolean wants(Schedule s) {
        String day = s.availableFrom.substring(0, 10);
        return status.equals("WAITING")
                && appointment == null
                && (professional == null || professional == s.professional)
                && (specialty == null || s.professional.specialties.contains(specialty))
                && (requestedFrom == null || (day.compareTo(requestedFrom) >= 0 && day.compareTo(requestedTo) <= 0));
    }

    public String describe() {
        return "#" + entryID + " priority " + priority + " | " + patient.getName() + " (" + patient.number + ") | "
                + (professional == null ? "" : professional.getName() + " ") + (specialty == null ? "" : specialty.name + " ")
                + (requestedFrom == null ? "" : requestedFrom + " to " + requestedTo);
    }
}
