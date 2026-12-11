// Inheritance class of the HealthcareProfessional
public class Nurse extends HealthcareProfessional {
    public Nurse(String staffID, String firstName, String lastName, String hID, boolean isExt) {
        super(staffID, firstName, lastName, hID, isExt);
    }

    public String getType() { return "Nurse"; }

    public String getTitle() { return "Nurse Practitioner"; }
}
