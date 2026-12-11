import java.time.LocalDate;
import java.sql.*;
import java.util.*;

// Responsible for storing and retrieving waiting list entries
public class WaitlistDB {
    ArrayList<WaitingListEntry> entries = new ArrayList<>();

    // Load existing records from SQLite into the collection
    void load(PatientDB patientDB, HealthcareProfessionalDB professionalDB, MedicalSpecialtyDB specialtyDB,
              AppointmentDB appointmentDB) throws Exception {
        ResultSet r = Database.query("SELECT * FROM WaitingListEntry ORDER BY waitingListEntryID");
        while (r.next()) {
            entries.add(new WaitingListEntry(r.getInt("waitingListEntryID"), r.getInt("priority"), r.getString("requestedFrom"),
                    r.getString("requestedTo"), r.getString("status"), patientDB.find(r.getString("patientID")),
                    professionalDB.find(r.getString("professionalID")),
                    r.getObject("specialtyID") == null ? null : specialtyDB.find(r.getInt("specialtyID")),
                    r.getObject("appointmentID") == null ? null : appointmentDB.find(r.getInt("appointmentID"))));
        }
    }

    // Find active entries in priority order (1 is the highest)
    ArrayList<WaitingListEntry> findWaiting(Schedule slot) {
        ArrayList<WaitingListEntry> list = new ArrayList<>();
        for (int p = 1; p <= 10; p++) {
            for (WaitingListEntry e : entries) {
                if (e.priority == p && e.status.equals("WAITING") && e.appointment == null && (slot == null || e.wants(slot))) list.add(e);
            }
        }
        return list;
    }

    // Validate the preferences and date range before saving the waiting list entry
    void addEntry(WaitingListEntry e) throws Exception {
        checkPriority(e.priority);
        if (e.professional == null && e.specialty == null && e.requestedFrom == null) {
            throw new IllegalArgumentException("Select a professional, specialty or date range.");
        }
        if ((e.requestedFrom == null) != (e.requestedTo == null)
                || (e.requestedFrom != null && LocalDate.parse(e.requestedFrom).isAfter(LocalDate.parse(e.requestedTo)))) {
            throw new IllegalArgumentException("Supply both date bounds in order.");
        }
        e.entryID = Database.insert("INSERT INTO WaitingListEntry (priority, requestedFrom, requestedTo, status, patientID, "
                + "professionalID, specialtyID) VALUES (?, ?, ?, ?, ?, ?, ?)", e.priority, e.requestedFrom, e.requestedTo,
                e.status, e.patient.patientID, e.professional == null ? null : e.professional.staffID,
                e.specialty == null ? null : e.specialty.specialtyID);
        entries.add(e);
    }

    // Update only entries still waiting and not associated with a booking
    void updateEntry(WaitingListEntry e, int priority, String status, Integer appointmentID) throws Exception {
        checkPriority(priority);
        if (!entries.contains(e) || !"WAITING".equals(e.status) || e.appointment != null) {
            throw new IllegalArgumentException("Select an active waiting-list entry.");
        }
        if (Database.run("UPDATE WaitingListEntry SET priority = ?, status = ?, appointmentID = ? "
                        + "WHERE waitingListEntryID = ? AND status = 'WAITING' AND appointmentID IS NULL",
                priority, status, appointmentID, e.entryID) != 1) throw new SQLException("Waiting-list entry was not updated.");
    }

    // Priority must be between 1 and 10
    private void checkPriority(int priority) {
        if (priority < 1 || priority > 10) throw new IllegalArgumentException("Priority must be from 1 to 10.");
    }
}
