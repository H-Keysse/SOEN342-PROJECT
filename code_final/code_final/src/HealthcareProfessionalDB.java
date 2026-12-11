import java.sql.*;
import java.util.*;

// Responsible for storing and retrieving staff and healthcare professionals
public class HealthcareProfessionalDB {
    ArrayList<Staff> staff = new ArrayList<>();

    // Load existing records from SQLite into the collection
    void load(MedicalSpecialtyDB specialtyDB, ClinicalLocationDB clinicDB) throws Exception {
        ResultSet r = Database.query("SELECT * FROM Staff");
        while (r.next()) {
            // Create the staff object based on its actual role/type
            String type = r.getString("type");
            if (type.equals("Administration")) {
                staff.add(new Administration(r.getString("staffID"), r.getString("firstName"), r.getString("lastName"), r.getString("aID")));
            } else {
                staff.add(HealthcareProfessional.create(type, r.getString("staffID"), r.getString("firstName"),
                        r.getString("lastName"), r.getString("hID"), r.getInt("isExt") == 1));
            }
        }
        // Reconstruct the specialty and clinic associations
        r = Database.query("SELECT * FROM ProfessionalSpecialty");
        while (r.next()) find(r.getString("professionalID")).specialties.add(specialtyDB.find(r.getInt("specialtyID")));
        r = Database.query("SELECT * FROM StaffClinicalLocation");
        while (r.next()) {
            for (Staff s : staff) if (s.staffID.equals(r.getString("staffID"))) s.clinics.add(clinicDB.find(r.getInt("clinicID")));
        }
    }

    // Search the collection based on the ID
    HealthcareProfessional find(String staffID) {
        Staff member = findStaff(staffID);
        return member instanceof HealthcareProfessional hp ? hp : null;
    }

    Staff findStaff(String staffID) {
        for (Staff member : staff) if (member.staffID.equals(staffID)) return member;
        return null;
    }

    ArrayList<HealthcareProfessional> getProfessionals() {
        ArrayList<HealthcareProfessional> list = new ArrayList<>();
        for (Staff s : staff) if (s instanceof HealthcareProfessional) list.add((HealthcareProfessional) s);
        return list;
    }

    // Used when importing availability from CSV, reuse a matching professional if possible
    HealthcareProfessional findOrCreate(String first, String last, String title, String specialty) throws Exception {
        boolean nurse = title.toLowerCase(Locale.ROOT).startsWith("nurse");
        HealthcareProfessional match = null;
        for (HealthcareProfessional hp : getProfessionals()) {
            if (hp.firstName.equalsIgnoreCase(first) && hp.lastName.equalsIgnoreCase(last) && (hp instanceof Nurse) == nurse) {
                if (match != null) throw new IllegalArgumentException("This name and title match more than one professional.");
                match = hp;
            }
        }
        // Reject ambiguous matches instead of choosing the wrong professional
        if (match != null) {
            if (match.isExt) throw new IllegalArgumentException("The matched professional is an external referrer.");
            return match;
        }
        String type = "SpecialistPhysician";
        if (nurse) type = "Nurse";
        else if (specialty.equalsIgnoreCase("Family Medicine")) type = "FamilyPhysician";
        String id = String.format("S%03d", staff.size() + 1);
        String hID = String.format("HP%03d", getProfessionals().size() + 1);
        Database.run("INSERT INTO Staff (staffID, firstName, lastName, hID, isExt, type) VALUES (?, ?, ?, ?, 0, ?)",
                id, first, last, hID, type);
        HealthcareProfessional hp = HealthcareProfessional.create(type, id, first, last, hID, false);
        staff.add(hp);
        return hp;
    }

    // Add the specialty association only if it doesnt already exist
    void addSpecialty(HealthcareProfessional hp, MedicalSpecialty s) throws Exception {
        if (hp.specialties.contains(s)) return;
        Database.run("INSERT INTO ProfessionalSpecialty VALUES (?, ?)", hp.staffID, s.specialtyID);
        hp.specialties.add(s);
    }

    // Add the clinic association only if it doesnt already exist
    void addClinic(Staff s, ClinicalLocation c) throws Exception {
        if (s.clinics.contains(c)) return;
        Database.run("INSERT INTO StaffClinicalLocation VALUES (?, ?)", s.staffID, c.clinicID);
        s.clinics.add(c);
    }
}
