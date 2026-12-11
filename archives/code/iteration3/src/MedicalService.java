import java.util.ArrayList;

public class MedicalService {
    String name;
    boolean referralNeeded;
    String neededResource;

    public MedicalService(String name, boolean referralNeeded, String neededResource) {
        this.name = name;
        this.referralNeeded = referralNeeded;
        this.neededResource = neededResource;
    }

    public static ArrayList<MedicalService> list() {
        ArrayList<MedicalService> list = new ArrayList<>();
        list.add(new MedicalService("General Consultation", false, "Exam Room"));
        list.add(new MedicalService("Vaccination", false, "Nurse Assistant"));
        list.add(new MedicalService("Phone Follow-up", false, null));
        list.add(new MedicalService("Cardiology Consultation", true, "ECG Machine"));
        list.add(new MedicalService("Specialist Consultation", true, "Exam Room"));
        return list;
    }

    public static MedicalService find(String name) {
        for (MedicalService s : list()) {
            if (s.name.equals(name)) return s;
        }
        return new MedicalService(name, false, null);
    }
}
