import java.time.LocalDate;
import java.util.ArrayList;

// Controller responsible for filtering appointments before exporting them to a calendar
public class ExportController {
    AppointmentDB appointmentDB;
    ICalGateway gateway = new ICalGateway();

    public ExportController(AppointmentDB appointmentDB) {
        this.appointmentDB = appointmentDB;
    }

    // Export by professional (1), patient (2) or referral type (3)
    int exportAppointments(int by, String value, String startDate, String path) throws Exception {
        if (by < 1 || by > 3 || value.isBlank()) throw new IllegalArgumentException("Select a calendar filter and value.");
        // Use todays date if the user leaves the start date blank
        LocalDate from = LocalDate.parse(startDate.isBlank() ? Database.now().substring(0, 10) : startDate);
        ArrayList<Appointment> matches = new ArrayList<>();
        for (Appointment a : appointmentDB.appointments) {
            // Skip cancelled or unbooked appointments and appointments before the chosen date
            if (!a.isBooked() || !a.schedule.booked || LocalDate.parse(a.startTime.substring(0, 10)).isBefore(from)) continue;
            if ((by == 1 && a.professional.staffID.equals(value)) || (by == 2 && a.patient.patientID.equals(value))
                    || (by == 3 && a.referral != null && a.referral.type.equalsIgnoreCase(value))) matches.add(a);
        }
        // Only include patient names when exporting by patient
        gateway.export(matches, by == 2, path);
        return matches.size();
    }
}
