import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

// Responsible for storing and retrieving availability slots
public class ScheduleDB {
    static final String CSV_HEADER = "First Name,Last Name,Title,Specialty,Date,Start,End";
    static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm:ss");
    ArrayList<Schedule> schedules = new ArrayList<>();

    // Load existing records from SQLite into the collection
    void load(HealthcareProfessionalDB professionalDB, ClinicalLocationDB clinicDB) throws Exception {
        ResultSet r = Database.query("SELECT * FROM Schedule ORDER BY availableFrom");
        while (r.next()) {
            schedules.add(new Schedule(r.getInt("scheduleID"), r.getString("availableFrom"), r.getString("availableTo"),
                    r.getInt("booked") == 1, professionalDB.find(r.getString("professionalID")), clinicDB.find(r.getInt("clinicID"))));
        }
    }

    // Search the collection based on the ID
    Schedule find(int id) {
        for (Schedule s : schedules) if (s.scheduleID == id) return s;
        return null;
    }

    // Check that the slot exists, is not booked and has not started
    boolean isAvailable(Schedule slot) {
        return slot != null && find(slot.scheduleID) == slot && !slot.booked
                && slot.availableFrom.compareTo(Database.now()) >= 0;
    }

    // Filter by professional, specialty, date or no filter
    ArrayList<Schedule> findAvailableSlots(int filter, String value, AppointmentDB appointments, Appointment except) {
        if (filter < 0 || filter > 3) throw new IllegalArgumentException("Select a filter from 0 to 3.");
        if (filter == 3) LocalDate.parse(value);
        ArrayList<Schedule> slots = new ArrayList<>();
        value = value.toLowerCase(Locale.ROOT);
        String now = Database.now();
        for (Schedule s : schedules) {
            if (s.booked || s.availableFrom.compareTo(now) < 0) continue;
            String name = (s.professional.firstName + " " + s.professional.lastName).toLowerCase(Locale.ROOT);
            boolean matches = filter == 0 || (filter == 1 && name.contains(value))
                    || (filter == 2 && (value.isEmpty() || s.professional.matchesSpecialty(value)))
                    || (filter == 3 && s.availableFrom.startsWith(value));
            // Also check the professional is not booked in another slot at this time
            if (matches && !appointments.professionalBusy(s.professional, s.availableFrom, s.availableTo, except)) slots.add(s);
        }
        return slots;
    }

    // Update the database only if the slot still has the expected booked value
    void setBooked(Schedule s, boolean booked) throws Exception {
        if (Database.run("UPDATE Schedule SET booked = ? WHERE scheduleID = ? AND booked = ?",
                booked ? 1 : 0, s.scheduleID, booked ? 0 : 1) != 1) throw new SQLException("The slot changed before it was saved.");
    }

    // Avoid importing or creating the exact same availability twice
    boolean addSchedule(Schedule s) throws Exception {
        for (Schedule existing : schedules) {
            if (existing.professional == s.professional && existing.location == s.location
                    && existing.availableFrom.equals(s.availableFrom) && existing.availableTo.equals(s.availableTo)) return false;
        }
        s.scheduleID = Database.insert("INSERT INTO Schedule (availableFrom, availableTo, booked, professionalID, clinicID) VALUES (?, ?, 0, ?, ?)",
                s.availableFrom, s.availableTo, s.professional.staffID, s.location.clinicID);
        schedules.add(s);
        return true;
    }

