
package tn.isg.gestioncommerciale;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

import tn.isg.gestioncommerciale.dao.UtilisateurDAO;
import tn.isg.gestioncommerciale.model.Utilisateur;
import tn.isg.gestioncommerciale.model.Role;
import tn.isg.gestioncommerciale.util.DatabaseConnection;

public class UtilisateurDAOTest {

    public static void main(String[] args) {

        UtilisateurDAO dao = new UtilisateurDAO();

        try (Connection c =
                DatabaseConnection.getConnection()) {

            // Test 1: Retrieve all users
            List<Utilisateur> users = dao.findAll(c);

            check(users.size() == 4,
                    "Expected four users");

            for (Utilisateur user : users) {

                check(user.getPasswordHash() == null,
                        "Password hash must not be loaded");

                System.out.println(
                        user.getIdUtilisateur() + " | "
                        + user.getPrenom() + " | "
                        + user.getRole());
            }

            System.out.println("[PASS] findAll");

            // Test 2: Find an existing user by ID
            Utilisateur user = dao.findById(c, 2);

            check(user != null, "User not found");

            check(user.getRole() == Role.COMMERCIAL,
                    "Unexpected role");

            check(user.getPasswordHash() == null,
                    "Password hash must not be loaded");

            System.out.println("[PASS] findById");

            // Test 3: Find a missing user
            check(dao.findById(c, -1) == null,
                    "Unexpected user");

            System.out.println("[PASS] Missing ID");

            // Test 4: Find a user by email
            Utilisateur commercial = dao.findByEmail(
                    c, "commercial@example.invalid");

            check(commercial != null, "Email not found");

            check(commercial.getRole() == Role.COMMERCIAL,
                    "Unexpected role");

            check(commercial.isActif(),
                    "User must be active");

            check(commercial.getPasswordHash() != null
                    && !commercial.getPasswordHash().isBlank(),
                    "Missing password hash");

            System.out.println("[PASS] findByEmail");

            // Test 5: Find a missing email
            check(dao.findByEmail(
                    c, "unknown@example.invalid") == null,
                    "Unexpected email");

            System.out.println("[PASS] Missing email");

            System.out.println("------------------------");
            System.out.println("ALL 5 TESTS PASSED");

        } catch (SQLException e) {

            System.out.println("TEST FAILED");
            System.out.println("SQL state: " + e.getSQLState());
            System.out.println("Error code: " + e.getErrorCode());

            System.exit(1);

        } catch (AssertionError | RuntimeException e) {

            System.out.println("TEST FAILED: "
                    + e.getClass().getSimpleName());

            System.exit(1);
        }
    }

    private static void check(
            boolean condition, String message) {

        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
