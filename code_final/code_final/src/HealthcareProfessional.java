import java.util.ArrayList;
import java.util.Locale;

// Common attributes and functions for all healthcare professional types (the class is abstract)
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

    // Search through all the specialties associated with the professional
    boolean matchesSpecialty(String text) {
        for (MedicalSpecialty specialty : specialties) {
            if (specialty.name.toLowerCase(Locale.ROOT).contains(text)) return true;
        }
        return false;
    }

    public String getName() { return getTitle() + " " + firstName + " " + lastName; }

    // Create the appropriate subclass based on the staff type
    public static HealthcareProfessional create(String type, String id, String first, String last, String hID, boolean ext) {
        if (type.equals("FamilyPhysician")) return new FamilyPhysician(id, first, last, hID, ext);
        if (type.equals("SpecialistPhysician")) return new SpecialistPhysician(id, first, last, hID, ext);
        if (type.equals("Nurse")) return new Nurse(id, first, last, hID, ext);
        return new Other(id, first, last, hID, ext);
    }
}