    // Creation of 30 minute slots based on a recurrence pattern
    int makeAvailability(HealthcareProfessional hp, ClinicalLocation clinic, String startDate, String endDate, int pattern, String weekdays,
                         int dayOfMonth, String dayStart, String dayEnd) throws Exception {
        if (!hp.clinics.contains(clinic)) throw new IllegalArgumentException("Choose a clinic assigned to the professional.");
        LocalDate start = LocalDate.parse(startDate);
        LocalDate end = LocalDate.parse(endDate);
        LocalTime from = LocalTime.parse(dayStart), to = LocalTime.parse(dayEnd);
        if (start.isAfter(end) || !from.isBefore(to) || from.getNano() != 0 || to.getNano() != 0) {
            // not good dates
            throw new IllegalArgumentException("Enter ordered dates and daily times up to whole seconds.");
        }
        if (pattern < 1 || pattern > 3 || (pattern == 3 && (dayOfMonth < 1 || dayOfMonth > 31))) {
            // not good reccurrence chosen
            throw new IllegalArgumentException("Select a valid recurrence and day of the month.");
        }
        List<String> days = Arrays.asList(weekdays.toUpperCase(Locale.ROOT).split("\\s*,\\s*", -1));
        if (pattern == 2 && !List.of("MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN").containsAll(days)) {
            // have to be good format for the weekday recurrence
            throw new IllegalArgumentException("Enter weekday abbreviations such as MON,WED.");
        }
        int initial = schedules.size();
        LocalDateTime now = LocalDateTime.parse(Database.now().replace(' ', 'T'));
        Connection transaction = Database.begin();
        boolean committed = false;
        try {
            // Loop through the requested date range and skip days outside the recurrence
            for (LocalDate d = start; !d.isAfter(end); d = d.plusDays(1)) {
                if (pattern == 2 && !days.contains(d.getDayOfWeek().name().substring(0, 3))) continue;
                if (pattern == 3 && d.getDayOfMonth() != dayOfMonth) continue;
                for (LocalDateTime t = d.atTime(from); !t.plusMinutes(30).isAfter(d.atTime(to)); t = t.plusMinutes(30)) {
                    if (!t.isBefore(now)) addSchedule(new Schedule(0, DATE_TIME.format(t), DATE_TIME.format(t.plusMinutes(30)), false, hp, clinic));
                }
                if (pattern == 1) break;
            }
            transaction.commit();
            committed = true;
            return schedules.size() - initial;
        } finally {
            // Remove new slots from memory if the transaction fails
            if (!committed) schedules.subList(initial, schedules.size()).clear();
            Database.finish(transaction, committed);
        }
    }

    // Import the seven column CSV containing professional availability
    int importCsv(String path, ClinicalLocation clinic, HealthcareProfessionalDB professionalDB,
                  MedicalSpecialtyDB specialtyDB, ClinicalLocationDB clinicDB) throws Exception {
        // Keep the original collection sizes to restore them in case of an import failure
        int initial = schedules.size(), staffCount = professionalDB.staff.size();
        int specialtyCount = specialtyDB.specialties.size(), clinicCount = clinicDB.clinics.size();
        int[] staffClinics = new int[staffCount], staffSpecialties = new int[staffCount];
        for (int i = 0; i < staffCount; i++) {
            Staff member = professionalDB.staff.get(i);
            staffClinics[i] = member.clinics.size();
            if (member instanceof HealthcareProfessional hp) staffSpecialties[i] = hp.specialties.size();
        }
        Connection transaction = Database.begin();
        boolean committed = false;
        try {
            try (BufferedReader file = Files.newBufferedReader(Path.of(path))) {
                // Check the CSV header before reading the rows
                String header = file.readLine();
                if (header == null || !csvFields(header.replace("\uFEFF", "")).equals(Arrays.asList(CSV_HEADER.split(",")))) {
                    throw new IllegalArgumentException("Use the seven-column professional availability CSV header.");
                }
                int row = 1;
                String line;
                while ((line = file.readLine()) != null) {
                    row++;
                    if (line.isBlank()) continue;
                    try {
                        ArrayList<String> c = csvFields(line);
                        if (c.size() != 7 || c.get(0).isEmpty() || c.get(1).isEmpty() || c.get(2).isEmpty()) {
                            // needs to have the seven fields correctly formatted
                            throw new IllegalArgumentException("Expected seven fields with a name and title.");
                        }
                        LocalDate d = LocalDate.parse(c.get(4));
                        LocalTime from = LocalTime.parse(c.get(5)), to = LocalTime.parse(c.get(6));
                        if (!from.isBefore(to) || from.getNano() != 0 || to.getNano() != 0) {
                            throw new IllegalArgumentException("Expected ordered times up to whole seconds.");
                        }
                        if (clinic == null) clinic = clinicDB.getDefault();
                        // Find or create the professional and its required associations
                        HealthcareProfessional hp = professionalDB.findOrCreate(c.get(0), c.get(1), c.get(2), c.get(3));
                        if (!c.get(3).isEmpty()) professionalDB.addSpecialty(hp, specialtyDB.findOrCreate(c.get(3)));
                        professionalDB.addClinic(hp, clinic);
                        addSchedule(new Schedule(0, DATE_TIME.format(d.atTime(from)), DATE_TIME.format(d.atTime(to)), false, hp, clinic));
                    } catch (DateTimeException | IllegalArgumentException e) {
                        throw new IllegalArgumentException("CSV row " + row + ": " + e.getMessage(), e);
                    }
                }
            }
            transaction.commit();
            committed = true;
            return schedules.size() - initial;
        } finally {
            // Rollback changes to the in memory collections as well as the database
            if (!committed) {
                schedules.subList(initial, schedules.size()).clear();
                for (int i = 0; i < staffCount; i++) {
                    Staff member = professionalDB.staff.get(i);
                    member.clinics.subList(staffClinics[i], member.clinics.size()).clear();
                    if (member instanceof HealthcareProfessional hp) hp.specialties.subList(staffSpecialties[i], hp.specialties.size()).clear();
                }
                professionalDB.staff.subList(staffCount, professionalDB.staff.size()).clear();
                specialtyDB.specialties.subList(specialtyCount, specialtyDB.specialties.size()).clear();
                clinicDB.clinics.subList(clinicCount, clinicDB.clinics.size()).clear();
            }
            Database.finish(transaction, committed);
        }
    }

