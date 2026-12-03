import java.sql.*;
import java.util.*;

public class WaitlistDB {
    private ArrayList<WaitingListEntry> entries = new ArrayList<>();

    public void load(PatientDB patientDB, HealthcareProfessionalDB professionalDB, MedicalSpecialtyDB specialtyDB,
              AppointmentDB appointmentDB) throws Exception {
        ResultSet r = Database.query("SELECT * FROM WaitingListEntry ORDER BY priority");
        while (r.next()) {
            entries.add(new WaitingListEntry(r.getInt("waitingListEntryID"), r.getInt("priority"), r.getString("requestedFrom"),
                    r.getString("requestedTo"), r.getString("status"), patientDB.find(r.getString("patientID")),
                    professionalDB.find(r.getString("professionalID")), specialtyDB.find(r.getInt("specialtyID")),
                    appointmentDB.find(r.getInt("appointmentID"))));
        }
    }

    public ArrayList<WaitingListEntry> findWaiting(Schedule slot) {
        ArrayList<WaitingListEntry> list = new ArrayList<>();
        for (int p = 1; p <= 10; p++) {
            for (WaitingListEntry e : entries) {
                if (e.priority == p && e.status.equals("WAITING") && (slot == null || e.wants(slot))) list.add(e);
            }
        }
        return list;
    }

    public void addEntry(WaitingListEntry e) throws Exception {
        e.entryID = Database.run("INSERT INTO WaitingListEntry (priority, requestedFrom, requestedTo, status, patientID, "
                + "professionalID, specialtyID) VALUES (?, ?, ?, ?, ?, ?, ?)", e.priority, e.requestedFrom, e.requestedTo,
                e.status, e.patient.patientID, e.professional == null ? null : e.professional.staffID,
                e.specialty == null ? null : e.specialty.specialtyID);
        entries.add(e);
    }

    public void updateEntry(WaitingListEntry e) throws Exception {
        Database.run("UPDATE WaitingListEntry SET priority = ?, status = ?, appointmentID = ? WHERE waitingListEntryID = ?",
                e.priority, e.status, e.appointment == null ? null : e.appointment.appointmentID, e.entryID);
    }
}