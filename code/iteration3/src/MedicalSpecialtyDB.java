import java.sql.*;
import java.util.*;

public class MedicalSpecialtyDB {
    ArrayList<MedicalSpecialty> specialties = new ArrayList<>();

    public void load() throws Exception {
        ResultSet r = Database.query("SELECT * FROM MedicalSpecialty");
        while (r.next()) specialties.add(new MedicalSpecialty(r.getInt("specialtyID"), r.getString("name")));
    }

    MedicalSpecialty find(int id) {
        for (MedicalSpecialty s : specialties) if (s.specialtyID == id) return s;
        return null;
    }

    MedicalSpecialty findOrCreate(String name) throws Exception {
        for (MedicalSpecialty s : specialties) if (s.name.equalsIgnoreCase(name)) return s;
        MedicalSpecialty s = new MedicalSpecialty(Database.run("INSERT INTO MedicalSpecialty (name) VALUES (?)", name), name);
        specialties.add(s);
        return s;
    }
}
