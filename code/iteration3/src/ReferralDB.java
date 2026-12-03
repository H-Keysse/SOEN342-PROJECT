import java.sql.*;
import java.util.*;

public class ReferralDB {
    ArrayList<Referral> referrals = new ArrayList<>();

    public void load(PatientDB patientDB, HealthcareProfessionalDB professionalDB, MedicalSpecialtyDB specialtyDB) throws Exception {
        ResultSet r = Database.query("SELECT * FROM Referral");
        while (r.next()) {
            referrals.add(new Referral(r.getInt("referralID"), r.getString("reason"), r.getInt("priority"),
                    r.getString("type"), r.getString("status"), patientDB.find(r.getString("patientID")),
                    professionalDB.find(r.getString("referringProfessionalID")),
                    professionalDB.find(r.getString("requestedProfessionalID")), specialtyDB.find(r.getInt("specialtyID"))));
        }
    }

    public Referral find(int id) {
        for (Referral r : referrals) if (r.referralID == id) return r;
        return null;
    }

    public void addReferral(Referral r) throws Exception {
        r.referralID = Database.run("INSERT INTO Referral (reason, priority, type, status, patientID, referringProfessionalID, "
                + "requestedProfessionalID, specialtyID) VALUES (?, ?, ?, ?, ?, ?, ?, ?)", r.reason, r.priority, r.type,
                r.status, r.patient.patientID, r.referringProfessional.staffID,
                r.requestedProfessional == null ? null : r.requestedProfessional.staffID,
                r.specialty == null ? null : r.specialty.specialtyID);
        referrals.add(r);
    }
}