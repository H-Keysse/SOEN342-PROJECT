// Class that inherits from staff, represents the administration staff
public class Administration extends Staff {
    String aID;

    public Administration(String staffID, String firstName, String lastName, String aID) {
        super(staffID, firstName, lastName);
        this.aID = aID;
    }

    public String getType() { return "Administration"; }
}
