import java.io.*;
import java.sql.*;
import java.time.*;
import java.util.*;

public class ScheduleDB {
    private ArrayList<Schedule> schedules = new ArrayList<>();

    public void load(HealthcareProfessionalDB professionalDB, ClinicalLocationDB clinicDB) throws Exception {
        ResultSet r = Database.query("SELECT * FROM Schedule ORDER BY availableFrom");
        while (r.next()) {
            schedules.add(new Schedule(r.getInt("scheduleID"), r.getString("availableFrom"), r.getString("availableTo"),
                    r.getInt("booked") == 1, professionalDB.find(r.getString("professionalID")), clinicDB.find(r.getInt("clinicID"))));
        }
    }

    public Schedule find(int id) {
        for (Schedule s : schedules) if (s.scheduleID == id) return s;
        return null;
    }

    public ArrayList<Schedule> findAvailableSlots(int filter, String value) {
        ArrayList<Schedule> slots = new ArrayList<>();
        value = value.toLowerCase();
        for (Schedule s : schedules) {
            String name = (s.professional.firstName + " " + s.professional.lastName).toLowerCase();
            if (!s.booked && (filter == 0 || (filter == 1 && name.contains(value))
                    || (filter == 2 && s.professional.getSpecialty().toLowerCase().contains(value))
                    || (filter == 3 && s.availableFrom.startsWith(value)))) slots.add(s);
        }
        return slots;
    }

    public void setBooked(Schedule s, boolean booked) throws Exception {
        s.booked = booked;
        Database.run("UPDATE Schedule SET booked = ? WHERE scheduleID = ?", booked ? 1 : 0, s.scheduleID);
    }

    private void addSchedule(Schedule s) throws Exception {
        s.scheduleID = Database.run("INSERT INTO Schedule (availableFrom, availableTo, booked, professionalID, clinicID) VALUES (?, ?, 0, ?, ?)",
                s.availableFrom, s.availableTo, s.professional.staffID, s.location.clinicID);
        schedules.add(s);
    }

    public int makeAvailability(HealthcareProfessional hp, String startDate, String endDate, int pattern, String weekdays,
                         int dayOfMonth, String dayStart, String dayEnd) throws Exception {
        int count = 0;
        LocalDate start = LocalDate.parse(startDate);
        for (LocalDate d = start; !d.isAfter(LocalDate.parse(endDate)); d = d.plusDays(1)) {
            boolean ok = (pattern == 1 && d.equals(start))
                    || (pattern == 2 && weekdays.toUpperCase().contains(d.getDayOfWeek().toString().substring(0, 3)))
                    || (pattern == 3 && d.getDayOfMonth() == dayOfMonth);
            if (!ok) continue;
            for (LocalTime t = LocalTime.parse(dayStart); !t.plusMinutes(30).isAfter(LocalTime.parse(dayEnd)); t = t.plusMinutes(30)) {
                addSchedule(new Schedule(0, d + " " + t + ":00", d + " " + t.plusMinutes(30) + ":00", false, hp, hp.clinics.get(0)));
                count++;
            }
        }
        return count;
    }

    public int importCsv(String path, HealthcareProfessionalDB professionalDB, MedicalSpecialtyDB specialtyDB, ClinicalLocationDB clinicDB) throws Exception {
        Scanner file = new Scanner(new File(path));
        file.nextLine();
        int count = 0;
        while (file.hasNextLine()) {
            String[] c = file.nextLine().split(",");
            HealthcareProfessional hp = professionalDB.findOrCreate(c[0], c[1], c[2], c[3]);
            professionalDB.addSpecialty(hp, specialtyDB.findOrCreate(c[3]));
            professionalDB.addClinic(hp, clinicDB.getDefault());
            addSchedule(new Schedule(0, c[4] + " " + c[5] + ":00", c[4] + " " + c[6] + ":00", false, hp, clinicDB.getDefault()));
            count++;
        }
        file.close();
        return count;
    }

    public int exportCsv(String path) throws Exception {
        FileWriter out = new FileWriter(path);
        out.write("First Name,Last Name,Title,Specialty,Date,Start,End\n");
        for (Schedule s : schedules) {
            HealthcareProfessional hp = s.professional;
            out.write(hp.firstName + "," + hp.lastName + "," + hp.getTitle() + "," + hp.getSpecialty() + "," + s.availableFrom.substring(0, 10)
                    + "," + s.availableFrom.substring(11, 16) + "," + s.availableTo.substring(11, 16) + "\n");
        }
        out.close();
        return schedules.size();
    }
}