    // Export all availability to CSV, including booked slots
    int exportCsv(String path) throws Exception {
        Path output = Path.of(path);
        if (Files.exists(output) && Files.isSameFile(output, Path.of("database/appointments.db"))) {
            throw new IllegalArgumentException("Choose a separate CSV file.");
        }
        try (BufferedWriter out = Files.newBufferedWriter(output)) {
            //// Write the availability of healthcare professionals into a CSV file
            out.write(CSV_HEADER + "\r\n");
             // Loop through all schedules (including booked ones)
            for (Schedule s : schedules) {
                HealthcareProfessional hp = s.professional;
                // Convert the start and end times into the format needed for CSV export
                String start = LocalDateTime.parse(s.availableFrom.replace(' ', 'T')).toLocalTime().toString();
                String end = LocalDateTime.parse(s.availableTo.replace(' ', 'T')).toLocalTime().toString();
                // Construct the professional information and availability interval
                String identity = csvField(hp.firstName) + "," + csvField(hp.lastName) + "," + csvField(hp.getTitle()) + ",";
                String interval = "," + s.availableFrom.substring(0, 10) + "," + start + "," + end + "\r\n";
                // If the professional has no specialty, leave the specialty field empty
                if (hp.specialties.isEmpty()) out.write(identity + interval);
                else for (MedicalSpecialty specialty : hp.specialties) out.write(identity + csvField(specialty.name) + interval);
            }
        }
        return schedules.size(); // number of schedules exported (not necessarily the number of CSV rows)
    }

    // Split the CSV fields while accounting for quoted values
    private ArrayList<String> csvFields(String line) {
        ArrayList<String> fields = new ArrayList<>();
        StringBuilder field = new StringBuilder();
        boolean quoted = false, closed = false;
        // Go through each character of the CSV line to separate the fields
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            // A comma separates two fields only if it is outside quotation marks
            if (c == ',' && !quoted) {
                fields.add(field.toString().strip());
                field.setLength(0);
                closed = false;
            } else if (c == '"') {
                // Two consecutive quotation marks inside a quoted field represent a single quote
                if (quoted && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    field.append('"');
                    i++; // skip the second quotation mark
                } else if (quoted) {
                    quoted = false;
                    closed = true;
                } else if (!closed && field.length() == 0) {
                    quoted = true;
                } else throw new IllegalArgumentException("Invalid CSV quotes.");
            } else if (!closed) field.append(c);
            else if (!Character.isWhitespace(c)) throw new IllegalArgumentException("Unexpected text after a quoted field.");
        }
        if (quoted) throw new IllegalArgumentException("Unclosed CSV quote.");
        fields.add(field.toString().strip());
        return fields;
    }

    // Quote fields containing special CSV characters
    private String csvField(String value) {
        return value.contains(",") || value.contains("\"") ? "\"" + value.replace("\"", "\"\"") + "\"" : value;
    }
}
