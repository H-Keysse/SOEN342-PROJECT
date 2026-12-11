import java.sql.*;
import java.time.LocalDate;
import java.util.*;

// Responsible for storing and retrieving patients
public class PatientDB {
    ArrayList<Patient> patients = new ArrayList<>();

    // Load existing records from SQLite into the collection
    void load() throws Exception {
        ResultSet r = Database.query("SELECT * FROM Patient");
        while (r.next()) {
            patients.add(new Patient(r.getString("patientID"), r.getString("firstName"), r.getString("lastName"),
                    r.getString("birthDate"), r.getString("number")));
        }
    }

    // Search by name, birth date or telephone number
    ArrayList<Patient> searchPatient(String text) {
        ArrayList<Patient> list = new ArrayList<>();
        String query = text.strip().toLowerCase(Locale.ROOT);
        // Remove the telephone formatting so it can be compared using digits only
        String phone = query.matches("[0-9+(). -]+") ? query.replaceAll("[^0-9]", "") : "";
        String[] terms = query.split("\\s+");
        for (Patient p : patients) {
            String name = p.getName().toLowerCase(Locale.ROOT);
            boolean nameMatches = true;
            for (String term : terms) if (!name.contains(term)) nameMatches = false;
            if (nameMatches || query.equals(p.birthDate)
                    || (!phone.isEmpty() && phone.equals(p.number.replaceAll("[^0-9]", "")))) list.add(p);
        }
        return list;
    }

    // Search the collection based on the ID
    Patient find(String id) {
        for (Patient p : patients) if (p.patientID.equals(id)) return p;
        return null;
    }

    // Validate and register a new patient before adding it to the collection
    Patient addPatient(String first, String last, String birthDate, String number) throws Exception {
        // Validation of mandatory patient information (telephone must contain digits)
        if (first.isBlank() || last.isBlank() || number.replaceAll("[^0-9]", "").isEmpty()) {
            throw new IllegalArgumentException("First name, last name and telephone number are required.");
        }
        // Make sure the birth date entered is not after the current date
        if (LocalDate.parse(birthDate).isAfter(LocalDate.parse(Database.now().substring(0, 10)))) {
            throw new IllegalArgumentException("Birth date cannot be in the future.");
        }
        String id = String.format("P%03d", patients.size() + 1); // generates patient ID (P001, P002, etc)
        if (Database.run("INSERT INTO Patient VALUES (?, ?, ?, ?, ?)", id, first, last, birthDate, number) != 1) {
            throw new SQLException("The patient was not registered.");
        }
        // Create the Patient instance and add it to the collection after successful insertion
        Patient p = new Patient(id, first, last, birthDate, number);
        patients.add(p);
        return p;
    }
}
