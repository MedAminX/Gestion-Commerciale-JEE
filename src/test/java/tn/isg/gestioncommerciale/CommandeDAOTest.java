
package tn.isg.gestioncommerciale;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.sql.*;
import java.util.List;
import java.util.UUID;
import java.util.Arrays;

import tn.isg.gestioncommerciale.dao.*;
import tn.isg.gestioncommerciale.model.*;
import tn.isg.gestioncommerciale.util.DatabaseConnection;

public class CommandeDAOTest {

    public static void main(String[] args) {

        CommandeDAO dao = new CommandeDAO();
        ClientDAO clientDAO = new ClientDAO();
        UtilisateurDAO userDAO = new UtilisateurDAO();
        ProduitDAO productDAO = new ProduitDAO();

        String token = UUID.randomUUID().toString()
                .substring(0, 16);

        LocalDate date = LocalDate.of(2026, 12, 4);

        try (Connection c =
                DatabaseConnection.getConnection()) {

            check("GestionCommerciale".equals(c.getCatalog()),
                    "Unexpected database");

            int[] initialCounts = countDocuments(c);

            // T01: Read orders
            int initialCount = dao.findAll(c).size();

            check(initialCount == initialCounts[0],
                    "Incorrect order count");

            check(dao.findById(c, -1) == null,
                    "Unexpected order");

            check(dao.findLinesByOrderId(c, -1).isEmpty(),
                    "Unexpected order lines");

            System.out.println("Initial orders: " + initialCount);
            pass("T01 - Read orders");

            // Load existing clients, user and products
            Client client = clientDAO.findById(c, 1);
            Client otherClient = clientDAO.findById(c, 2);
            Utilisateur user = userDAO.findById(c, 2);
            Utilisateur otherUser = userDAO.findById(c, 1);

            Produit keyboard = productDAO.findById(c, 1);
            Produit mouse = productDAO.findById(c, 2);

            check(client != null && otherClient != null
                    && user != null && otherUser != null
                    && keyboard != null && mouse != null,
                    "Missing initial data");

            int keyboardStock = keyboard.getQuantiteStock();
            int mouseStock = mouse.getQuantiteStock();

            check(keyboardStock >= 10 && mouseStock >= 5,
                    "Insufficient stock for test");

            checkMoney("50.000", keyboard.getPrixHt());
            checkMoney("30.000", mouse.getPrixHt());
            checkMoney("19.00", keyboard.getTauxTva());
            checkMoney("19.00", mouse.getTauxTva());

            // Start transaction
            c.setAutoCommit(false);

            int orderId;
            int cancelledOrderId;

            try {

                // T02: Insert a draft order
                Commande order = new Commande();

                String number = "TEST-CMD-" + token;

                order.setNumero(number);
                order.setDateCommande(date);
                order.setClient(client);
                order.setUtilisateur(user);

                orderId = dao.insert(c, order);

                check(orderId > 0, "Invalid generated ID");

                order.setIdCommande(orderId);

                Commande inserted = dao.findById(c, orderId);

                check(inserted != null, "Order not found");

                check(number.equals(inserted.getNumero()),
                        "Incorrect order number");

                check(date.equals(inserted.getDateCommande()),
                        "Incorrect order date");

                check(inserted.getStatut()
                        == StatutCommande.BROUILLON,
                        "Incorrect initial status");

                check(inserted.getClient().getIdClient() == 1,
                        "Incorrect client");

                check(inserted.getUtilisateur()
                        .getIdUtilisateur() == 2,
                        "Incorrect creator");

                pass("T02 - insert");
                System.out.println("Generated order ID: " + orderId);


                // T03: Reject validation of an empty order
                check(!inserted.hasLines(),
                        "Order should be empty");

                check(dao.updateStatus(c, orderId,
                        StatutCommande.VALIDEE) == 0,
                        "Empty order was validated");

                check(!containsOrder(
                        dao.findDeliverableOrders(c), orderId),
                        "Draft order is deliverable");

                pass("T03 - Empty order rejected");


                // T04: Insert two order lines
                LigneCommande line1 = createLine(keyboard, 10);
                LigneCommande line2 = createLine(mouse, 5);

                int line1Id = dao.insertLine(c, orderId, line1);
                int line2Id = dao.insertLine(c, orderId, line2);

                check(line1Id > 0 && line2Id > 0
                        && line1Id != line2Id,
                        "Invalid generated line IDs");

                List<LigneCommande> lines =
                        dao.findLinesByOrderId(c, orderId);

                check(lines.size() == 2,
                        "Expected two order lines");

                Commande loaded = dao.findById(c, orderId);

                checkTotals(loaded);

                pass("T04 - Order lines and totals");

                System.out.println("HT: "
                        + loaded.calculateTotalHt());

                System.out.println("TVA: "
                        + loaded.calculateTotalTva());

                System.out.println("TTC: "
                        + loaded.calculateTotalTtc());


                // T05: Search orders
                check(containsOrder(
                        dao.findAll(c), orderId),
                        "Order missing from findAll");

                check(containsOrder(
                        dao.findByClientId(c, 1), orderId),
                        "Client history failed");

                check(!containsOrder(
                        dao.findByClientId(c, 2), orderId),
                        "Incorrect client history");

                check(containsOrder(
                        dao.search(c, 1, date, date,
                                StatutCommande.BROUILLON),
                        orderId),
                        "Combined search failed");

                check(containsOrder(
                        dao.search(c, null, null, null, null),
                        orderId),
                        "Search without filters failed");

                check(!containsOrder(
                        dao.search(c, null, date.plusDays(1),
                                null, null),
                        orderId),
                        "Start date filter failed");

                check(!containsOrder(
                        dao.search(c, null, null,
                                date.minusDays(1), null),
                        orderId),
                        "End date filter failed");

                check(!containsOrder(
                        dao.search(c, null, null, null,
                                StatutCommande.VALIDEE),
                        orderId),
                        "Status filter failed");

                pass("T05 - Search and filters");


                // T06: Update the draft order
                order.setClient(otherClient);
                order.setDateCommande(date.plusDays(1));

                // These properties must remain unchanged
                order.setNumero("MUST-NOT-CHANGE");
                order.setUtilisateur(otherUser);

                check(dao.update(c, order) == 1,
                        "Draft update failed");

                Commande updated = dao.findById(c, orderId);

                check(updated.getClient().getIdClient() == 2,
                        "Client was not updated");

                check(date.plusDays(1).equals(
                        updated.getDateCommande()),
                        "Date was not updated");

                check(number.equals(updated.getNumero()),
                        "Order number was modified");

                check(updated.getUtilisateur()
                        .getIdUtilisateur() == 2,
                        "Creator was modified");

                // Restore the original client and date
                order.setClient(client);
                order.setDateCommande(date);

                check(dao.update(c, order) == 1,
                        "Draft restoration failed");

                pass("T06 - Draft update");


                // T07: Historical prices and VAT
                Produit changed =
                        productDAO.findById(c, 1);

                changed.setPrixHt(new BigDecimal("60.000"));
                changed.setTauxTva(new BigDecimal("20.00"));

                check(productDAO.update(c, changed) == 1,
                        "Catalog update failed");

                Commande historical =
                        dao.findById(c, orderId);

                LigneCommande historicalLine =
                        historical.getLignes().stream()
                        .filter(l -> l.getProduit()
                                .getIdProduit() == 1)
                        .findFirst()
                        .orElseThrow();

                checkMoney("60.000",
                        historicalLine.getProduit().getPrixHt());

                checkMoney("50.000",
                        historicalLine.getPrixUnitaireHt());

                checkMoney("19.00",
                        historicalLine.getTauxTva());

                checkTotals(historical);

                // Restore the original catalog values
                check(productDAO.update(c, keyboard) == 1,
                        "Catalog restoration failed");

                pass("T07 - Historical prices");


                // T08: Replace draft lines
                check(dao.deleteLinesByOrderId(c, orderId) == 2,
                        "Draft line deletion failed");

                check(dao.findLinesByOrderId(c, orderId).isEmpty(),
                        "Lines were not deleted");

                line1Id = dao.insertLine(c, orderId, line1);
                line2Id = dao.insertLine(c, orderId, line2);

                check(line1Id > 0 && line2Id > 0,
                        "Line replacement failed");

                checkTotals(dao.findById(c, orderId));

                pass("T08 - Replace draft lines");


                // T09: Validate and protect the order
                check(dao.updateStatus(c, orderId,
                        StatutCommande.VALIDEE) == 1,
                        "Order validation failed");

                checkStatus(dao, c, orderId,
                        StatutCommande.VALIDEE);

                check(dao.update(c, order) == 0,
                        "Validated order was modified");

                check(dao.deleteLinesByOrderId(c, orderId) == 0,
                        "Validated lines were deleted");

                check(dao.updateStatus(c, orderId,
                        StatutCommande.BROUILLON) == 0,
                        "Invalid status transition accepted");

                boolean rejected = false;

                try {
                    dao.insertLine(c, orderId, line1);
                } catch (SQLException e) {

                    if (!"Order line insertion failed."
                            .equals(e.getMessage())) {
                        throw e;
                    }

                    rejected = true;
                }

                check(rejected,
                        "Validated order accepted a new line");

                check(dao.findLinesByOrderId(c, orderId).size()
                        == 2, "Validated lines were modified");

                check(containsOrder(
                        dao.findDeliverableOrders(c), orderId),
                        "Validated order is not deliverable");

                // Create another order to test cancellation
                Commande cancelled = new Commande();

                cancelled.setNumero("TEST-CANCEL-" + token);
                cancelled.setDateCommande(date);
                cancelled.setClient(client);
                cancelled.setUtilisateur(user);

                cancelledOrderId = dao.insert(c, cancelled);

                dao.insertLine(c, cancelledOrderId, line1);

                check(dao.updateStatus(c, cancelledOrderId,
                        StatutCommande.VALIDEE) == 1,
                        "Second order validation failed");

                check(dao.updateStatus(c, cancelledOrderId,
                        StatutCommande.ANNULEE) == 1,
                        "Order cancellation failed");

                checkStatus(dao, c, cancelledOrderId,
                        StatutCommande.ANNULEE);

                check(!containsOrder(
                        dao.findDeliverableOrders(c),
                        cancelledOrderId),
                        "Cancelled order is deliverable");

                // Order validation must not decrease stock
                checkStock(productDAO, c, 1, keyboardStock);
                checkStock(productDAO, c, 2, mouseStock);

                pass("T09 - Validation and cancellation");


                // T10: Partial delivery fixture
                int delivery1 = createDelivery(
                        c, orderId, "TEST-BL1-" + token,
                        date, line1Id, 6, line2Id, 2);

                validateDelivery(c, delivery1);

                check(productDAO.decreaseStock(c, 1, 6) == 1,
                        "Keyboard stock update failed");

                check(productDAO.decreaseStock(c, 2, 2) == 1,
                        "Mouse stock update failed");

                check(dao.updateStatus(c, orderId,
                        StatutCommande.ANNULEE) == 0,
                        "Order with validated delivery cancelled");

                check(dao.updateStatus(c, orderId,
                        StatutCommande.PARTIELLEMENT_LIVREE) == 1,
                        "Partial status update failed");

                checkStatus(dao, c, orderId,
                        StatutCommande.PARTIELLEMENT_LIVREE);

                check(containsOrder(
                        dao.findDeliverableOrders(c), orderId),
                        "Partially delivered order missing");

                checkStock(productDAO, c, 1, keyboardStock - 6);
                checkStock(productDAO, c, 2, mouseStock - 2);

                pass("T10 - Partial delivery");


                // T11: Complete delivery fixture
                int delivery2 = createDelivery(
                        c, orderId, "TEST-BL2-" + token,
                        date, line1Id, 4, line2Id, 3);

                // Draft deliveries must not count as delivered
                check(containsOrder(
                        dao.findDeliverableOrders(c), orderId),
                        "Draft delivery was counted");

                validateDelivery(c, delivery2);

                check(productDAO.decreaseStock(c, 1, 4) == 1,
                        "Keyboard stock update failed");

                check(productDAO.decreaseStock(c, 2, 3) == 1,
                        "Mouse stock update failed");

                check(!containsOrder(
                        dao.findDeliverableOrders(c), orderId),
                        "Order has no remaining quantity");

                check(dao.updateStatus(c, orderId,
                        StatutCommande.LIVREE) == 1,
                        "Delivered status update failed");

                checkStatus(dao, c, orderId,
                        StatutCommande.LIVREE);

                check(!containsOrder(
                        dao.findDeliverableOrders(c), orderId),
                        "Delivered order is still deliverable");

                checkStock(productDAO, c, 1, keyboardStock - 10);
                checkStock(productDAO, c, 2, mouseStock - 5);

                checkTotals(dao.findById(c, orderId));

                pass("T11 - Complete delivery");

            } finally {

                // Always cancel temporary modifications
                c.rollback();

                System.out.println("ROLLBACK EXECUTED");
            }

            c.setAutoCommit(true);


            // T12: Verify rollback
            check(dao.findById(c, orderId) == null,
                    "Temporary order still exists");

            check(dao.findById(c, cancelledOrderId) == null,
                    "Cancelled test order still exists");

            check(dao.findLinesByOrderId(c, orderId).isEmpty(),
                    "Temporary lines still exist");

            check(Arrays.equals(initialCounts, countDocuments(c)),
                    "Document counts were modified");

            checkStock(productDAO, c, 1, keyboardStock);
            checkStock(productDAO, c, 2, mouseStock);

            Produit restored = productDAO.findById(c, 1);

            checkMoney("50.000", restored.getPrixHt());
            checkMoney("19.00", restored.getTauxTva());

            pass("T12 - Rollback");

            System.out.println("--------------------------");

            System.out.println("Initial orders: " + initialCount);

            System.out.println("Final orders: "
                    + dao.findAll(c).size());

            System.out.println(
                    "ALL 12 ORDER DAO TESTS PASSED");

        } catch (SQLException e) {

            System.out.println("TEST FAILED");
            System.out.println("SQL state: " + e.getSQLState());
            System.out.println("Error code: " + e.getErrorCode());
            System.out.println("Reason: " + e.getMessage());

            System.exit(1);

        } catch (AssertionError | RuntimeException e) {

            System.out.println("TEST FAILED: " + e.getMessage());

            System.exit(1);
        }
    }


