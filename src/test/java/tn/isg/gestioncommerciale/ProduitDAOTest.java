
package tn.isg.gestioncommerciale;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.UUID;

import tn.isg.gestioncommerciale.dao.ProduitDAO;
import tn.isg.gestioncommerciale.model.Produit;
import tn.isg.gestioncommerciale.util.DatabaseConnection;

public class ProduitDAOTest {

    public static void main(String[] args) {

        ProduitDAO dao = new ProduitDAO();

        String token = UUID.randomUUID().toString()
                .substring(0, 12);

        String reference = "TEST-" + token;
        String updatedReference = "UPD-" + token;

        try (Connection c =
                DatabaseConnection.getConnection()) {

            check("GestionCommerciale".equals(c.getCatalog()),
                    "Unexpected database");

            // T01: Retrieve all products
            List<Produit> products = dao.findAll(c);

            int initialCount = products.size();

            check(initialCount == 3,
                    "Expected three initial products");

            System.out.println(
                    "Initial products: " + initialCount);

            for (Produit p : products) {
                System.out.println(
                        p.getIdProduit() + " | "
                        + p.getDesignation() + " | "
                        + p.getPrixHt() + " DT | Stock: "
                        + p.getQuantiteStock());
            }

            System.out.println("[PASS] T01 - findAll");


            // T02: Find a product by ID
            Produit existing = dao.findById(c, 1);

            check(existing != null,
                    "Product not found");

            check("PR001".equals(existing.getReference()),
                    "Unexpected reference");

            checkMoney("50.000", existing.getPrixHt());
            checkMoney("19.00", existing.getTauxTva());

            check(dao.findById(c, -1) == null,
                    "Unexpected product");

            System.out.println("[PASS] T02 - findById");


            // T03: Search products
            check(containsProduct(
                    dao.search(c, "PR001"), 1),
                    "Reference search failed");

            check(containsProduct(
                    dao.search(c, "Clavier"), 1),
                    "Designation search failed");

            check(dao.search(c, "").size() == initialCount,
                    "Empty search failed");

            check(dao.search(c, "   ").size() == initialCount,
                    "Blank search failed");

            check(dao.search(c, null).size() == initialCount,
                    "Null search failed");

            check(dao.search(c, token).isEmpty(),
                    "Unexpected search result");

            System.out.println("[PASS] T03 - search");


            // Start transaction
            c.setAutoCommit(false);

            int generatedId;

            try {

                // T04: Insert a temporary product
                Produit product = new Produit();

                product.setReference(reference);
                product.setDesignation("Temporary " + token);
                product.setPrixHt(new BigDecimal("100.000"));
                product.setTauxTva(new BigDecimal("19.00"));
                product.setQuantiteStock(100);
                product.setActif(true);

                generatedId = dao.insert(c, product);

                check(generatedId > 0,
                        "Invalid generated ID");

                product.setIdProduit(generatedId);

                Produit inserted =
                        dao.findById(c, generatedId);

                check(inserted != null,
                        "Inserted product not found");

                check(reference.equals(
                        inserted.getReference()),
                        "Incorrect reference");

                check(product.getDesignation().equals(
                        inserted.getDesignation()),
                        "Incorrect designation");

                checkMoney("100.000", inserted.getPrixHt());
                checkMoney("19.00", inserted.getTauxTva());

                check(inserted.getQuantiteStock() == 100,
                        "Incorrect initial stock");

                check(inserted.isActif(),
                        "Product must be active");

                check(dao.findAll(c).size() == initialCount + 1,
                        "Incorrect product count");

                System.out.println("[PASS] T04 - insert");
                System.out.println("Generated ID: " + generatedId);


                // T05: Update catalog information
                product.setReference(updatedReference);
                product.setDesignation("Updated " + token + " %_[~");
                product.setPrixHt(new BigDecimal("120.500"));
                product.setTauxTva(new BigDecimal("20.00"));

                // These properties must remain unchanged
                product.setQuantiteStock(999);
                product.setActif(false);

                check(dao.update(c, product) == 1,
                        "Update failed");

                Produit updated =
                        dao.findById(c, generatedId);

                check(updated != null,
                        "Updated product not found");

                check(updatedReference.equals(
                        updated.getReference()),
                        "Reference was not updated");

                check(product.getDesignation().equals(
                        updated.getDesignation()),
                        "Designation was not updated");

                checkMoney("120.500", updated.getPrixHt());
                checkMoney("20.00", updated.getTauxTva());

                check(updated.getQuantiteStock() == 100,
                        "Stock was modified by update");

                check(updated.isActif(),
                        "Active state was modified by update");

                check(containsProduct(
                        dao.search(c, updatedReference),
                        generatedId),
                        "Updated reference search failed");

                check(containsProduct(
                        dao.search(c, token + " %_[~"),
                        generatedId),
                        "Literal characters search failed");

                check(dao.search(c, token + "%").isEmpty(),
                        "Percent escaping failed");

                check(dao.search(c, token + "_").isEmpty(),
                        "Underscore escaping failed");

                System.out.println(
                        "[PASS] T05 - update and stock preserved");


                // T06: Deactivate and reactivate
                check(dao.setActive(c, generatedId, false) == 1,
                        "Deactivation failed");

                check(!dao.findById(c, generatedId).isActif(),
                        "Product is still active");

                check(containsProduct(
                        dao.findAll(c), generatedId),
                        "Inactive product disappeared");

                check(dao.setActive(c, generatedId, true) == 1,
                        "Reactivation failed");

                check(dao.findById(c, generatedId).isActif(),
                        "Product is still inactive");

                System.out.println("[PASS] T06 - Active state");


                // T07: Decrease stock
                check(dao.decreaseStock(c, generatedId, 30) == 1,
                        "Stock decrease failed");

                checkStock(dao, c, generatedId, 70);

                System.out.println("[PASS] T07 - decreaseStock");
                System.out.println("Current stock: 70");


                // T08: Reject invalid stock decreases
                check(dao.decreaseStock(c, generatedId, 80) == 0,
                        "Insufficient stock was accepted");

                check(dao.decreaseStock(c, generatedId, 0) == 0,
                        "Zero quantity was accepted");

                check(dao.decreaseStock(c, generatedId, -10) == 0,
                        "Negative quantity was accepted");

                checkStock(dao, c, generatedId, 70);

                System.out.println(
                        "[PASS] T08 - Invalid decreases rejected");


                // T09: Adjust stock
                check(dao.adjustStock(c, generatedId, 20) == 1,
                        "Positive adjustment failed");

                checkStock(dao, c, generatedId, 90);

                check(dao.adjustStock(c, generatedId, -10) == 1,
                        "Negative adjustment failed");

                checkStock(dao, c, generatedId, 80);

                System.out.println("[PASS] T09 - adjustStock");
                System.out.println("Current stock: 80");


                // T10: Reject invalid stock adjustments
                check(dao.adjustStock(c, generatedId, -100) == 0,
                        "Negative stock was accepted");

                check(dao.adjustStock(c, generatedId, 0) == 0,
                        "Zero adjustment was accepted");

                check(dao.adjustStock(
                        c, generatedId, Integer.MAX_VALUE) == 0,
                        "Stock overflow was accepted");

                checkStock(dao, c, generatedId, 80);

                // Verify that zero stock is allowed
                check(dao.decreaseStock(c, generatedId, 80) == 1,
                        "Exact stock decrease failed");

                checkStock(dao, c, generatedId, 0);

                check(dao.decreaseStock(c, generatedId, 1) == 0,
                        "Decrease from zero stock accepted");

                checkStock(dao, c, generatedId, 0);

                System.out.println(
                        "[PASS] T10 - Stock limits");


                // T11: Missing product
                product.setIdProduit(-1);

                check(dao.update(c, product) == 0,
                        "Unexpected update");

                check(dao.setActive(c, -1, false) == 0,
                        "Unexpected deactivation");

                check(dao.decreaseStock(c, -1, 1) == 0,
                        "Unexpected stock decrease");

                check(dao.adjustStock(c, -1, 1) == 0,
                        "Unexpected stock adjustment");

                System.out.println("[PASS] T11 - Missing product");

            } finally {

                // Cancel all test modifications
                c.rollback();

                System.out.println("ROLLBACK EXECUTED");
            }

            c.setAutoCommit(true);


            // T12: Verify rollback
            check(dao.findById(c, generatedId) == null,
                    "Temporary product still exists");

            check(dao.search(c, token).isEmpty(),
                    "Temporary data still exists");

            int finalCount = dao.findAll(c).size();

            check(finalCount == initialCount,
                    "Product count was modified");

            // Verify original products and stock
            for (Produit original : products) {

                Produit current = dao.findById(
                        c, original.getIdProduit());

                check(current != null,
                        "Original product missing");

                check(original.getReference().equals(
                        current.getReference()),
                        "Original reference modified");

                check(original.getDesignation().equals(
                        current.getDesignation()),
                        "Original designation modified");

                checkMoney(original.getPrixHt().toPlainString(),
                        current.getPrixHt());

                checkMoney(original.getTauxTva().toPlainString(),
                        current.getTauxTva());

                check(current.getQuantiteStock()
                        == original.getQuantiteStock(),
                        "Original stock modified");

                check(current.isActif() == original.isActif(),
                        "Original active state modified");
            }

            System.out.println("[PASS] T12 - Rollback");

            System.out.println("--------------------------");
            System.out.println("Initial products: " + initialCount);
            System.out.println("Final products: " + finalCount);
            System.out.println("ALL 12 PRODUCT DAO TESTS PASSED");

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

    // Check whether a product exists in a list
    private static boolean containsProduct(
            List<Produit> products, int productId) {

        for (Produit p : products) {
            if (p.getIdProduit() == productId) {
                return true;
            }
        }

        return false;
    }

    // Verify a product's stock
    private static void checkStock(
            ProduitDAO dao, Connection c,
            int productId, int expected)
            throws SQLException {

        Produit product = dao.findById(c, productId);

        check(product != null, "Product not found");

        check(product.getQuantiteStock() == expected,
                "Expected stock: " + expected
                + ", Actual: " + product.getQuantiteStock());
    }

    // Verify monetary value and decimal scale
    private static void checkMoney(
            String expected, BigDecimal actual) {

        check(new BigDecimal(expected).equals(actual),
                "Expected: " + expected + ", Actual: " + actual);
    }

    // Verify a test condition
    private static void check(
            boolean condition, String message) {

        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
