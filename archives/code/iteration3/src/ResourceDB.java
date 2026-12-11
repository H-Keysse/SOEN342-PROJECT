import java.sql.*;
import java.util.*;

public class ResourceDB {
    ArrayList<Resource> resources = new ArrayList<>();

    public void load() throws Exception {
        ResultSet r = Database.query("SELECT * FROM Resource");
        while (r.next()) resources.add(new Resource(r.getInt("resourceID"), r.getString("name"), r.getString("type")));
        if (resources.isEmpty()) {
            add("Exam Room A", "Exam Room");
            add("Exam Room B", "Exam Room");
            add("ECG Machine 1", "ECG Machine");
            add("Nurse Assistant 1", "Nurse Assistant");
        }
    }

    private void add(String name, String type) throws Exception {
        resources.add(new Resource(Database.run("INSERT INTO Resource (name, type) VALUES (?, ?)", name, type), name, type));
    }

    public Resource find(int id) {
        for (Resource r : resources) if (r.resourceID == id) return r;
        return null;
    }
}