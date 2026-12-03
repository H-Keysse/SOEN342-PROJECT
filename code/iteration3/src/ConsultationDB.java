import java.sql.*;
import java.util.*;

public class ConsultationDB {
    private ArrayList<Consultation> consultations = new ArrayList<>();

    public void load(AppointmentDB appointmentDB, ClinicalRecordDB recordDB) throws Exception {
        ResultSet r = Database.query("SELECT * FROM Consultation");
        while (r.next()) {
            consultations.add(new Consultation(r.getInt("consultationID"), r.getString("startTime"), r.getString("endTime"),
                    r.getString("observation"), r.getString("diagnosis"), r.getString("treatmentRec"),
                    r.getString("followUpReq"), r.getString("status"), appointmentDB.find(r.getInt("appointmentID")),
                    recordDB.find(r.getString("recordId"))));
        }
    }

    public ArrayList<Consultation> findByRecord(ClinicalRecord record) {
        ArrayList<Consultation> list = new ArrayList<>();
        for (Consultation c : consultations) if (c.record == record) list.add(c);
        return list;
    }

    public void addConsultation(Consultation c) throws Exception {
        c.consultationID = Database.run("INSERT INTO Consultation (startTime, status, appointmentID, recordId) VALUES (?, ?, ?, ?)",
                c.startTime, c.status, c.appointment.appointmentID, c.record.recordId);
        consultations.add(c);
    }

    public void updateConsultation(Consultation c) throws Exception {
        Database.run("UPDATE Consultation SET endTime = ?, observation = ?, diagnosis = ?, treatmentRec = ?, followUpReq = ?, "
                + "status = ? WHERE consultationID = ?", c.endTime, c.observation, c.diagnosis, c.treatmentRec,
                c.followUpReq, c.status, c.consultationID);
    }
}