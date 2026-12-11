// Inheritance class of Healthcare Professional
public class SpecialistPhysician extends HealthcareProfessional {
    public SpecialistPhysician(String staffID, String firstName, String lastName, String hID, boolean isExt) {
        super(staffID, firstName, lastName, hID, isExt);
    }

    public String getType() { return "SpecialistPhysician"; }
}
