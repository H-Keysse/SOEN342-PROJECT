import java.sql.*;
import java.util.*;

public class AppointmentDB {
    ArrayList<Appointment> appointments = new ArrayList<>();

    public void load(PatientDB patientDB, ScheduleDB scheduleDB, ReferralDB referralDB, ResourceDB resourceDB,
              HealthcareProfessionalDB professionalDB, ClinicalLocationDB clinicDB) throws Exception {
        ResultSet r = Database.query("SELECT * FROM Appointment");
        while (r.next()) {
            Appointment a = new Appointment(patientDB.find(r.getString("patientID")),
                    MedicalService.find(r.getString("serviceName")), new Schedule(0, r.getString("startTime"),
                    r.getString("endTime"), true, professionalDB.find(r.getString("professionalID")),
                    clinicDB.find(r.getInt("clinicID"))));
            a.schedule = scheduleDB.find(r.getInt("scheduleID"));
            a.appointmentID = r.getInt("appointmentID");
            a.status = r.getString("status");
            a.arrivalTime = r.getString("arrivalTime");
            a.additionalNotes = r.getString("additionalNotes");
            a.referral = referralDB.find(r.getInt("referralID"));
            appointments.add(a);
        }
        r = Database.query("SELECT * FROM AppointmentResource");
        while (r.next()) find(r.getInt("appointmentID")).resources.add(resourceDB.find(r.getInt("resourceID")));
    }

    public Appointment find(int id) {
        for (Appointment a : appointments) if (a.appointmentID == id) return a;
        return null;
    }

    public ArrayList<Appointment> findUpcoming(Patient p) {
        ArrayList<Appointment> list = new ArrayList<>();
        for (Appointment a : appointments) {
            if (a.patient == p && (a.status.equals("CONFIRMED") || a.status.equals("ARRIVED"))) list.add(a);
        }
        return list;
    }

    public void addAppointment(Appointment a) throws Exception {
        a.appointmentID = Database.run("INSERT INTO Appointment (status, startTime, endTime, serviceName, patientID, "
                + "professionalID, clinicID, scheduleID, referralID) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)", a.status,
                a.startTime, a.endTime, a.service.name, a.patient.patientID,
                a.professional.staffID, a.location.clinicID, a.schedule.scheduleID,
                a.referral == null ? null : a.referral.referralID);
        saveResources(a);
        appointments.add(a);
    }

    public void updateAppointment(Appointment a) throws Exception {
        Database.run("UPDATE Appointment SET status = ?, startTime = ?, endTime = ?, arrivalTime = ?, additionalNotes = ?, "
                + "professionalID = ?, clinicID = ?, scheduleID = ? WHERE appointmentID = ?", a.status,
                a.startTime, a.endTime, a.arrivalTime, a.additionalNotes,
                a.professional.staffID, a.location.clinicID, a.schedule == null ? null : a.schedule.scheduleID,
                a.appointmentID);
        saveResources(a);
    }

    private void saveResources(Appointment a) throws Exception {
        Database.run("DELETE FROM AppointmentResource WHERE appointmentID = ?", a.appointmentID);
        for (Resource r : a.resources) Database.run("INSERT INTO AppointmentResource VALUES (?, ?)", a.appointmentID, r.resourceID);
    }
}