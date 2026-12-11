import java.sql.*;
import java.util.*;

// Responsible for storing and retrieving appointments for the entire project
public class AppointmentDB {
    ArrayList<Appointment> appointments = new ArrayList<>();

    // Load existing records from SQLite into the collection
    void load(PatientDB patientDB, ScheduleDB scheduleDB, ReferralDB referralDB, ResourceDB resourceDB,
              HealthcareProfessionalDB professionalDB, ClinicalLocationDB clinicDB) throws Exception {
        ResultSet r = Database.query("SELECT * FROM Appointment");
        while (r.next()) {
            MedicalService service = MedicalService.find(r.getString("serviceName"));
            if (service == null) throw new SQLException("Unknown service on appointment #" + r.getInt("appointmentID"));
            Appointment a = new Appointment(patientDB.find(r.getString("patientID")),
                    service, new Schedule(0, r.getString("startTime"),
                    r.getString("endTime"), true, professionalDB.find(r.getString("professionalID")),
                    clinicDB.find(r.getInt("clinicID"))));
            a.schedule = r.getObject("scheduleID") == null ? null : scheduleDB.find(r.getInt("scheduleID"));
            a.appointmentID = r.getInt("appointmentID");
            a.status = r.getString("status");
            a.arrivalTime = r.getString("arrivalTime");
            a.additionalNotes = r.getString("additionalNotes");
            a.referral = r.getObject("referralID") == null ? null : referralDB.find(r.getInt("referralID"));
            appointments.add(a);
        }
        // Reconstruct the associations between appointments and resources
        r = Database.query("SELECT * FROM AppointmentResource");
        while (r.next()) find(r.getInt("appointmentID")).resources.add(resourceDB.find(r.getInt("resourceID")));
    }

    // Search the collection based on the ID
    Appointment find(int id) {
        for (Appointment a : appointments) if (a.appointmentID == id) return a;
        return null;
    }

    // Get the patients confirmed appointments that can still be modified
    ArrayList<Appointment> findUpcoming(Patient p) {
        ArrayList<Appointment> list = new ArrayList<>();
        for (Appointment a : appointments) {
            if (a.patient == p && a.isChangeable()) list.add(a);
        }
        return list;
    }

    // Check for overlapping bookings, ignoring the appointment being modified
    boolean professionalBusy(HealthcareProfessional hp, String from, String to, Appointment except) {
        for (Appointment a : appointments) {
            if (a != except && a.isBooked() && a.professional == hp && a.overlaps(from, to)) return true;
        }
        return false;
    }

    // Insert a confirmed appointment and save its allocated resources
    int addAppointment(Appointment a, Integer referralID) throws Exception {
        int id = Database.insert("INSERT INTO Appointment (status, startTime, endTime, serviceName, patientID, "
                + "professionalID, clinicID, scheduleID, referralID) VALUES ('CONFIRMED', ?, ?, ?, ?, ?, ?, ?, ?)",
                a.startTime, a.endTime, a.service.name, a.patient.patientID, a.professional.staffID,
                a.location.clinicID, a.schedule.scheduleID, referralID);
        saveResources(id, a.resources);
        return id;
    }

    // Save changes to an existing appointment (including cancellation or rescheduling)
    void updateAppointment(Appointment a) throws Exception {
        int changed = Database.run("UPDATE Appointment SET status = ?, startTime = ?, endTime = ?, arrivalTime = ?, additionalNotes = ?, "
                + "professionalID = ?, clinicID = ?, scheduleID = ? WHERE appointmentID = ?", a.status,
                a.startTime, a.endTime, a.arrivalTime, a.additionalNotes,
                a.professional.staffID, a.location.clinicID, a.schedule == null ? null : a.schedule.scheduleID,
                a.appointmentID);
        if (changed != 1) throw new SQLException("Appointment was not updated.");
    }

    // Replace the resource associations for the appointment
    void saveResources(int appointmentID, ArrayList<Resource> resources) throws Exception {
        Database.run("DELETE FROM AppointmentResource WHERE appointmentID = ?", appointmentID);
        for (Resource r : resources) {
            if (Database.run("INSERT INTO AppointmentResource VALUES (?, ?)", appointmentID, r.resourceID) != 1) {
                throw new SQLException("Resource allocation was not saved.");
            }
        }
    }

    // Associate a referral with an appointment that doesnt already have one
    void linkReferral(Appointment a, int referralID) throws Exception {
        if (Database.run("UPDATE Appointment SET referralID = ? WHERE appointmentID = ? AND referralID IS NULL",
                referralID, a.appointmentID) != 1) throw new SQLException("Referral was not linked to the appointment.");
    }
}
