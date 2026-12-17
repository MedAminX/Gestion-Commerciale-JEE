
package tn.isg.gestioncommerciale;

import java.sql.Connection;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import tn.isg.gestioncommerciale.model.Client;
import tn.isg.gestioncommerciale.service.ClientService;
import tn.isg.gestioncommerciale.service.BusinessException;
import tn.isg.gestioncommerciale.util.DatabaseConnection;

public class ClientServiceTest {

    private static final int ADMIN = 1;
    private static final int COMMERCIAL = 2;
    private static final int MAGASINIER = 3;
    private static final int COMPTABLE = 4;

    public static void main(String[] args) throws Exception {

        // Prevent execution on the main database
        try (Connection c = DatabaseConnection.getConnection()) {

            check("GestionCommercialeServicesTest"
                    .equals(c.getCatalog()),
                    "Wrong database. Test execution refused.");

            System.out.println("Database: " + c.getCatalog());
        }

        ClientService service = new ClientService();

        String token = UUID.randomUUID().toString();

        String name = "ServiceTest-" + token;

        String email = token + "@example.invalid";

        String fiscalId = "TEST-" + token;


        // T01: Retrieve clients
        List<Client> originalClients = service.findAll();

        int initialCount = originalClients.size();

        check(initialCount >= 3,
                "Missing initial clients");

        check(service.findById(1) != null,
                "Client not found");

        check(service.search("").size() == initialCount,
                "Empty search failed");

        System.out.println("Initial clients: " + initialCount);

        pass("T01 - Client retrieval");


        // Prepare a fictional client
        Client client = new Client();

        client.setRaisonSociale(name);
        client.setAdresse("Temporary address");
        client.setTelephone("00000099");
        client.setEmail("   ");
        client.setIdentifiantFiscal("");

        // The service must activate new clients
        client.setActif(false);


        // T02: Unauthorized operations
        expectBusiness(() ->
                service.createClient(client, ADMIN));

        expectBusiness(() ->
                service.createClient(client, MAGASINIER));

        expectBusiness(() ->
                service.createClient(client, COMPTABLE));

        expectBusiness(() ->
                service.createClient(client, -1));

        expectBusiness(() ->
                service.disableClient(1, ADMIN));

        expectBusiness(() ->
                service.updateClient(client, COMPTABLE));

        check(service.findAll().size() == initialCount,
                "Unauthorized client creation");

        pass("T02 - Unauthorized operations rejected");


        // T03: Create a client
        int clientId = service.createClient(
                client, COMMERCIAL);

        check(clientId > 0,
                "Invalid generated ID");

        client.setIdClient(clientId);

        Client created = service.findById(clientId);

        check(created != null,
                "Created client not found");

        check(name.equals(created.getRaisonSociale()),
                "Incorrect company name");

        check("Temporary address".equals(
                created.getAdresse()),
                "Incorrect address");

        check("00000099".equals(created.getTelephone()),
                "Incorrect phone number");

        check(created.isActif(),
                "New client must be active");

        pass("T03 - Client creation");

        System.out.println("Generated client ID: " + clientId);


        // T04: Verify optional fields
        check(created.getEmail() == null,
                "Empty email must become null");

        check(created.getIdentifiantFiscal() == null,
                "Empty fiscal ID must become null");

        pass("T04 - Optional fields");


        // T05: Search the new client
        check(containsClient(
                service.search(name), clientId),
                "Company name search failed");

        check(containsClient(
                service.search("00000099"), clientId),
                "Phone search failed");

        check(service.search(
                UUID.randomUUID().toString()).isEmpty(),
                "Unexpected search result");

        pass("T05 - Client search");


        // T06: Reject invalid information
        expectBusiness(() ->
                service.createClient(null, COMMERCIAL));

        client.setRaisonSociale("");

        expectBusiness(() ->
                service.createClient(client, COMMERCIAL));

        client.setRaisonSociale("A".repeat(151));

        expectBusiness(() ->
                service.createClient(client, COMMERCIAL));

        client.setRaisonSociale(name);
        client.setAdresse("");

        expectBusiness(() ->
                service.createClient(client, COMMERCIAL));

        client.setAdresse("Temporary address");
        client.setTelephone("");

        expectBusiness(() ->
                service.createClient(client, COMMERCIAL));

        client.setTelephone("1".repeat(26));

        expectBusiness(() ->
                service.createClient(client, COMMERCIAL));

        client.setTelephone("00000099");
        client.setEmail("invalid-email");

        expectBusiness(() ->
                service.createClient(client, COMMERCIAL));

        expectBusiness(() ->
                service.updateClient(client, COMMERCIAL));

        check(service.findById(clientId).getEmail() == null,
                "Invalid update modified the client");

        client.setEmail(null);

        pass("T06 - Invalid inputs rejected");


        // T07: Update client information
        client.setRaisonSociale("Updated-" + name);
        client.setAdresse("Updated address");
        client.setTelephone("00000098");
        client.setEmail(email);
        client.setIdentifiantFiscal(fiscalId);

        // The update must preserve the active state
        client.setActif(false);

        service.updateClient(client, COMMERCIAL);

        Client updated = service.findById(clientId);

        check(("Updated-" + name).equals(
                updated.getRaisonSociale()),
                "Company name was not updated");

        check("Updated address".equals(
                updated.getAdresse()),
                "Address was not updated");

        check("00000098".equals(
                updated.getTelephone()),
                "Phone was not updated");

        check(email.equals(updated.getEmail()),
                "Email was not updated");

        check(fiscalId.equals(
                updated.getIdentifiantFiscal()),
                "Fiscal ID was not updated");

        check(updated.isActif(),
                "Active state was modified");

        check(containsClient(
                service.search(email), clientId),
                "Email search failed");

        check(containsClient(
                service.search(fiscalId), clientId),
                "Fiscal ID search failed");

        expectBusiness(() ->
                service.updateClient(client, ADMIN));

        pass("T07 - Client update");


        // T08: Disable the client
        service.disableClient(clientId, COMMERCIAL);

        check(!service.findById(clientId).isActif(),
                "Client is still active");

        check(containsClient(
                service.findAll(), clientId),
                "Inactive client disappeared");

        // Repeated deactivation must remain harmless
        service.disableClient(clientId, COMMERCIAL);

        // Updating contact data must not reactivate the client
        client.setActif(true);

        service.updateClient(client, COMMERCIAL);

        check(!service.findById(clientId).isActif(),
                "Inactive client was reactivated");

        pass("T08 - Client deactivation");


        // T09: Invalid or missing client IDs
        expectBusiness(() ->
                service.findById(-1));

        expectBusiness(() ->
                service.disableClient(-1, COMMERCIAL));

        expectBusiness(() ->
                service.disableClient(
                        Integer.MAX_VALUE, COMMERCIAL));

        client.setIdClient(Integer.MAX_VALUE);

        expectBusiness(() ->
                service.updateClient(client, COMMERCIAL));

        check(service.findById(Integer.MAX_VALUE) == null,
                "Unexpected client found");

        client.setIdClient(clientId);

        pass("T09 - Invalid and missing clients");


        // T10: Verify final database state
        List<Client> finalClients = service.findAll();

        check(finalClients.size() == initialCount + 1,
                "Unexpected client count");

        // Verify that existing clients were not modified
        for (Client original : originalClients) {

            Client current = service.findById(
                    original.getIdClient());

            check(current != null,
                    "Original client missing");

            check(Objects.equals(
                    original.getRaisonSociale(),
                    current.getRaisonSociale()),
                    "Original company name modified");

            check(Objects.equals(
                    original.getAdresse(),
                    current.getAdresse()),
                    "Original address modified");

            check(Objects.equals(
                    original.getTelephone(),
                    current.getTelephone()),
                    "Original phone modified");

            check(Objects.equals(
                    original.getEmail(),
                    current.getEmail()),
                    "Original email modified");

            check(Objects.equals(
                    original.getIdentifiantFiscal(),
                    current.getIdentifiantFiscal()),
                    "Original fiscal ID modified");

            check(original.isActif() == current.isActif(),
                    "Original active state modified");
        }

        check(!service.findById(clientId).isActif(),
                "Test client must remain inactive");

        pass("T10 - Final state");

        System.out.println("--------------------------");
        System.out.println("Initial clients: " + initialCount);
        System.out.println("Final clients: " + finalClients.size());
        System.out.println("Test client: INACTIVE");

        System.out.println(
                "ALL 10 CLIENT SERVICE TESTS PASSED");
    }


    // Check if a list contains a client
    private static boolean containsClient(
            List<Client> clients, int clientId) {

        for (Client client : clients) {

            if (client.getIdClient() == clientId) {
                return true;
            }
        }

        return false;
    }


    // Verify that an operation is rejected
    private static void expectBusiness(Runnable action) {

        try {

            action.run();

        } catch (BusinessException e) {

            return;
        }

        throw new AssertionError(
                "Expected BusinessException");
    }


    // Verify a test condition
    private static void check(
            boolean condition, String message) {

        if (!condition) {
            throw new AssertionError(message);
        }
    }


    // Display a successful test
    private static void pass(String name) {

        System.out.println("[PASS] " + name);
    }
}
