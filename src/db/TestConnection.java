package db;

import java.sql.Connection;

public class TestConnection {
    public static void main(String[] args) {
        Connection c = new DbConnection().con();
        System.out.println(c != null ? "Connected!" : "Failed");
    }
}