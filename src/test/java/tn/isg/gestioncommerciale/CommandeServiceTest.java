
package tn.isg.gestioncommerciale;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import tn.isg.gestioncommerciale.dao.*;
import tn.isg.gestioncommerciale.model.*;
import tn.isg.gestioncommerciale.service.*;
import tn.isg.gestioncommerciale.util.DatabaseConnection;

public class CommandeServiceTest {

    private static final int ADMIN = 1;
    private static final int COMMERCIAL = 2;
    private static final int MAGASINIER = 3;
    private static final int COMPTABLE = 4;

    private static final LocalDate DATE =
            LocalDate.of(2026, 12, 5);

    public static void main(String[] args) throws Exception {

        // Prevent execution on the main database
        try (Connection c =
                DatabaseConnection.getConnection()) {

            check("GestionCommercialeServicesTest"
                    .equals(c.getCatalog()),
                    "Wrong database. Test execution refused.");

            System.out.println("Database: " + c.getCatalog());
        }

        CommandeService service = new CommandeService();
        ClientService clientService = new ClientService();
        ProduitService productService = new ProduitService();

        String token = UUID.randomUUID().toString()
                .substring(0, 12);


        // T01: Retrieve orders
        int initialCount = service.findAll().size();

        List<Produit> originalProducts =
                productService.findAll();

        check(service.findById(Integer.MAX_VALUE) == null,
                "Unexpected order found");

        check(service.search(null, null, null, null).size()
                == initialCount,
                "Search without filters failed");

        expectBusiness(() -> service.findById(-1));

        System.out.println("Initial orders: " + initialCount);

        pass("T01 - Order retrieval");


        // T02: Unauthorized operations and invalid inputs
        Commande order = createOrder(
                1, createLine(1, 10), createLine(2, 5));

        expectBusiness(() ->
                service.createOrder(order, ADMIN));

        expectBusiness(() ->
                service.createOrder(order, MAGASINIER));

        expectBusiness(() ->
                service.createOrder(order, COMPTABLE));

        expectBusiness(() ->
                service.createOrder(order, -1));

        expectBusiness(() ->
                service.createOrder(null, COMMERCIAL));

        expectBusiness(() ->
                service.createOrder(
                        createOrder(1, createLine(1, 0)),
                        COMMERCIAL));

        expectBusiness(() ->
                service.createOrder(
                        createOrder(1, createLine(1, -5)),
                        COMMERCIAL));

        expectBusiness(() ->
                service.createOrder(
                        createOrder(-1, createLine(1, 1)),
                        COMMERCIAL));

        expectBusiness(() ->
                service.createOrder(
                        createOrder(1,
                            createLine(Integer.MAX_VALUE, 1)),
                        COMMERCIAL));

        expectBusiness(() ->
                service.search(
                        null, DATE, DATE.minusDays(1), null));

        check(service.findAll().size() == initialCount,
                "Invalid orders were inserted");

        pass("T02 - Unauthorized and invalid inputs rejected");


        // T03: Create an order
        // These supplied values must be ignored
        order.setNumero("FAKE-NUMBER");
        order.setStatut(StatutCommande.VALIDEE);

        Utilisateur fakeUser = new Utilisateur();
        fakeUser.setIdUtilisateur(ADMIN);

        order.setUtilisateur(fakeUser);

        int orderId = service.createOrder(
                order, COMMERCIAL);

        Commande created = service.findById(orderId);

        check(created != null,
                "Created order not found");

        check(created.getNumero().matches("CMD[0-9]{10}"),
                "Invalid commercial number");

        check(created.getStatut()
                == StatutCommande.BROUILLON,
                "Incorrect initial status");

        check(created.getUtilisateur()
                .getIdUtilisateur() == COMMERCIAL,
                "Incorrect creator");

        check(created.getClient().getIdClient() == 1,
                "Incorrect client");

        check(created.getLignes().size() == 2,
                "Expected two lines");

        checkTotals(created,
                "650.000", "123.500", "773.500");

        String orderNumber = created.getNumero();

        pass("T03 - Order creation and totals");

        System.out.println("Order number: " + orderNumber);
        System.out.println("HT: " + created.calculateTotalHt());
        System.out.println("TVA: " + created.calculateTotalTva());
        System.out.println("TTC: " + created.calculateTotalTtc());


        // T04: Search and filters
        check(containsOrder(
                service.findAll(), orderId),
                "Order missing from findAll");

        check(containsOrder(
                service.findByClientId(1), orderId),
                "Client history failed");

        check(containsOrder(
                service.search(1, DATE, DATE,
                        StatutCommande.BROUILLON),
                orderId),
                "Combined search failed");

        check(!containsOrder(
                service.search(null, DATE.plusDays(1),
                        null, null),
                orderId),
                "Start date filter failed");

        check(!containsOrder(
                service.search(null, null,
                        DATE.minusDays(1), null),
                orderId),
                "End date filter failed");

        check(!containsOrder(
                service.findDeliverableOrders(), orderId),
                "Draft order is deliverable");

        pass("T04 - Search and filters");


        // T05: Update the draft
        Commande edit = service.findById(orderId);

        expectBusiness(() ->
                service.updateDraftOrder(edit, ADMIN));

        expectBusiness(() ->
                service.validateOrder(orderId, MAGASINIER));

        expectBusiness(() ->
                service.cancelOrder(orderId, COMPTABLE));

        edit.setClient(clientService.findById(2));
        edit.setDateCommande(DATE.minusDays(1));

        edit.setNumero("MUST-NOT-CHANGE");
        edit.setUtilisateur(fakeUser);

        service.updateDraftOrder(edit, COMMERCIAL);

        Commande updated = service.findById(orderId);

        check(updated.getClient().getIdClient() == 2,
                "Client was not updated");

        check(DATE.minusDays(1).equals(
                updated.getDateCommande()),
                "Date was not updated");

        check(orderNumber.equals(updated.getNumero()),
                "Commercial number was modified");

        check(updated.getUtilisateur().getIdUtilisateur()
                == COMMERCIAL,
                "Creator was modified");

        checkTotals(updated,
                "650.000", "123.500", "773.500");

        // Reject an invalid replacement
        Commande invalidEdit = service.findById(orderId);

        invalidEdit.getLignes().get(0).setQuantite(-10);

        expectBusiness(() ->
                service.updateDraftOrder(
                        invalidEdit, COMMERCIAL));

        checkTotals(service.findById(orderId),
                "650.000", "123.500", "773.500");

        pass("T05 - Draft update");


        // T06: Historical prices
        // Create an independent product for this test
        Produit testProduct = new Produit();

        testProduct.setReference("ORDER-" + token);
        testProduct.setDesignation("Order service test");
        testProduct.setPrixHt(new BigDecimal("50.000"));
        testProduct.setTauxTva(new BigDecimal("19.00"));
        testProduct.setQuantiteStock(10);

        int productId = productService.createProduct(
                testProduct, MAGASINIER);

        int historicalId = service.createOrder(
                createOrder(1, createLine(productId, 1)),
                COMMERCIAL);

        // Change catalog price and VAT
        Produit changed = productService.findById(productId);

        changed.setPrixHt(new BigDecimal("60.000"));
        changed.setTauxTva(new BigDecimal("20.00"));

        productService.updateProduct(changed, MAGASINIER);

        Commande historical =
                service.findById(historicalId);

        checkMoney("50.000",
                historical.getLignes().get(0)
                        .getPrixUnitaireHt());

        // Change an existing line and add a new line
        historical.getLignes().get(0).setQuantite(2);

        historical.addLine(createLine(productId, 1));

        service.updateDraftOrder(historical, COMMERCIAL);

        Commande historyUpdated =
                service.findById(historicalId);

        check(historyUpdated.getLignes().size() == 2,
                "Incorrect historical line count");

        LigneCommande oldLine =
                historyUpdated.getLignes().get(0);

        LigneCommande newLine =
                historyUpdated.getLignes().get(1);

        checkMoney("50.000", oldLine.getPrixUnitaireHt());
        checkMoney("19.00", oldLine.getTauxTva());

        checkMoney("60.000", newLine.getPrixUnitaireHt());
        checkMoney("20.00", newLine.getTauxTva());

        checkTotals(historyUpdated,
                "160.000", "31.000", "191.000");

        // Reject a line belonging to another order
        Commande forged = service.findById(historicalId);

        forged.getLignes().get(0).setIdLigne(
                updated.getLignes().get(0).getIdLigne());

        expectBusiness(() ->
                service.updateDraftOrder(forged, COMMERCIAL));

        checkTotals(service.findById(historicalId),
                "160.000", "31.000", "191.000");

        pass("T06 - Historical prices preserved");


        // T07: Validate without decreasing stock
        service.validateOrder(orderId, COMMERCIAL);
        service.validateOrder(historicalId, COMMERCIAL);

        checkStatus(service, orderId,
                StatutCommande.VALIDEE);

        checkStatus(service, historicalId,
                StatutCommande.VALIDEE);

        check(containsOrder(
                service.findDeliverableOrders(), orderId),
                "Validated order is not deliverable");

        expectBusiness(() ->
                service.validateOrder(orderId, COMMERCIAL));

        expectBusiness(() ->
                service.updateDraftOrder(edit, COMMERCIAL));

        checkOriginalStocks(productService, originalProducts);

        check(productService.findById(productId)
                .getQuantiteStock() == 10,
                "Stock changed during order validation");

        pass("T07 - Validation without stock decrease");


        // T08: Empty order
        int emptyId = service.createOrder(
                createOrder(1), COMMERCIAL);

        expectBusiness(() ->
                service.validateOrder(emptyId, COMMERCIAL));

        checkStatus(service, emptyId,
                StatutCommande.BROUILLON);

        service.cancelOrder(emptyId, COMMERCIAL);

        checkStatus(service, emptyId,
                StatutCommande.ANNULEE);

        pass("T08 - Empty order validation rejected");


        // T09: Inactive client and product
        Client testClient = new Client();

        testClient.setRaisonSociale("OrderTest-" + token);
        testClient.setAdresse("Temporary address");
        testClient.setTelephone("00000097");

        int clientId = clientService.createClient(
                testClient, COMMERCIAL);

        int inactiveOrderId = service.createOrder(
                createOrder(clientId, createLine(productId, 1)),
                COMMERCIAL);

        productService.disableProduct(productId, MAGASINIER);

        expectBusiness(() ->
                service.createOrder(
                        createOrder(1, createLine(productId, 1)),
                        COMMERCIAL));

        // Recheck product state during validation
        expectBusiness(() ->
                service.validateOrder(
                        inactiveOrderId, COMMERCIAL));

        clientService.disableClient(clientId, COMMERCIAL);

        expectBusiness(() ->
                service.createOrder(
                        createOrder(clientId, createLine(1, 1)),
                        COMMERCIAL));

        // Recheck client state during validation
        expectBusiness(() ->
                service.validateOrder(
                        inactiveOrderId, COMMERCIAL),
                "Client not found or inactive.");

        checkStatus(service, inactiveOrderId,
                StatutCommande.BROUILLON);

        service.cancelOrder(inactiveOrderId, COMMERCIAL);

        checkStatus(service, inactiveOrderId,
                StatutCommande.ANNULEE);

        pass("T09 - Inactive client and product rejected");


        // T10: Cancel an order and its draft delivery
        Commande mainOrder = service.findById(orderId);

        int draftDeliveryId = createDeliveryFixture(
                orderId,
                mainOrder.getLignes().get(0).getIdLigne(),
                1, false);

        check("BROUILLON".equals(
                getDeliveryStatus(draftDeliveryId)),
                "Delivery must be a draft");

        service.cancelOrder(orderId, COMMERCIAL);

        checkStatus(service, orderId,
                StatutCommande.ANNULEE);

        check("ANNULEE".equals(
                getDeliveryStatus(draftDeliveryId)),
                "Draft delivery was not cancelled");

        check(!containsOrder(
                service.findDeliverableOrders(), orderId),
                "Cancelled order is deliverable");

        expectBusiness(() ->
                service.cancelOrder(orderId, COMMERCIAL));

        pass("T10 - Order and draft delivery cancellation");


        // T11: Simulate a validated partial delivery
        Commande deliverable =
                service.findById(historicalId);

        int validatedDeliveryId = createDeliveryFixture(
                historicalId,
                deliverable.getLignes().get(0).getIdLigne(),
                1, true);

        check("VALIDEE".equals(
                getDeliveryStatus(validatedDeliveryId)),
                "Delivery fixture validation failed");

        checkStatus(service, historicalId,
                StatutCommande.PARTIELLEMENT_LIVREE);

        expectBusiness(() ->
                service.cancelOrder(
                        historicalId, COMMERCIAL));

        checkStatus(service, historicalId,
                StatutCommande.PARTIELLEMENT_LIVREE);

        check(containsOrder(
                service.findDeliverableOrders(), historicalId),
                "Remaining delivery quantities not found");

        check(productService.findById(productId)
                .getQuantiteStock() == 9,
                "Unexpected test product stock");

        pass("T11 - Cancellation after delivery rejected");


        // T12: Verify final database state
        List<Commande> finalOrders = service.findAll();

        check(finalOrders.size() == initialCount + 4,
                "Unexpected final order count");

        long uniqueNumbers = finalOrders.stream()
                .map(Commande::getNumero)
                .distinct()
                .count();

        check(uniqueNumbers == finalOrders.size(),
                "Duplicate order number found");

        checkOriginalStocks(productService, originalProducts);

        checkStatus(service, orderId,
                StatutCommande.ANNULEE);

        checkStatus(service, emptyId,
                StatutCommande.ANNULEE);

        checkStatus(service, inactiveOrderId,
                StatutCommande.ANNULEE);

        checkStatus(service, historicalId,
                StatutCommande.PARTIELLEMENT_LIVREE);

        check(!productService.findById(productId).isActif(),
                "Test product is still active");

        check(!clientService.findById(clientId).isActif(),
                "Test client is still active");

        pass("T12 - Final state");

        System.out.println("--------------------------");
        System.out.println("Initial orders: " + initialCount);
        System.out.println("Final orders: " + finalOrders.size());
        System.out.println("Test cancelled orders: 3");
        System.out.println("Test partially delivered orders: 1");
        System.out.println("Original stocks: UNCHANGED");

        System.out.println(
                "ALL 12 ORDER SERVICE TESTS PASSED");
    }


