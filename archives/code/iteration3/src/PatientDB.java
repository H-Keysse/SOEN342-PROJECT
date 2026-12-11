import java.sql.*;
import java.util.*;

public class PatientDB {
    ArrayList<Patient> patients = new ArrayList<>();

    public void load() throws Exception {
        ResultSet r = Database.query("SELECT * FROM Patient");
        while (r.next()) {
            patients.add(new Patient(r.getString("patientID"), r.getString("firstName"), r.getString("lastName"),
                    r.getString("birthDate"), r.getString("number")));
        }
    }

    public ArrayList<Patient> searchPatient(String text) {
        ArrayList<Patient> list = new ArrayList<>();
        for (Patient p : patients) if (p.getName().toLowerCase().contains(text.toLowerCase())) list.add(p);
        return list;
    }

    public Patient find(String id) {
        for (Patient p : patients) if (p.patientID.equals(id)) return p;
        return null;
    }

    public Patient addPatient(String first, String last, String birthDate, String number) throws Exception {
        String id = String.format("P%03d", patients.size() + 1);
        Database.run("INSERT INTO Patient VALUES (?, ?, ?, ?, ?)", id, first, last, birthDate, number);
        Patient p = new Patient(id, first, last, birthDate, number);
        patients.add(p);
        return p;
    }
}
