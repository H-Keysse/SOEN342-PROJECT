import java.util.ArrayList;

public class ExportController {
    private AppointmentDB appointmentDB;
    private ICalGateway gateway = new ICalGateway();

    public ExportController(AppointmentDB appointmentDB) {
        this.appointmentDB = appointmentDB;
    }

    public int exportAppointments(int by, String value, String startDate, String path) throws Exception {
        ArrayList<Appointment> matches = new ArrayList<>();
        for (Appointment a : appointmentDB.appointments) {
            if (a.status.equals("CANCELLED") || a.startTime.compareTo(startDate) < 0) continue;
            if ((by == 1 && a.professional.staffID.equals(value)) || (by == 2 && a.patient.patientID.equals(value))
                    || (by == 3 && a.referral != null && a.referral.type.equalsIgnoreCase(value))) matches.add(a);
        }
        gateway.export(matches, by != 1, path);
        return matches.size();
    }
}