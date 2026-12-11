import java.sql.*;
import java.util.*;

// Responsible for storing and retrieving referrals
public class ReferralDB {
    ArrayList<Referral> referrals = new ArrayList<>();

    // Load existing records from SQLite into the collection
    void load(PatientDB patientDB, HealthcareProfessionalDB professionalDB, MedicalSpecialtyDB specialtyDB) throws Exception {
        ResultSet r = Database.query("SELECT * FROM Referral");
        while (r.next()) {
            String requestedID = r.getString("requestedProfessionalID");
            HealthcareProfessional issuer = professionalDB.find(r.getString("referringProfessionalID"));
            HealthcareProfessional requested = professionalDB.find(requestedID);
            if (issuer == null || (requestedID != null && requested == null)) {
                throw new SQLException("Invalid professional reference on referral #" + r.getInt("referralID"));
            }
            referrals.add(new Referral(r.getInt("referralID"), r.getString("reason"), r.getInt("priority"),
                    r.getString("type"), r.getString("status"), patientDB.find(r.getString("patientID")),
                    issuer, requested,
                    r.getObject("specialtyID") == null ? null : specialtyDB.find(r.getInt("specialtyID"))));
        }
    }

    // Search the collection based on the ID
    Referral find(int id) {
        for (Referral r : referrals) if (r.referralID == id) return r;
        return null;
    }

    // Save the referral and return the generated ID
    int addReferral(Referral r) throws Exception {
        return Database.insert("INSERT INTO Referral (reason, priority, type, status, patientID, referringProfessionalID, "
                + "requestedProfessionalID, specialtyID) VALUES (?, ?, ?, ?, ?, ?, ?, ?)", r.reason, r.priority, r.type,
                r.status, r.patient.patientID, r.referringProfessional.staffID,
                r.requestedProfessional == null ? null : r.requestedProfessional.staffID,
                r.specialty == null ? null : r.specialty.specialtyID);
    }
}
