import java.time.DateTimeException;
import java.time.LocalDateTime;
import java.util.ArrayList;

// Validation of the constraints from our OCL specifications and allocation of resources
public class OCL {

    // Return an error message if a booking constraint is violated (null if valid)
    static String checkAppointment(Appointment a, AppointmentDB appointmentDB) {
        // OCL 1 - appointment must have valid start and end times
        if (a.startTime == null || a.endTime == null) return "OCL 1: the appointment needs start and end times.";
        LocalDateTime start;
        LocalDateTime end;
        try {
            start = LocalDateTime.parse(a.startTime.replace(' ', 'T'));
            end = LocalDateTime.parse(a.endTime.replace(' ', 'T'));
        } catch (DateTimeException e) {
            return "OCL 1: the appointment needs valid start and end times.";
        }
        if (!start.isBefore(end)) return "OCL 1: the appointment must start before it ends.";
        // OCL 4 - appointment must fit the availability of the professional at the selected clinic
        Schedule s = a.schedule;
        if (s == null || a.professional == null || s.professional != a.professional || s.location != a.location
                || start.isBefore(LocalDateTime.parse(s.availableFrom.replace(' ', 'T')))
                || end.isAfter(LocalDateTime.parse(s.availableTo.replace(' ', 'T')))) {
            return "OCL 4: the appointment is outside the professional's availability at this clinic.";
        }
        if (a.service == null) return "Select a predefined medical service.";
        // OCL 5 - no overlapping appointments for the same professional
        if (appointmentDB.professionalBusy(a.professional, a.startTime, a.endTime, a)) {
            return "OCL 5: the professional is already booked at that time.";
        }
        // Check that the service has all its required resources without duplicates
        ArrayList<String> needed = new ArrayList<>(a.service.neededResources);
        ArrayList<Resource> used = new ArrayList<>();
        for (Resource resource : a.resources) {
            if (resource == null || used.contains(resource)) return "Select each resource only once.";
            used.add(resource);
            needed.remove(resource.type);
        }
        if (!needed.isEmpty()) return "Required resource unavailable or missing: " + needed.get(0) + ".";
        // OCL 6 - a resource cannot be used by two overlapping booked appointments
        for (Appointment b : appointmentDB.appointments) {
            if (b == a || !b.isBooked() || !b.overlaps(a)) continue;
            for (Resource r : a.resources) if (b.resources.contains(r)) return "OCL 6: " + r.name + " is already booked at that time.";
        }
        return null;
    }

    // Referral constraints - referring professional and at least one receiving target
    static String checkReferral(Referral r) {
        if (r.referringProfessional == null) return "a referral needs a referring professional.";
        if (r.requestedProfessional == null && r.specialty == null) return "a referral needs a requested professional, a specialty or both.";
        return null;
    }

    // Get the resources that are not used by another booked appointment during this time
    static ArrayList<Resource> availableResources(Appointment a, ResourceDB resourceDB, AppointmentDB appointmentDB) {
        ArrayList<Resource> available = new ArrayList<>();
        for (Resource r : resourceDB.resources) {
            boolean free = true;
            for (Appointment b : appointmentDB.appointments) {
                if (b != a && b.isBooked() && b.resources.contains(r) && b.overlaps(a)) {
                    free = false;
                    break;
                }
            }
            if (free) available.add(r);
        }
        return available;
    }

    // Automatic allocation of the resources required by the medical service
    static boolean allocateResource(Appointment a, ResourceDB resourceDB, AppointmentDB appointmentDB) {
        ArrayList<Resource> available = availableResources(a, resourceDB, appointmentDB);
        ArrayList<String> needed = new ArrayList<>(a.service.neededResources);
        ArrayList<String> required = new ArrayList<>(needed);
        ArrayList<Resource> selected = new ArrayList<>();
        // Try to keep previously selected resources if they are still available
        for (Resource previous : a.resources) {
            if (!required.remove(previous.type)) needed.add(previous.type);
            if (available.remove(previous)) selected.add(previous);
        }
        // Fill the remaining resource requirements using available resources
        for (Resource r : selected) needed.remove(r.type);
        for (Resource r : available) if (needed.remove(r.type)) selected.add(r);
        // Only replace the allocated resources if all requirements can be met
        if (!needed.isEmpty()) return false;
        a.resources.clear();
        a.resources.addAll(selected);
        return true;
    }
}
