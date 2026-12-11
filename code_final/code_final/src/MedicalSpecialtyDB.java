import java.sql.*;
import java.util.*;

// Responsible for storing and retrieving medical specialties
public class MedicalSpecialtyDB {
    ArrayList<MedicalSpecialty> specialties = new ArrayList<>();

    // Load existing records from SQLite into the collection
    void load() throws Exception {
        ResultSet r = Database.query("SELECT * FROM MedicalSpecialty");
        while (r.next()) specialties.add(new MedicalSpecialty(r.getInt("specialtyID"), r.getString("name")));
    }

    // Search the collection based on the ID
    MedicalSpecialty find(int id) {
        for (MedicalSpecialty s : specialties) if (s.specialtyID == id) return s;
        return null;
    }

    // Reuse an existing specialty or create it if missing during import
    MedicalSpecialty findOrCreate(String name) throws Exception {
        for (MedicalSpecialty s : specialties) if (s.name.equalsIgnoreCase(name)) return s;
        MedicalSpecialty s = new MedicalSpecialty(Database.insert("INSERT INTO MedicalSpecialty (name) VALUES (?)", name), name);
        specialties.add(s);
        return s;
    }
}
