import java.util.ArrayList;
// Abstract class for the staffs
public abstract class Staff {
    String staffID, firstName, lastName;
    ArrayList<ClinicalLocation> clinics = new ArrayList<>();

    public Staff(String staffID, String firstName, String lastName) {
        this.staffID = staffID;
        this.firstName = firstName;
        this.lastName = lastName;
    }

    public abstract String getType();
}