    // Build an order using only the required input
    private static Commande createOrder(
            int clientId, LigneCommande... lines) {

        Client client = new Client();
        client.setIdClient(clientId);

        Commande order = new Commande();

        order.setClient(client);
        order.setDateCommande(DATE);
        order.setLignes(List.of(lines));

        return order;
    }


    // Build an order line with untrusted input prices
    private static LigneCommande createLine(
            int productId, int quantity) {

        Produit product = new Produit();
        product.setIdProduit(productId);

        LigneCommande line = new LigneCommande();

        line.setProduit(product);
        line.setQuantite(quantity);

        // The service must replace these supplied values
        line.setPrixUnitaireHt(new BigDecimal("0.001"));
        line.setTauxTva(BigDecimal.ZERO);

        return line;
    }


    // Create a delivery fixture for integration testing
    private static int createDeliveryFixture(
            int orderId, int lineId,
            int quantity, boolean validated)
            throws SQLException {

        CommandeDAO orderDAO = new CommandeDAO();
        ProduitDAO productDAO = new ProduitDAO();

        try (Connection c =
                DatabaseConnection.getConnection()) {

            check("GestionCommercialeServicesTest"
                    .equals(c.getCatalog()),
                    "Wrong database");

            c.setTransactionIsolation(
                    Connection.TRANSACTION_SERIALIZABLE);

            c.setAutoCommit(false);

            try {

                check(orderDAO.lockById(c, orderId),
                        "Order lock failed");

                Commande order = orderDAO.findById(c, orderId);

                check(order.getStatut()
                        == StatutCommande.VALIDEE,
                        "Order must be validated");

                LigneCommande line = order.getLignes().stream()
                        .filter(l -> l.getIdLigne() == lineId)
                        .findFirst()
                        .orElseThrow();

                check(quantity > 0
                        && quantity < line.getQuantite(),
                        "Invalid partial delivery quantity");

                int deliveryId;

                String sql = """
                    INSERT INTO dbo.BON_LIVRAISON
                        (numero, date_bl, statut, id_commande)
                    VALUES (?, ?, 'BROUILLON', ?)
                    """;

                try (PreparedStatement ps =
                        c.prepareStatement(
                            sql, Statement.RETURN_GENERATED_KEYS)) {

                    ps.setString(1, "TEST-BL-"
                            + UUID.randomUUID().toString()
                                    .substring(0, 16));

                    ps.setDate(2, Date.valueOf(DATE));
                    ps.setInt(3, orderId);

                    check(ps.executeUpdate() == 1,
                            "Delivery fixture failed");

                    try (ResultSet rs = ps.getGeneratedKeys()) {

                        check(rs.next(), "Missing delivery ID");

                        deliveryId = rs.getInt(1);
                    }
                }

                String lineSql = """
                    INSERT INTO dbo.LIGNE_BL
                        (id_bl, id_ligne_commande, quantite_livree)
                    VALUES (?, ?, ?)
                    """;

                try (PreparedStatement ps =
                        c.prepareStatement(lineSql)) {

                    ps.setInt(1, deliveryId);
                    ps.setInt(2, lineId);
                    ps.setInt(3, quantity);

                    check(ps.executeUpdate() == 1,
                            "Delivery line fixture failed");
                }

                // Simulate delivery validation
                if (validated) {

                    check(productDAO.decreaseStock(
                            c, line.getProduit().getIdProduit(),
                            quantity) == 1,
                            "Stock decrease failed");

                    String updateSql = """
                        UPDATE dbo.BON_LIVRAISON
                        SET statut = 'VALIDEE'
                        WHERE id_bl = ?
                          AND statut = 'BROUILLON'
                        """;

                    try (PreparedStatement ps =
                            c.prepareStatement(updateSql)) {

                        ps.setInt(1, deliveryId);

                        check(ps.executeUpdate() == 1,
                                "Delivery validation failed");
                    }

                    check(orderDAO.updateStatus(
                            c, orderId,
                            StatutCommande.PARTIELLEMENT_LIVREE)
                            == 1,
                            "Order status update failed");
                }

                c.commit();

                return deliveryId;

            } catch (SQLException | RuntimeException | Error e) {

                try {
                    c.rollback();
                } catch (SQLException rollbackError) {
                    e.addSuppressed(rollbackError);
                }

                throw e;
            }
        }
    }


