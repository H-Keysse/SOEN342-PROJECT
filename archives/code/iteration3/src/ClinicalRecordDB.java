import java.sql.*;
import java.util.*;

public class ClinicalRecordDB {
    private ArrayList<ClinicalRecord> records = new ArrayList<>();

    public void load(PatientDB patientDB) throws Exception {
        ResultSet r = Database.query("SELECT * FROM ClinicalRecord");
        while (r.next()) records.add(new ClinicalRecord(r.getString("recordId"), patientDB.find(r.getString("patientID"))));
    }

    public ClinicalRecord find(String id) {
        for (ClinicalRecord c : records) if (c.recordId.equals(id)) return c;
        return null;
    }

    public ClinicalRecord getRecord(Patient p) throws Exception {
        for (ClinicalRecord c : records) if (c.patient == p) return c;
        ClinicalRecord c = new ClinicalRecord("R" + p.patientID, p);
        Database.run("INSERT INTO ClinicalRecord VALUES (?, ?)", c.recordId, p.patientID);
        records.add(c);
        return c;
    }
}