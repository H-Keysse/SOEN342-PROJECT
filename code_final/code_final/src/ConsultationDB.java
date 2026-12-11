import java.sql.*;
import java.util.*;

// Class is responsible for storing and retrieving consultations
public class ConsultationDB {
    ArrayList<Consultation> consultations = new ArrayList<>();

    // Load existing records from SQLite into the collection
    void load(AppointmentDB appointmentDB, ClinicalRecordDB recordDB) throws Exception {
        ResultSet r = Database.query("SELECT * FROM Consultation");
        while (r.next()) {
            consultations.add(new Consultation(r.getInt("consultationID"), r.getString("startTime"), r.getString("endTime"),
                    r.getString("observation"), r.getString("diagnosis"), r.getString("treatmentRec"),
                    r.getString("followUpReq"), r.getString("status"), appointmentDB.find(r.getInt("appointmentID")),
                    recordDB.find(r.getString("recordId"))));
        }
    }

    // Only return completed consultations when viewing the clinical history
    ArrayList<Consultation> findByRecord(ClinicalRecord record) {
        ArrayList<Consultation> list = new ArrayList<>();
        for (Consultation c : consultations) if (c.record == record && "COMPLETED".equals(c.status)) list.add(c);
        return list;
    }

    // Save the new consultation and assign its generated ID
    void addConsultation(Consultation c) throws Exception {
        c.consultationID = Database.insert("INSERT INTO Consultation (startTime, status, appointmentID, recordId) VALUES (?, ?, ?, ?)",
                c.startTime, c.status, c.appointment.appointmentID, c.record.recordId);
    }

    // Save the clinical information and status of the consultation
    void updateConsultation(Consultation c) throws Exception {
        if (Database.run("UPDATE Consultation SET endTime = ?, observation = ?, diagnosis = ?, treatmentRec = ?, followUpReq = ?, "
                + "status = ? WHERE consultationID = ?", c.endTime, c.observation, c.diagnosis, c.treatmentRec,
                c.followUpReq, c.status, c.consultationID) != 1) throw new SQLException("The consultation was not updated.");
    }
}
