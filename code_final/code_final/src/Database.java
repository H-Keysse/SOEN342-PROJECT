import java.sql.*;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter; // all the libraries needed for the persistence layer

// Connection to SQLite and common functions used by the DB classes
public class Database {
    static Connection conn;

    // Reuse the connection and make sure SQLite checks foreign keys
    static Connection get() throws Exception {
        if (conn == null || conn.isClosed()) {
            conn = DriverManager.getConnection("jdbc:sqlite:database/appointments.db");
            try (Statement statement = conn.createStatement()) {
                statement.execute("PRAGMA foreign_keys = ON");
            }
        }
        return conn;
    }

    // Used for retrieving records from the database
    static ResultSet query(String sql) throws Exception {
        return get().createStatement().executeQuery(sql);
    }

    // Prepared statement with parameters instead of building SQL with user input
    static int run(String sql, Object... values) throws Exception {
        try (PreparedStatement ps = get().prepareStatement(sql)) {
            for (int i = 0; i < values.length; i++) ps.setObject(i + 1, values[i]);
            return ps.executeUpdate();
        }
    }

    // Insert a record and return the generated ID
    static int insert(String sql, Object... values) throws Exception {
        if (run(sql, values) != 1) throw new SQLException("The record was not inserted.");
        try (Statement statement = get().createStatement();
             ResultSet row = statement.executeQuery("SELECT last_insert_rowid()")) {
            return row.getInt(1);
        }
    }

    // Disable auto commit so related updates can be saved together
    static Connection begin() throws Exception {
        Connection transaction = get();
        transaction.setAutoCommit(false);
        return transaction;
    }

    // Rollback if needed and restore auto commit for the next operation
    static void finish(Connection transaction, boolean committed) throws SQLException {
        try {
            if (!committed) transaction.rollback();
            transaction.setAutoCommit(true);
        } catch (SQLException failure) {
            try {
                transaction.close();
            } catch (SQLException closeFailure) {
                failure.addSuppressed(closeFailure);
            } finally {
                // Force a new connection next time if cleanup fails
                conn = null;
            }
            throw failure;
        }
    }

    // Use our current local time for all appointment date and time comparisons
    static String now() {
        return LocalDateTime.now(ZoneId.of("America/Toronto"))
                .format(DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm:ss"));
    }
}
