import java.util.ArrayList;

public class BookingController {
    private PatientDB patientDB;
    private ScheduleDB scheduleDB;
    private AppointmentDB appointmentDB;
    private ResourceDB resourceDB;
    private Patient selectedPatient;
    private MedicalService selectedService;
    private Appointment current;

    public BookingController(PatientDB patientDB, ScheduleDB scheduleDB, AppointmentDB appointmentDB, ResourceDB resourceDB) {
        this.patientDB = patientDB;
        this.scheduleDB = scheduleDB;
        this.appointmentDB = appointmentDB;
        this.resourceDB = resourceDB;
    }

    public ArrayList<Patient> searchPatient(String text) {
        return patientDB.searchPatient(text);
    }

    public ArrayList<Schedule> selectPatientAndService(Patient p, MedicalService service, String specialty) {
        selectedPatient = p;
        selectedService = service;
        return scheduleDB.findAvailableSlots(2, specialty);
    }

    public String selectAppointment(Schedule s) {
        current = new Appointment(selectedPatient, selectedService, s);
        OCL.allocateResource(current, resourceDB, appointmentDB);
        return OCL.checkAppointment(current, appointmentDB);
    }

    public String verifyReferral(Referral r) {
        if (r == null || r.patient != current.patient) return "This service needs a referral for this patient.";
        current.referral = r;
        return null;
    }

    public Appointment confirmAppointment() throws Exception {
        current.status = "CONFIRMED";
        appointmentDB.addAppointment(current);
        scheduleDB.setBooked(current.schedule, true);
        return current;
    }
}