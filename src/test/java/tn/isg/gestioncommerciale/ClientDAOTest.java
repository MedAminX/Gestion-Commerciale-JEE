
package tn.isg.gestioncommerciale;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.UUID;

import tn.isg.gestioncommerciale.dao.ClientDAO;
import tn.isg.gestioncommerciale.model.Client;
import tn.isg.gestioncommerciale.util.DatabaseConnection;

public class ClientDAOTest {

    public static void main(String[] args) {

        ClientDAO dao = new ClientDAO();

        String token = UUID.randomUUID().toString();
        String testName = "DAO-" + token + " %_[~";
        String testEmail = token + "@example.invalid";
        String testFiscal = "FISC-" + token;

        try (Connection c =
                DatabaseConnection.getConnection()) {

            check("GestionCommerciale".equals(c.getCatalog()),
                    "Unexpected database");

            // T01: Retrieve all clients
            List<Client> clients = dao.findAll(c);
            int initialCount = clients.size();

            check(initialCount == 3,
                    "Expected three initial clients");

            System.out.println("Initial clients: " + initialCount);

            for (Client client : clients) {
                System.out.println(
                        client.getIdClient() + " | "
                        + client.getRaisonSociale());
            }

            System.out.println("[PASS] T01 - findAll");

            // T02: Find a client by ID
            Client existing = dao.findById(c, 1);

            check(existing != null, "Client not found");
            check(existing.getRaisonSociale().contains("Alpha"),
                    "Unexpected client");
            check(dao.findById(c, -1) == null,
                    "Unexpected ID");

            System.out.println("[PASS] T02 - findById");

            // T03: Search by keyword
            check(containsClient(dao.search(c, "Alpha"), 1),
                    "Search failed");

            System.out.println("[PASS] T03 - search");

            // T04: Empty and missing keywords
            check(dao.search(c, "").size() == initialCount,
                    "Empty search failed");

            check(dao.search(c, "   ").size() == initialCount,
                    "Blank search failed");

            check(dao.search(c, null).size() == initialCount,
                    "Null search failed");

            check(dao.search(c, token).isEmpty(),
                    "Unexpected search result");

            System.out.println("[PASS] T04 - Empty and missing search");

            // Start transaction
            c.setAutoCommit(false);

            int generatedId;

            try {

                // T05: Insert a temporary client
                Client client = new Client();

                client.setRaisonSociale(testName);
                client.setAdresse("Temporary address");
                client.setTelephone("00000099");
                client.setEmail(null);
                client.setIdentifiantFiscal(null);
                client.setActif(true);

                generatedId = dao.insert(c, client);

                check(generatedId > 0,
                        "Invalid generated ID");

                client.setIdClient(generatedId);

                Client inserted =
                        dao.findById(c, generatedId);

                check(inserted != null,
                        "Inserted client not found");

                check(testName.equals(
                        inserted.getRaisonSociale()),
                        "Incorrect client name");

                check(inserted.getEmail() == null,
                        "Email must be null");

                check(inserted.getIdentifiantFiscal() == null,
                        "Fiscal ID must be null");

                check(inserted.isActif(),
                        "Client must be active");

                check(dao.findAll(c).size() == initialCount + 1,
                        "Incorrect client count");

                System.out.println("[PASS] T05 - insert and null fields");
                System.out.println("Generated ID: " + generatedId);

                // T06: Update client information
                client.setRaisonSociale("Updated " + testName);
                client.setAdresse("Updated address");
                client.setTelephone("00000098");
                client.setEmail(testEmail);
                client.setIdentifiantFiscal(testFiscal);

                // This value must not be updated
                client.setActif(false);

                check(dao.update(c, client) == 1,
                        "Update failed");

                Client updated =
                        dao.findById(c, generatedId);

                check(updated != null,
                        "Updated client not found");

                check(("Updated " + testName).equals(
                        updated.getRaisonSociale()),
                        "Name was not updated");

                check("Updated address".equals(
                        updated.getAdresse()),
                        "Address was not updated");

                check("00000098".equals(updated.getTelephone()),
                        "Phone was not updated");

                check(testEmail.equals(updated.getEmail()),
                        "Email was not updated");

                check(testFiscal.equals(
                        updated.getIdentifiantFiscal()),
                        "Fiscal ID was not updated");

                System.out.println("[PASS] T06 - update");

                // T07: Search all supported fields
                check(containsClient(
                        dao.search(c, testName), generatedId),
                        "Name search failed");

                check(containsClient(
                        dao.search(c, "00000098"), generatedId),
                        "Phone search failed");

                check(containsClient(
                        dao.search(c, testEmail), generatedId),
                        "Email search failed");

                check(containsClient(
                        dao.search(c, testFiscal), generatedId),
                        "Fiscal ID search failed");

                // Check literal wildcard characters
                check(dao.search(c, token + "%").isEmpty(),
                        "Percent escaping failed");

                check(dao.search(c, token + "_").isEmpty(),
                        "Underscore escaping failed");

                System.out.println("[PASS] T07 - Search fields and escaping");

                // T08: Preserve active state
                check(updated.isActif(),
                        "Active state was modified by update");

                System.out.println("[PASS] T08 - Active state preserved");

                // T09: Deactivate client
                check(dao.setActive(c, generatedId, false) == 1,
                        "Deactivation failed");

                check(!dao.findById(c, generatedId).isActif(),
                        "Client is still active");

                check(containsClient(
                        dao.findAll(c), generatedId),
                        "Inactive client disappeared");

                System.out.println("[PASS] T09 - Deactivation");

                // T10: Reactivate client
                check(dao.setActive(c, generatedId, true) == 1,
                        "Reactivation failed");

                check(dao.findById(c, generatedId).isActif(),
                        "Client is still inactive");

                System.out.println("[PASS] T10 - Reactivation");

                // T11: Update a missing client
                client.setIdClient(-1);

                check(dao.update(c, client) == 0,
                        "Unexpected update");

                check(dao.setActive(c, -1, false) == 0,
                        "Unexpected deactivation");

                System.out.println("[PASS] T11 - Missing client");

            } finally {

                // Cancel all temporary modifications
                c.rollback();

                System.out.println("ROLLBACK EXECUTED");
            }

            c.setAutoCommit(true);

            // T12: Verify rollback
            check(dao.findById(c, generatedId) == null,
                    "Temporary client still exists");

            check(dao.search(c, token).isEmpty(),
                    "Temporary data still exists");

            int finalCount = dao.findAll(c).size();

            check(finalCount == initialCount,
                    "Client count was modified");

            System.out.println("[PASS] T12 - Rollback");

            System.out.println("--------------------------");
            System.out.println("Initial clients: " + initialCount);
            System.out.println("Final clients: " + finalCount);
            System.out.println("ALL 12 CLIENT DAO TESTS PASSED");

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

    // Check if a list contains a specific client
    private static boolean containsClient(
            List<Client> clients, int clientId) {

        for (Client client : clients) {
            if (client.getIdClient() == clientId) {
                return true;
            }
        }

        return false;
    }

    // Verify a test condition
    private static void check(
            boolean condition, String message) {

        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