    // Read a delivery status
    private static String getDeliveryStatus(int deliveryId)
            throws SQLException {

        String sql = """
            SELECT statut
            FROM dbo.BON_LIVRAISON
            WHERE id_bl = ?
            """;

        try (Connection c =
                DatabaseConnection.getConnection();
             PreparedStatement ps =
                c.prepareStatement(sql)) {

            ps.setInt(1, deliveryId);

            try (ResultSet rs = ps.executeQuery()) {

                check(rs.next(), "Delivery not found");

                return rs.getString("statut");
            }
        }
    }


    // Verify original product stocks
    private static void checkOriginalStocks(
            ProduitService service,
            List<Produit> products) {

        for (Produit original : products) {

            Produit current = service.findById(
                    original.getIdProduit());

            check(current != null,
                    "Original product missing");

            check(current.getQuantiteStock()
                    == original.getQuantiteStock(),
                    "Original stock modified");
        }
    }


    private static boolean containsOrder(
            List<Commande> orders, int orderId) {

        return orders.stream()
                .anyMatch(o -> o.getIdCommande() == orderId);
    }


    private static void checkStatus(
            CommandeService service, int orderId,
            StatutCommande expected) {

        Commande order = service.findById(orderId);

        check(order != null, "Order not found");

        check(order.getStatut() == expected,
                "Unexpected order status");
    }


    private static void checkTotals(
            Commande order, String ht,
            String tva, String ttc) {

        check(order != null, "Order not found");

        checkMoney(ht, order.calculateTotalHt());
        checkMoney(tva, order.calculateTotalTva());
        checkMoney(ttc, order.calculateTotalTtc());
    }


    private static void checkMoney(
            String expected, BigDecimal actual) {

        check(new BigDecimal(expected).equals(actual),
                "Expected: " + expected + ", Actual: " + actual);
    }


    private static void expectBusiness(Runnable action) {

        expectBusiness(action, null);
    }


    private static void expectBusiness(
            Runnable action, String expectedMessage) {

        try {

            action.run();

        } catch (BusinessException e) {

            if (expectedMessage != null) {

                check(expectedMessage.equals(e.getMessage()),
                        "Unexpected business error");
            }

            return;
        }

        throw new AssertionError(
                "Expected BusinessException");
    }


    private static void check(
            boolean condition, String message) {

        if (!condition) {
            throw new AssertionError(message);
        }
    }


    private static void pass(String name) {

        System.out.println("[PASS] " + name);
    }
}

