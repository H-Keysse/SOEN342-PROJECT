public class RescheduleController {
    private ScheduleDB scheduleDB;
    private AppointmentDB appointmentDB;
    private ResourceDB resourceDB;
    private WaitlistDB waitlistDB;

    public RescheduleController(ScheduleDB scheduleDB, AppointmentDB appointmentDB, ResourceDB resourceDB, WaitlistDB waitlistDB) {
        this.scheduleDB = scheduleDB;
        this.appointmentDB = appointmentDB;
        this.resourceDB = resourceDB;
        this.waitlistDB = waitlistDB;
    }

    public void registerArrival(Appointment a) throws Exception {
        a.arrivalTime = Database.now().substring(11);
        a.status = "ARRIVED";
        appointmentDB.updateAppointment(a);
    }

    public Schedule cancelAppointment(Appointment a) throws Exception {
        Schedule freeSlot = a.schedule;
        a.status = "CANCELLED";
        a.schedule = null;
        a.resources.clear();
        appointmentDB.updateAppointment(a);
        scheduleDB.setBooked(freeSlot, false);
        return freeSlot;
    }

    public String rescheduleAppointment(Appointment a, Schedule newSlot) throws Exception {
        Schedule old = a.schedule;
        a.useSchedule(newSlot);
        OCL.allocateResource(a, resourceDB, appointmentDB);
        String err = OCL.checkAppointment(a, appointmentDB);
        if (err != null) {
            a.useSchedule(old);
            OCL.allocateResource(a, resourceDB, appointmentDB);
            return err;
        }
        scheduleDB.setBooked(old, false);
        scheduleDB.setBooked(newSlot, true);
        appointmentDB.updateAppointment(a);
        return null;
    }

    public String acceptOffer(WaitingListEntry e, Schedule slot, MedicalService service, Referral r) throws Exception {
        if (service.referralNeeded && (r == null || r.patient != e.patient)) return "This service needs a referral for this patient.";
        Appointment a = new Appointment(e.patient, service, slot);
        a.referral = r;
        OCL.allocateResource(a, resourceDB, appointmentDB);
        String err = OCL.checkAppointment(a, appointmentDB);
        if (err != null) return err;
        a.status = "CONFIRMED";
        appointmentDB.addAppointment(a);
        scheduleDB.setBooked(slot, true);
        e.status = "BOOKED";
        e.appointment = a;
        waitlistDB.updateEntry(e);
        return null;
    }

    public void removeFromWaitingList(WaitingListEntry e) throws Exception {
        e.status = "REMOVED";
        waitlistDB.updateEntry(e);
    }

    public void changePriority(WaitingListEntry e, int priority) throws Exception {
        e.priority = priority;
        waitlistDB.updateEntry(e);
    }
}