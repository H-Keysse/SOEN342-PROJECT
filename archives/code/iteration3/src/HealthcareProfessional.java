import java.util.ArrayList;

public abstract class HealthcareProfessional extends Staff {
    String hID;
    boolean isExt;
    ArrayList<MedicalSpecialty> specialties = new ArrayList<>();

    public HealthcareProfessional(String staffID, String firstName, String lastName, String hID, boolean isExt) {
        super(staffID, firstName, lastName);
        this.hID = hID;
        this.isExt = isExt;
    }

    public String getTitle() { return "Dr."; }

    public String getSpecialty() {
        return specialties.isEmpty() ? "" : specialties.get(0).name;
    }

    public String getName() { return getTitle() + " " + firstName + " " + lastName; }

    public static HealthcareProfessional create(String type, String id, String first, String last, String hID, boolean ext) {
        if (type.equals("FamilyPhysician")) return new FamilyPhysician(id, first, last, hID, ext);
        if (type.equals("SpecialistPhysician")) return new SpecialistPhysician(id, first, last, hID, ext);
        if (type.equals("Nurse")) return new Nurse(id, first, last, hID, ext);
        return new Other(id, first, last, hID, ext);
    }
}
