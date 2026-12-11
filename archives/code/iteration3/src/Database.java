import java.sql.*;

public class Database {
    private static Connection c;

    private static Connection get() throws Exception {
        if (c == null) {
            c = DriverManager.getConnection("jdbc:sqlite:database/appointments.db");
            c.createStatement().execute("PRAGMA foreign_keys = ON");
        }
        return c;
    }

    public static ResultSet query(String sql) throws Exception {
        return get().createStatement().executeQuery(sql);
    }

    public static int run(String sql, Object... values) throws Exception {
        PreparedStatement ps = get().prepareStatement(sql);
        for (int i = 0; i < values.length; i++) ps.setObject(i + 1, values[i]);
        ps.executeUpdate();
        return query("SELECT last_insert_rowid()").getInt(1);
    }

    public static String now() {
        return new Timestamp(System.currentTimeMillis()).toString().substring(0, 19);
    }
}