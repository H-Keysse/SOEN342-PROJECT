import java.util.ArrayList;

// Predefined medical services and their referral/resource requirements (we did not want to have a DB for it, since hardcoding it into the code was much easier to do)
public class MedicalService {
    String name;
    boolean referralNeeded;
    final ArrayList<String> neededResources = new ArrayList<>();

    public MedicalService(String name, boolean referralNeeded, String... neededResources) {
        this.name = name;
        this.referralNeeded = referralNeeded;
        for (String type : neededResources) this.neededResources.add(type);
    }

    // List of the services available in our system
    public static ArrayList<MedicalService> list() {
        ArrayList<MedicalService> list = new ArrayList<>();
        list.add(new MedicalService("General Consultation", false, "Exam Room"));
        list.add(new MedicalService("Vaccination", false, "Nurse Assistant"));
        list.add(new MedicalService("Phone Follow-up", false));
        list.add(new MedicalService("Cardiology Consultation", true, "ECG Machine"));
        list.add(new MedicalService("Specialist Consultation", true, "Exam Room"));
        return list;
    }

    public static MedicalService find(String name) {
        for (MedicalService s : list()) {
            if (s.name.equals(name)) return s;
        }
        return null;
    }
}
