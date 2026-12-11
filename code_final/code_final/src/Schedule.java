// The schedule class contains the availability slot of a professional at a specific clinic
public class Schedule {
    int scheduleID;
    String availableFrom, availableTo;
    // Whether the slot is reserved by an appointment
    boolean booked;
    HealthcareProfessional professional;
    ClinicalLocation location;
    // Constructor initializing all attributes
    public Schedule(int scheduleID, String availableFrom, String availableTo, boolean booked,
                    HealthcareProfessional professional, ClinicalLocation location) {
        this.scheduleID = scheduleID;
        this.availableFrom = availableFrom;
        this.availableTo = availableTo;
        this.booked = booked;
        this.professional = professional;
        this.location = location;
    }

    public String describe() {
        return professional.getName() + " (" + professional.getSpecialty() + ") | " + availableFrom.substring(0, 16)
                + "-" + availableTo.substring(11, 16) + " | " + location.clinicName;
    }
}
