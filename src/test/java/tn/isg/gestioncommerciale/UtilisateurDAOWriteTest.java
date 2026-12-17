
package tn.isg.gestioncommerciale;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.UUID;

import tn.isg.gestioncommerciale.dao.UtilisateurDAO;
import tn.isg.gestioncommerciale.model.Utilisateur;
import tn.isg.gestioncommerciale.model.Role;
import tn.isg.gestioncommerciale.util.DatabaseConnection;

public class UtilisateurDAOWriteTest {

    public static void main(String[] args) {

        UtilisateurDAO dao = new UtilisateurDAO();

        // Unique test data
        String suffix = UUID.randomUUID().toString();

        String originalEmail =
                "dao-test-" + suffix + "@example.invalid";

        String updatedEmail =
                "dao-updated-" + suffix + "@example.invalid";

        String testHash = "DAO_TEST_ONLY_NOT_A_REAL_HASH";

        try (Connection c =
                DatabaseConnection.getConnection()) {

            check("GestionCommerciale".equals(c.getCatalog()),
                    "Unexpected database");

            int initialCount = dao.findAll(c).size();

            System.out.println(
                    "Initial users: " + initialCount);

            // Start transaction
            c.setAutoCommit(false);

            int generatedId;

            try {

                // T06: Insert a test user
                Utilisateur user = new Utilisateur();

                user.setNom("DaoTest");
                user.setPrenom("Temporary");
                user.setEmail(originalEmail);
                user.setPasswordHash(testHash);
                user.setRole(Role.COMMERCIAL);
                user.setActif(false);

                generatedId = dao.insert(c, user);

                check(generatedId > 0,
                        "Invalid generated ID");

                user.setIdUtilisateur(generatedId);

                Utilisateur inserted =
                        dao.findById(c, generatedId);

                check(inserted != null,
                        "Inserted user not found");

                check(originalEmail.equals(
                        inserted.getEmail()),
                        "Incorrect inserted email");

                check(!inserted.isActif(),
                        "Test account must be inactive");

                check(dao.findAll(c).size()
                        == initialCount + 1,
                        "Incorrect user count");

                System.out.println("[PASS] T06 - insert");
                System.out.println(
                        "Generated ID: " + generatedId);


                // T07: Update user information
                user.setNom("UpdatedName");
                user.setPrenom("UpdatedFirstName");
                user.setEmail(updatedEmail);
                user.setRole(Role.COMPTABLE);

                // These values must not be updated
                user.setPasswordHash("MUST_NOT_REPLACE_HASH");
                user.setActif(true);

                int updatedRows = dao.update(c, user);

                check(updatedRows == 1,
                        "Update must affect one row");

                Utilisateur updated =
                        dao.findById(c, generatedId);

                check(updated != null,
                        "Updated user not found");

                check("UpdatedName".equals(updated.getNom()),
                        "Name was not updated");

                check("UpdatedFirstName".equals(
                        updated.getPrenom()),
                        "First name was not updated");

                check(updatedEmail.equals(updated.getEmail()),
                        "Email was not updated");

                check(updated.getRole() == Role.COMPTABLE,
                        "Role was not updated");

                check(dao.findByEmail(c, originalEmail) == null,
                        "Old email still exists");

                System.out.println("[PASS] T07 - update");


                // T08: Preserve hash and active state
                Utilisateur authUser =
                        dao.findByEmail(c, updatedEmail);

                check(authUser != null,
                        "Updated email not found");

                check(testHash.equals(authUser.getPasswordHash()),
                        "Password hash was modified");

                check(!authUser.isActif(),
                        "Active state was modified");

                System.out.println(
                        "[PASS] T08 - Sensitive data preserved");


                // T09: Activate the user
                int activatedRows =
                        dao.setActive(c, generatedId, true);

                check(activatedRows == 1,
                        "Activation must affect one row");

                check(dao.findById(c, generatedId).isActif(),
                        "User was not activated");

                System.out.println("[PASS] T09 - Activation");


                // T10: Deactivate the user
                int deactivatedRows =
                        dao.setActive(c, generatedId, false);

                check(deactivatedRows == 1,
                        "Deactivation must affect one row");

                check(!dao.findById(c, generatedId).isActif(),
                        "User was not deactivated");

                System.out.println("[PASS] T10 - Deactivation");


                // T11: Update a missing user
                user.setIdUtilisateur(-1);

                check(dao.update(c, user) == 0,
                        "Unexpected update");

                check(dao.setActive(c, -1, false) == 0,
                        "Unexpected deactivation");

                System.out.println("[PASS] T11 - Missing user");

            } finally {

                // Always cancel test modifications
                c.rollback();

                System.out.println("ROLLBACK EXECUTED");
            }

            // Restore automatic commit mode
            c.setAutoCommit(true);


            // T12: Verify rollback
            check(dao.findById(c, generatedId) == null,
                    "Test user still exists");

            check(dao.findByEmail(c, originalEmail) == null,
                    "Original test email still exists");

            check(dao.findByEmail(c, updatedEmail) == null,
                    "Updated test email still exists");

            int finalCount = dao.findAll(c).size();

            check(finalCount == initialCount,
                    "User count was modified");

            System.out.println("[PASS] T12 - Rollback");

            System.out.println("--------------------------");
            System.out.println("Initial users: " + initialCount);
            System.out.println("Final users: " + finalCount);
            System.out.println("ALL 7 WRITE TESTS PASSED");

        } catch (SQLException e) {

            System.out.println("TEST FAILED");
            System.out.println("SQL state: " + e.getSQLState());
            System.out.println("Error code: " + e.getErrorCode());

            System.exit(1);

        } catch (AssertionError e) {

            System.out.println("TEST FAILED: " + e.getMessage());

            System.exit(1);

        } catch (RuntimeException e) {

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
