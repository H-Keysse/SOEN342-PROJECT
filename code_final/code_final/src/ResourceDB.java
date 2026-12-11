import java.sql.*;
import java.util.*;

// Responsible for storing and retrieving resources
public class ResourceDB {
    ArrayList<Resource> resources = new ArrayList<>();

    // Load existing records from SQLite into the collection
    void load() throws Exception {
        ResultSet r = Database.query("SELECT * FROM Resource");
        while (r.next()) resources.add(new Resource(r.getInt("resourceID"), r.getString("name"), r.getString("type")));
        // Initialize the predefined resources if none are stored yet
        if (resources.isEmpty()) {
            add("Exam Room A", "Exam Room");
            add("Exam Room B", "Exam Room");
            add("ECG Machine 1", "ECG Machine");
            add("Nurse Assistant 1", "Nurse Assistant");
        }
    }
    // Add a new resource to SQLite and retrieve its generated ID 
    void add(String name, String type) throws Exception {
        // Create the Resource instance and add it to the collection of resources
        resources.add(new Resource(Database.insert("INSERT INTO Resource (name, type) VALUES (?, ?)", name, type), name, type));
    }

    // Search the collection based on the ID
    Resource find(int id) {
        for (Resource r : resources) if (r.resourceID == id) return r;
        return null;
    }
}
