import java.sql.*;
import java.util.*;

// Responsible for storing and retrieving clinic locations
public class ClinicalLocationDB {
    ArrayList<ClinicalLocation> clinics = new ArrayList<>();

    // Load existing records from SQLite into the collection
    void load() throws Exception {
        ResultSet r = Database.query("SELECT * FROM ClinicalLocation");
        while (r.next()) clinics.add(new ClinicalLocation(r.getInt("clinicID"), r.getString("clinicName"), r.getString("address")));
    }

    // Search the collection based on the ID
    ClinicalLocation find(int id) {
        for (ClinicalLocation c : clinics) if (c.clinicID == id) return c;
        return null;
    }

    // Create a default clinic if there are no clinics in the database
    ClinicalLocation getDefault() throws Exception {
        if (clinics.isEmpty()) {
            int id = Database.insert("INSERT INTO ClinicalLocation (clinicName, address) VALUES (?, ?)", "First Clinic", "Montreal, QC");
            clinics.add(new ClinicalLocation(id, "First Clinic", "Montreal, QC"));
        }
        return clinics.get(0);
    }
}