    // Create an order line with historical values
    private static LigneCommande createLine(
            Produit product, int quantity) {

        LigneCommande line = new LigneCommande();

        line.setProduit(product);
        line.setQuantite(quantity);
        line.setPrixUnitaireHt(product.getPrixHt());
        line.setTauxTva(product.getTauxTva());

        return line;
    }


    // Create a temporary draft delivery
    private static int createDelivery(
            Connection c, int orderId, String number,
            LocalDate date, int line1Id, int quantity1,
            int line2Id, int quantity2)
            throws SQLException {

        String sql = """
            INSERT INTO dbo.BON_LIVRAISON
                (numero, date_bl, statut, id_commande)
            VALUES (?, ?, 'BROUILLON', ?)
            """;

        int deliveryId;

        try (PreparedStatement ps = c.prepareStatement(
                sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setString(1, number);
            ps.setDate(2, Date.valueOf(date));
            ps.setInt(3, orderId);

            check(ps.executeUpdate() == 1,
                    "Delivery fixture insertion failed");

            try (ResultSet rs = ps.getGeneratedKeys()) {

                check(rs.next(), "Missing delivery ID");

                deliveryId = rs.getInt(1);
            }
        }

        insertDeliveryLine(c, deliveryId, line1Id, quantity1);
        insertDeliveryLine(c, deliveryId, line2Id, quantity2);

        return deliveryId;
    }


    // Insert a temporary delivery line
    private static void insertDeliveryLine(
            Connection c, int deliveryId,
            int lineId, int quantity)
            throws SQLException {

        String sql = """
            INSERT INTO dbo.LIGNE_BL
                (id_bl, id_ligne_commande, quantite_livree)
            VALUES (?, ?, ?)
            """;

        try (PreparedStatement ps = c.prepareStatement(sql)) {

            ps.setInt(1, deliveryId);
            ps.setInt(2, lineId);
            ps.setInt(3, quantity);

            check(ps.executeUpdate() == 1,
                    "Delivery line fixture failed");
        }
    }


    // Mark a test delivery as validated
    private static void validateDelivery(
            Connection c, int deliveryId)
            throws SQLException {

        String sql = """
            UPDATE dbo.BON_LIVRAISON
            SET statut = 'VALIDEE'
            WHERE id_bl = ?
              AND statut = 'BROUILLON'
            """;

        try (PreparedStatement ps = c.prepareStatement(sql)) {

            ps.setInt(1, deliveryId);

            check(ps.executeUpdate() == 1,
                    "Delivery fixture validation failed");
        }
    }


    // Count order and delivery documents
    private static int[] countDocuments(Connection c)
            throws SQLException {

        String sql = """
            SELECT
                (SELECT COUNT(*) FROM dbo.COMMANDE),
                (SELECT COUNT(*) FROM dbo.LIGNE_COMMANDE),
                (SELECT COUNT(*) FROM dbo.BON_LIVRAISON),
                (SELECT COUNT(*) FROM dbo.LIGNE_BL)
            """;

        try (
            PreparedStatement ps = c.prepareStatement(sql);
            ResultSet rs = ps.executeQuery()
        ) {

            check(rs.next(), "Document count failed");

            return new int[]{
                rs.getInt(1),
                rs.getInt(2),
                rs.getInt(3),
                rs.getInt(4)
            };
        }
    }


    // Check if an order exists in a list
    private static boolean containsOrder(
            List<Commande> orders, int orderId) {

        for (Commande order : orders) {

            if (order.getIdCommande() == orderId) {
                return true;
            }
        }

        return false;
    }


    // Check order totals
    private static void checkTotals(Commande order) {

        check(order != null, "Order not found");

        checkMoney("650.000", order.calculateTotalHt());
        checkMoney("123.500", order.calculateTotalTva());
        checkMoney("773.500", order.calculateTotalTtc());
    }


    // Verify order status
    private static void checkStatus(
            CommandeDAO dao, Connection c,
            int orderId, StatutCommande expected)
            throws SQLException {

        Commande order = dao.findById(c, orderId);

        check(order != null, "Order not found");

        check(order.getStatut() == expected,
                "Unexpected order status");
    }


    // Verify product stock
    private static void checkStock(
            ProduitDAO dao, Connection c,
            int productId, int expected)
            throws SQLException {

        Produit product = dao.findById(c, productId);

        check(product != null, "Product not found");

        check(product.getQuantiteStock() == expected,
                "Unexpected stock");
    }


    // Check monetary value and decimal scale
    private static void checkMoney(
            String expected, BigDecimal actual) {

        check(new BigDecimal(expected).equals(actual),
                "Expected: " + expected + ", Actual: " + actual);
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
