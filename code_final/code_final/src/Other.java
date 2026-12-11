// Inheritance class of the HealthcareProfessional

public class Other extends HealthcareProfessional {
    public Other(String staffID, String firstName, String lastName, String hID, boolean isExt) {
        super(staffID, firstName, lastName, hID, isExt);
    }

    public String getType() { return "Other"; }
}
