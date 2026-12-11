// Class for Patient, with its attributes initialized in the constructor and the getter.

public class Patient {
    String patientID, firstName, lastName, birthDate, number;

    public Patient(String patientID, String firstName, String lastName, String birthDate, String number) {
        this.patientID = patientID;
        this.firstName = firstName;
        this.lastName = lastName;
        this.birthDate = birthDate;
        this.number = number;
    }

    public String getName() { return firstName + " " + lastName; }
}
