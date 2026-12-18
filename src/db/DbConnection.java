package db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DbConnection {
    public Connection con() {
        Connection connection = null;
        //String url = "jdbc:postgresql://localhost:5432/student_db";
        String url = "jdbc:postgresql://localhost:54103/postgres";
        try {
            Class.forName("org.postgresql.Driver");
            String username = "postgres";
            String password = "1234";
            connection = DriverManager.getConnection(url, username, password);
        } catch (SQLException | ClassNotFoundException e) {
            System.out.println("Database error connection : " + e);
        }
        return connection;
    }
}