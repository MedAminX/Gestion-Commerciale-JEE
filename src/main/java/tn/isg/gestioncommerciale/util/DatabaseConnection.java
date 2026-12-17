
package tn.isg.gestioncommerciale.util;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DatabaseConnection {

    private DatabaseConnection() {
    }

    public static Connection getConnection()
            throws SQLException {

        // Read database configuration
        String url = System.getenv("DB_URL");
        String user = System.getenv("DB_USER");
        String password = System.getenv("DB_PASSWORD");

        // Validate configuration
        if (url == null || url.isBlank()
                || user == null || user.isBlank()
                || password == null || password.isBlank()) {

            throw new SQLException(
                "Database configuration is missing."
            );
        }

        // Load the Microsoft JDBC driver
        try {
            Class.forName(
                "com.microsoft.sqlserver.jdbc.SQLServerDriver"
            );
        } catch (ClassNotFoundException e) {
            throw new SQLException(
                "SQL Server JDBC driver not found.", e
            );
        }

        // Open and return the database connection
        return DriverManager.getConnection(
            url, user, password
        );
    }
}
