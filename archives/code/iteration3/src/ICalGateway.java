import java.io.FileWriter;
import java.util.ArrayList;

public class ICalGateway {

    private String ics(String time) {
        return time.replace("-", "").replace(":", "").replace(" ", "T");
    }

   public void export(ArrayList<Appointment> appointments, boolean showPatientNames, String path) throws Exception {
        FileWriter out = new FileWriter(path);
        out.write("BEGIN:VCALENDAR\r\nVERSION:2.0\r\nPRODID:-//SOEN342//Appointment Tracking System//EN\r\n");
        for (Appointment a : appointments) {
            out.write("BEGIN:VEVENT\r\n");
            out.write("UID:appointment-" + a.appointmentID + "@soen342\r\n");
            out.write("DTSTAMP:" + ics(Database.now()) + "\r\n");
            out.write("DTSTART:" + ics(a.startTime) + "\r\n");
            out.write("DTEND:" + ics(a.endTime) + "\r\n");
            out.write("SUMMARY:" + a.service.name + (showPatientNames ? " - " + a.patient.getName() : "") + "\r\n");
            out.write("LOCATION:" + a.location.clinicName + "\r\n");
            out.write("DESCRIPTION:With " + a.professional.getName() + "\r\n");
            out.write("END:VEVENT\r\n");
        }
        out.write("END:VCALENDAR\r\n");
        out.close();
    }
}
