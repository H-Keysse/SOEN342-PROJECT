import java.sql.*;
import java.util.*;

public class HealthcareProfessionalDB {
    private ArrayList<Staff> staff = new ArrayList<>();

    public void load(MedicalSpecialtyDB specialtyDB, ClinicalLocationDB clinicDB) throws Exception {
        ResultSet r = Database.query("SELECT * FROM Staff");
        while (r.next()) {
            String type = r.getString("type");
            if (type.equals("Administration")) {
                staff.add(new Administration(r.getString("staffID"), r.getString("firstName"), r.getString("lastName"), r.getString("aID")));
            } else {
                staff.add(HealthcareProfessional.create(type, r.getString("staffID"), r.getString("firstName"),
                        r.getString("lastName"), r.getString("hID"), r.getInt("isExt") == 1));
            }
        }
        r = Database.query("SELECT * FROM ProfessionalSpecialty");
        while (r.next()) find(r.getString("professionalID")).specialties.add(specialtyDB.find(r.getInt("specialtyID")));
        r = Database.query("SELECT * FROM StaffClinicalLocation");
        while (r.next()) {
            for (Staff s : staff) if (s.staffID.equals(r.getString("staffID"))) s.clinics.add(clinicDB.find(r.getInt("clinicID")));
        }
    }

    public HealthcareProfessional find(String staffID) {
        for (HealthcareProfessional hp : getProfessionals()) if (hp.staffID.equals(staffID)) return hp;
        return null;
    }

    public ArrayList<HealthcareProfessional> getProfessionals() {
        ArrayList<HealthcareProfessional> list = new ArrayList<>();
        for (Staff s : staff) if (s instanceof HealthcareProfessional) list.add((HealthcareProfessional) s);
        return list;
    }

    public HealthcareProfessional findOrCreate(String first, String last, String title, String specialty) throws Exception {
        for (HealthcareProfessional hp : getProfessionals()) {
            if (hp.firstName.equals(first) && hp.lastName.equals(last)) return hp;
        }
        String type = "SpecialistPhysician";
        if (title.startsWith("Nurse")) type = "Nurse";
        else if (specialty.equals("Family Medicine")) type = "FamilyPhysician";
        String id = String.format("S%03d", staff.size() + 1);
        String hID = String.format("HP%03d", getProfessionals().size() + 1);
        Database.run("INSERT INTO Staff (staffID, firstName, lastName, hID, isExt, type) VALUES (?, ?, ?, ?, 0, ?)",
                id, first, last, hID, type);
        HealthcareProfessional hp = HealthcareProfessional.create(type, id, first, last, hID, false);
        staff.add(hp);
        return hp;
    }

    public void addSpecialty(HealthcareProfessional hp, MedicalSpecialty s) throws Exception {
        if (hp.specialties.contains(s)) return;
        Database.run("INSERT INTO ProfessionalSpecialty VALUES (?, ?)", hp.staffID, s.specialtyID);
        hp.specialties.add(s);
    }

    public void addClinic(Staff s, ClinicalLocation c) throws Exception {
        if (s.clinics.contains(c)) return;
        Database.run("INSERT INTO StaffClinicalLocation VALUES (?, ?)", s.staffID, c.clinicID);
        s.clinics.add(c);
    }
}