import java.sql.Connection;
import java.util.ArrayList;

// Controller responsible for modifying appointments, arrival and waiting list offers (GRASP Controller)
public class RescheduleController {
    ScheduleDB scheduleDB;
    AppointmentDB appointmentDB;
    ResourceDB resourceDB;
    WaitlistDB waitlistDB;
    BookingController booking;

    public RescheduleController(ScheduleDB scheduleDB, AppointmentDB appointmentDB, ResourceDB resourceDB,
                                WaitlistDB waitlistDB, BookingController booking) {
        this.scheduleDB = scheduleDB;
        this.appointmentDB = appointmentDB;
        this.resourceDB = resourceDB;
        this.waitlistDB = waitlistDB;
        this.booking = booking;
    }

    // Arrival can only be registered for a confirmed appointment scheduled for today
    void registerArrival(Appointment a) throws Exception {
        String now = Database.now();
        if (!a.arrivalDueToday(now)) {
            throw new IllegalArgumentException("Arrival requires a confirmed appointment scheduled for today.");
        }
        // Keep the original arrival time in case the database update fails
        String previousArrival = a.arrivalTime;
        a.arrivalTime = now.substring(11);
        a.status = "ARRIVED";
        try {
            appointmentDB.updateAppointment(a);
        } catch (Exception failure) {
            a.arrivalTime = previousArrival;
            a.status = "CONFIRMED";
            throw failure;
        }
    }

    // Cancellation of an existing appointment without deleting its history
    Schedule cancelAppointment(Appointment a) throws Exception {
        if (!a.isChangeable()) throw new IllegalArgumentException("Select an upcoming confirmed appointment.");
        // Keep the schedule so it can be made available again
        Schedule freeSlot = a.schedule;
        Connection transaction = Database.begin();
        boolean committed = false;
        try {
            a.status = "CANCELLED";
            a.schedule = null;
            appointmentDB.updateAppointment(a);
            // Remove the resource associations for the cancelled appointment
            appointmentDB.saveResources(a.appointmentID, new ArrayList<>());
            scheduleDB.setBooked(freeSlot, false);
            transaction.commit();
            committed = true;
            a.resources.clear();
            // Slot is available again after the transaction succeeds
            freeSlot.booked = false;
            return freeSlot;
        } finally {
            if (!committed) {
                a.status = "CONFIRMED";
                a.schedule = freeSlot;
            }
            Database.finish(transaction, committed);
        }
    }

    // Rescheduling an appointment using a different available slot
    String rescheduleAppointment(Appointment a, Schedule newSlot) throws Exception {
        if (!a.isChangeable() || !scheduleDB.isAvailable(newSlot)) return "Select a confirmed appointment and an available replacement slot.";
        // Keep the old schedule and associated information in case the new booking fails
        Schedule old = a.schedule;
        String oldStart = a.startTime, oldEnd = a.endTime;
        HealthcareProfessional oldProfessional = a.professional;
        ClinicalLocation oldLocation = a.location;
        ArrayList<Resource> oldResources = a.resources;
        Connection transaction = null;
        boolean committed = false;
        try {
            // Updates the professional, clinic and start/end times
            a.useSchedule(newSlot);
            a.resources = new ArrayList<>(oldResources);
            // Try to keep the allocated resources or find replacements for the new time
            if (!OCL.allocateResource(a, resourceDB, appointmentDB)) return "An allocated resource is unavailable in the new slot.";
            // Verify the booking constraints again (including referral requirements)
            String err = booking.checkBooking(a);
            if (err != null) return err;
            // Reserve the new slot and release the old one in the same transaction
            transaction = Database.begin();
            scheduleDB.setBooked(newSlot, true);
            appointmentDB.updateAppointment(a);
            appointmentDB.saveResources(a.appointmentID, a.resources);
            scheduleDB.setBooked(old, false);
            transaction.commit();
            committed = true;
            old.booked = false;
            newSlot.booked = true;
            return null;
        } finally {
            // Restore the original appointment if rescheduling was unsuccessful
            if (!committed) {
                a.schedule = old;
                a.professional = oldProfessional;
                a.location = oldLocation;
                a.startTime = oldStart;
                a.endTime = oldEnd;
                a.resources = oldResources;
            }
            if (transaction != null) Database.finish(transaction, committed);
        }
    }

    // Booking an appointment for a patient who accepted a waiting list offer
    String acceptOffer(WaitingListEntry e, Schedule slot, MedicalService service, Referral r) throws Exception {
        if (e == null || !scheduleDB.isAvailable(slot)) return "The slot or waiting-list entry is no longer eligible.";
        MedicalService selected = service == null ? null : MedicalService.find(service.name);
        if (selected == null) return "Select a predefined service.";
        Appointment a = new Appointment(e.patient, selected, slot);
        a.referral = r;
        OCL.allocateResource(a, resourceDB, appointmentDB);
        try {
            // Reuse the booking controller instead of repeating the confirmation logic
            booking.confirmAppointment(a, e);
            return null;
        } catch (IllegalArgumentException error) {
            return error.getMessage();
        }
    }

    // Change the status rather than delete the entry
    void removeFromWaitingList(WaitingListEntry e) throws Exception {
        waitlistDB.updateEntry(e, e.priority, "REMOVED", null);
        e.status = "REMOVED";
    }

    // Update the priority of an active waiting list entry
    void changePriority(WaitingListEntry e, int priority) throws Exception {
        waitlistDB.updateEntry(e, priority, "WAITING", null);
        e.priority = priority;
    }
}
