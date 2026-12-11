// Inheritance class of the HealthcareProfessional

public class FamilyPhysician extends HealthcareProfessional {
    public FamilyPhysician(String staffID, String firstName, String lastName, String hID, boolean isExt) {
        super(staffID, firstName, lastName, hID, isExt);
    }

    public String getType() { return "FamilyPhysician"; }
}
