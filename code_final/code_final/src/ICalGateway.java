import java.io.BufferedWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Locale; // Java development kit libraries used for the iCal export (called it gateway from the Pattern)

// Gateway pattern used to convert appointments into the external iCalendar format
public class ICalGateway {
    static final DateTimeFormatter ICAL_TIME = DateTimeFormatter.ofPattern("uuuuMMdd'T'HHmmss");

    // Convert the date/time into the format required by iCalendar
    String ics(String time) {
        return ICAL_TIME.format(LocalDateTime.parse(time.replace(' ', 'T')));
    }

    // Writing the calendar file, one event per matching appointment
    void export(ArrayList<Appointment> appointments, boolean showPatientNames, String path) throws Exception {
        if (!path.toLowerCase(Locale.ROOT).endsWith(".ics")) throw new IllegalArgumentException("Choose an .ics file path.");
        // Timestamp of the export in UTC
        String stamp = ICAL_TIME.withZone(ZoneOffset.UTC).format(Instant.now()) + "Z";
        try (BufferedWriter out = Files.newBufferedWriter(Path.of(path))) {
            out.write("BEGIN:VCALENDAR\r\nVERSION:2.0\r\nPRODID:-//SOEN342//Appointment Tracking System//EN\r\n");
            for (Appointment a : appointments) {
                out.write("BEGIN:VEVENT\r\n");
                out.write("UID:appointment-" + a.appointmentID + "@soen342\r\n");
                out.write("DTSTAMP:" + stamp + "\r\n");
                out.write("DTSTART:" + ics(a.startTime) + "\r\n");
                out.write("DTEND:" + ics(a.endTime) + "\r\n");
                // No diagnosis, treatment or other clinical information is written to the file
                out.write("SUMMARY:Clinic appointment" + (showPatientNames ? " - " + escape(a.patient.getName()) : "") + "\r\n");
                out.write("LOCATION:" + escape(a.location.clinicName) + "\r\n");
                out.write("END:VEVENT\r\n");
            }
            out.write("END:VCALENDAR\r\n");
        }
    }

    // Escape special characters so they are read as text in the calendar file
    private String escape(String text) {
        return text.replace("\\", "\\\\").replace("\r\n", "\n").replace("\r", "\n").replace("\n", "\\n")
                .replace(",", "\\,").replace(";", "\\;");
    }
}
