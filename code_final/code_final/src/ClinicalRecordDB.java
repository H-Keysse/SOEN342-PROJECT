import java.sql.*;
import java.util.*;

// Responsible for storing and retrieving clinical records from database
public class ClinicalRecordDB {
    ArrayList<ClinicalRecord> records = new ArrayList<>();

    // Load existing records from SQLite into the collection
    void load(PatientDB patientDB) throws Exception {
        ResultSet r = Database.query("SELECT * FROM ClinicalRecord");
        while (r.next()) records.add(new ClinicalRecord(r.getString("recordId"), patientDB.find(r.getString("patientID"))));
    }

    // Search the collection based on the ID of the clinical records
    ClinicalRecord find(String id) {
        for (ClinicalRecord c : records) if (c.recordId.equals(id)) return c;
        return null;
    }

    // Find the clinical record associated with the patients
    ClinicalRecord findByPatient(Patient p) {
        for (ClinicalRecord c : records) if (c.patient == p) return c;
        return null;
    }

    // Reuse the existing clinical record or create one for the first consultation
    ClinicalRecord getRecord(Patient p) throws Exception {
        ClinicalRecord existing = findByPatient(p);
        if (existing != null) return existing;
        ClinicalRecord c = new ClinicalRecord("R" + p.patientID, p);
        if (Database.run("INSERT INTO ClinicalRecord VALUES (?, ?)", c.recordId, p.patientID) != 1) {
            throw new SQLException("The clinical record was not created.");
        }
        records.add(c);
        return c;
    }
}
