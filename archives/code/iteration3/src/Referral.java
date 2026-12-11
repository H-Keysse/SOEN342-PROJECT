public class Referral {
    int referralID, priority;
    String reason, type, status;
    Patient patient;
    HealthcareProfessional referringProfessional;
    HealthcareProfessional requestedProfessional;
    MedicalSpecialty specialty;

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
}
