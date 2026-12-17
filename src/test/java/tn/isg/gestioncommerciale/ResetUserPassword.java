package tn.isg.gestioncommerciale;

import java.io.Console;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.Arrays;
import tn.isg.gestioncommerciale.util.DatabaseConnection;
import tn.isg.gestioncommerciale.util.PasswordUtils;

/** Local maintenance helper; never deploy as a servlet. */
public class ResetUserPassword {
    public static void main(String[] args) throws Exception {
        if (args.length != 2 || !("GestionCommerciale".equals(args[0])
                || "GestionCommercialeServicesTest".equals(args[0]))) {
            System.out.println("Usage: ResetUserPassword <database> <userId>");
            return;
        }
        int id = Integer.parseInt(args[1]);
        if (id <= 0) throw new IllegalArgumentException("Invalid user ID.");
        Console console = System.console();
        if (console == null) throw new IllegalStateException("Run in interactive CMD.");
        try (Connection connection = DatabaseConnection.getConnection()) {
            String database = connection.getCatalog();
            if (!args[0].equals(database)) {
                throw new IllegalStateException("Database mismatch. No changes made.");
            }
            System.out.println("Database: " + database);
            String email;
            try (PreparedStatement query = connection.prepareStatement(
                    "SELECT email, role, actif FROM dbo.UTILISATEUR WHERE id_utilisateur = ?")) {
                query.setInt(1, id);
                try (ResultSet rs = query.executeQuery()) {
                    if (!rs.next() || !rs.getBoolean("actif")) {
                        System.out.println("User not found or inactive. No changes made.");
                        return;
                    }
                    email = rs.getString("email");
                    System.out.println("User: " + email + " | Role: " + rs.getString("role"));
                }
            }
            if (!"YES".equals(console.readLine("Confirm password reset for this account (YES): "))) return;
            char[] first = console.readPassword("New password (12-128 characters): ");
            char[] second = null;
            try {
                if (first == null) return;
                second = console.readPassword("Confirm new password: ");
                if (first.length < 12 || first.length > 128 || !Arrays.equals(first, second)) {
                    System.out.println("Invalid length or passwords do not match. No changes made.");
                    return;
                }
                String hash = PasswordUtils.hashPassword(new String(first));
                connection.setAutoCommit(false);
                try (PreparedStatement update = connection.prepareStatement(
                        "UPDATE dbo.UTILISATEUR SET password_hash = ? WHERE id_utilisateur = ? AND email = ? AND actif = 1")) {
                    update.setString(1, hash);
                    update.setInt(2, id);
                    update.setString(3, email);
                    if (update.executeUpdate() != 1) {
                        connection.rollback();
                        System.out.println("Account changed or not found. No changes made.");
                        return;
                    }
                    connection.commit();
                    System.out.println("Password updated successfully.");
                } catch (Exception ex) {
                    connection.rollback();
                    throw ex;
                }
            } finally {
                if (first != null) Arrays.fill(first, '\0');
                if (second != null) Arrays.fill(second, '\0');
            }
        }
    }
}
