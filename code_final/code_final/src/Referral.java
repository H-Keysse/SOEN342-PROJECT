// Referral associated with a patient and a referring professional, with at least one receiving target
public class Referral {
    int referralID, priority;
    String reason, type, status;
    Patient patient;
    HealthcareProfessional referringProfessional;
    HealthcareProfessional requestedProfessional;
    MedicalSpecialty specialty;
    // Constructor that intializing every single attribute 
    public Referral(int referralID, String reason, int priority, String type, String status, Patient patient,
                    HealthcareProfessional referring, HealthcareProfessional requested, MedicalSpecialty specialty) {
        this.referralID = referralID;
        this.reason = reason;
        this.priority = priority;
        this.type = type;
        this.status = status;
        this.patient = patient;
        this.referringProfessional = referring;
        this.requestedProfessional = requested;
        this.specialty = specialty;
    }

    // Check if the patient and professional match the referral requirements
    boolean appliesTo(Patient selectedPatient, HealthcareProfessional professional) {
        return patient != null && patient == selectedPatient && professional != null
                && (requestedProfessional != null || specialty != null)
                && (requestedProfessional == null || requestedProfessional == professional)
                && (specialty == null || professional.specialties.contains(specialty));
    }
}
