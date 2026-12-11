import java.sql.*;
import java.util.*;

public class ClinicalLocationDB {
    private ArrayList<ClinicalLocation> clinics = new ArrayList<>();

    public void load() throws Exception {
        ResultSet r = Database.query("SELECT * FROM ClinicalLocation");
        while (r.next()) clinics.add(new ClinicalLocation(r.getInt("clinicID"), r.getString("clinicName"), r.getString("address")));
    }

    public ClinicalLocation find(int id) {
        for (ClinicalLocation c : clinics) if (c.clinicID == id) return c;
        return null;
    }

    public ClinicalLocation getDefault() throws Exception {
        if (clinics.isEmpty()) {
            int id = Database.run("INSERT INTO ClinicalLocation (clinicName, address) VALUES (?, ?)", "First Clinic", "Montreal, QC");
            clinics.add(new ClinicalLocation(id, "First Clinic", "Montreal, QC"));
        }
        return clinics.get(0);
    }
}