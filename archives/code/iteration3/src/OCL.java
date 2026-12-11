//OCL rules:
// 1. An appointment starts before it ends.
// 2. A referral has a referring professional.
// 3. A referral names a requested professional, a specialty, or both.
// 4. A booked appointment lies within the professional's Schedule.
// 5. A professional is never double booked (overlapping appointments).
// 6. A resource  never double booked.

public class OCL {

    public static String checkAppointment(Appointment a, AppointmentDB appointmentDB) {
        if (a.startTime.compareTo(a.endTime) >= 0) return "OCL 1: the appointment must start before it ends.";
        Schedule s = a.schedule;
        if (s.professional != a.professional || a.startTime.compareTo(s.availableFrom) < 0 || a.endTime.compareTo(s.availableTo) > 0)
            return "the appointment is outside the professional's availability.";
        if (a.service.neededResource != null && a.resources.isEmpty())
            return "no " + a.service.neededResource + " is free at that time.";
        for (Appointment b : appointmentDB.appointments) {
            if (b == a || b.status.equals("CANCELLED") || !b.overlaps(a)) continue;
            if (b.professional == a.professional) return "OCL 5: " + a.professional.getName() + " is already booked at that time.";
            for (Resource r : a.resources) if (b.resources.contains(r)) return "OCL 6: " + r.name + " is already booked at that time.";
        }
        return null;
    }

    public static String checkReferral(Referral r) {
        if (r.referringProfessional == null) return "a referral needs a referring professional.";
        if (r.requestedProfessional == null && r.specialty == null) return "a referral needs a requested professional, a specialty or both.";
        return null;
    }

    public static void allocateResource(Appointment a, ResourceDB resourceDB, AppointmentDB appointmentDB) {
        a.resources.clear();
        for (Resource r : resourceDB.resources) {
            if (!r.type.equals(a.service.neededResource) || !a.resources.isEmpty()) continue;
            boolean free = true;
            for (Appointment b : appointmentDB.appointments) {
                if (b != a && !b.status.equals("CANCELLED") && b.overlaps(a) && b.resources.contains(r)) free = false;
            }
            if (free) a.resources.add(r);
        }
    }
}
