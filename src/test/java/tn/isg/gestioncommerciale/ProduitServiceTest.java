
package tn.isg.gestioncommerciale;

import java.math.BigDecimal;
import java.sql.Connection;
import java.util.List;
import java.util.UUID;

import tn.isg.gestioncommerciale.model.Produit;
import tn.isg.gestioncommerciale.service.ProduitService;
import tn.isg.gestioncommerciale.service.BusinessException;
import tn.isg.gestioncommerciale.util.DatabaseConnection;

public class ProduitServiceTest {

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

        ProduitService service = new ProduitService();

        String token = UUID.randomUUID().toString()
                .substring(0, 12);

        String reference = "TEST-" + token;
        String updatedReference = "UPD-" + token;


        // T01: Retrieve and search products
        List<Produit> originalProducts = service.findAll();

        int initialCount = originalProducts.size();

        check(initialCount >= 3,
                "Missing initial products");

        Produit keyboard = service.findById(1);

        check(keyboard != null,
                "Initial product not found");

        check(containsProduct(
                service.search("PR001"), 1),
                "Reference search failed");

        check(containsProduct(
                service.search("Clavier"), 1),
                "Designation search failed");

        check(service.search("").size() == initialCount,
                "Empty search failed");

        System.out.println("Initial products: " + initialCount);

        pass("T01 - Product retrieval");


        // Prepare a fictional product
        Produit product = new Produit();

        product.setReference(reference);
        product.setDesignation("ServiceTest-" + token);
        product.setPrixHt(new BigDecimal("100.000"));
        product.setTauxTva(new BigDecimal("19.00"));
        product.setQuantiteStock(100);
        product.setActif(false);


        // T02: Unauthorized operations
        expectBusiness(() ->
                service.createProduct(product, ADMIN));

        expectBusiness(() ->
                service.createProduct(product, COMMERCIAL));

        expectBusiness(() ->
                service.createProduct(product, COMPTABLE));

        expectBusiness(() ->
                service.createProduct(product, -1));

        expectBusiness(() ->
                service.updateProduct(keyboard, COMMERCIAL));

        expectBusiness(() ->
                service.adjustStock(1, 10, COMMERCIAL));

        expectBusiness(() ->
                service.disableProduct(1, ADMIN));

        check(service.findAll().size() == initialCount,
                "Unauthorized creation");

        pass("T02 - Unauthorized operations rejected");


        // T03: Create a new product
        int productId = service.createProduct(
                product, MAGASINIER);

        check(productId > 0,
                "Invalid generated ID");

        product.setIdProduit(productId);

        Produit created = service.findById(productId);

        check(created != null,
                "Created product not found");

        check(reference.equals(created.getReference()),
                "Incorrect reference");

        check(product.getDesignation().equals(
                created.getDesignation()),
                "Incorrect designation");

        checkMoney("100.000", created.getPrixHt());
        checkMoney("19.00", created.getTauxTva());

        check(created.getQuantiteStock() == 100,
                "Incorrect initial stock");

        check(created.isActif(),
                "New product must be active");

        check(containsProduct(
                service.search(reference), productId),
                "New product search failed");

        pass("T03 - Product creation");

        System.out.println("Generated product ID: " + productId);


        // T04: Reject duplicate references
        expectBusiness(() ->
                service.createProduct(product, MAGASINIER));

        product.setReference(keyboard.getReference());

        expectBusiness(() ->
                service.updateProduct(product, MAGASINIER));

        check(reference.equals(
                service.findById(productId).getReference()),
                "Rejected update modified the reference");

        product.setReference(reference);

        pass("T04 - Duplicate reference rejected");


        // T05: Reject invalid information
        expectBusiness(() ->
                service.createProduct(null, MAGASINIER));

        // Use a unique reference to isolate validation tests
        product.setReference("INVALID-" + token);

        product.setPrixHt(new BigDecimal("-10.000"));

        expectBusiness(() ->
                service.createProduct(product, MAGASINIER));

        product.setPrixHt(new BigDecimal("50.1234"));

        expectBusiness(() ->
                service.createProduct(product, MAGASINIER));

        product.setPrixHt(
                new BigDecimal("1000000000000000.000"));

        expectBusiness(() ->
                service.createProduct(product, MAGASINIER));

        product.setPrixHt(new BigDecimal("100.000"));

        product.setTauxTva(new BigDecimal("101.00"));

        expectBusiness(() ->
                service.createProduct(product, MAGASINIER));

        product.setTauxTva(new BigDecimal("-1.00"));

        expectBusiness(() ->
                service.createProduct(product, MAGASINIER));

        product.setTauxTva(new BigDecimal("19.123"));

        expectBusiness(() ->
                service.createProduct(product, MAGASINIER));

        product.setTauxTva(new BigDecimal("19.00"));

        product.setQuantiteStock(-10);

        expectBusiness(() ->
                service.createProduct(product, MAGASINIER));

        product.setQuantiteStock(100);

        product.setReference("");

        expectBusiness(() ->
                service.createProduct(product, MAGASINIER));

        product.setReference("A".repeat(31));

        expectBusiness(() ->
                service.createProduct(product, MAGASINIER));

        product.setReference("INVALID-" + token);
        product.setDesignation("");

        expectBusiness(() ->
                service.createProduct(product, MAGASINIER));

        product.setDesignation("A".repeat(151));

        expectBusiness(() ->
                service.createProduct(product, MAGASINIER));

        product.setReference(reference);
        product.setDesignation("ServiceTest-" + token);

        check(service.findAll().size() == initialCount + 1,
                "Invalid products were inserted");

        pass("T05 - Invalid inputs rejected");


        // T06: Update product information
        product.setReference(updatedReference);
        product.setDesignation("Updated-" + token);
        product.setPrixHt(new BigDecimal("120.500"));
        product.setTauxTva(new BigDecimal("20.00"));

        // These fields must not be modified by update
        product.setQuantiteStock(999);
        product.setActif(false);

        service.updateProduct(product, MAGASINIER);

        Produit updated = service.findById(productId);

        check(updatedReference.equals(
                updated.getReference()),
                "Reference was not updated");

        check(("Updated-" + token).equals(
                updated.getDesignation()),
                "Designation was not updated");

        checkMoney("120.500", updated.getPrixHt());
        checkMoney("20.00", updated.getTauxTva());

        check(containsProduct(
                service.search(updatedReference),
                productId),
                "Updated reference search failed");

        pass("T06 - Product update");


        // T07: Preserve stock and active state
        check(updated.getQuantiteStock() == 100,
                "Stock was modified by update");

        check(updated.isActif(),
                "Active state was modified by update");

        // Reject an invalid update
        product.setPrixHt(new BigDecimal("-5.000"));

        expectBusiness(() ->
                service.updateProduct(product, MAGASINIER));

        checkMoney("120.500",
                service.findById(productId).getPrixHt());

        product.setPrixHt(new BigDecimal("120.500"));

        pass("T07 - Stock and active state preserved");


        // T08: Positive and negative stock adjustments
        service.adjustStock(productId, 20, MAGASINIER);

        checkStock(service, productId, 120);

        service.adjustStock(productId, -30, MAGASINIER);

        checkStock(service, productId, 90);

        pass("T08 - Stock adjustment");

        System.out.println("Current stock: 90");


        // T09: Reject invalid stock adjustments
        expectBusiness(() ->
                service.adjustStock(
                        productId, -100, MAGASINIER));

        expectBusiness(() ->
                service.adjustStock(
                        productId, 0, MAGASINIER));

        expectBusiness(() ->
                service.adjustStock(
                        productId,
                        Integer.MAX_VALUE,
                        MAGASINIER));

        expectBusiness(() ->
                service.adjustStock(
                        productId, 10, COMMERCIAL));

        checkStock(service, productId, 90);

        // Zero stock is allowed
        service.adjustStock(productId, -90, MAGASINIER);

        checkStock(service, productId, 0);

        expectBusiness(() ->
                service.adjustStock(
                        productId, -1, MAGASINIER));

        checkStock(service, productId, 0);

        // Restore stock before deactivation
        service.adjustStock(productId, 90, MAGASINIER);

        checkStock(service, productId, 90);

        pass("T09 - Invalid stock adjustments rejected");


        // T10: Disable the temporary product
        service.disableProduct(productId, MAGASINIER);

        check(!service.findById(productId).isActif(),
                "Product is still active");

        check(containsProduct(
                service.findAll(), productId),
                "Inactive product disappeared");

        check(containsProduct(
                service.search(updatedReference),
                productId),
                "Inactive product missing from search");

        // Repeated deactivation must remain harmless
        service.disableProduct(productId, MAGASINIER);

        // Updating an inactive product must not reactivate it
        product.setActif(true);

        service.updateProduct(product, MAGASINIER);

        check(!service.findById(productId).isActif(),
                "Inactive product was reactivated");

        // Stock corrections remain allowed
        service.adjustStock(productId, 5, MAGASINIER);

        checkStock(service, productId, 95);

        service.adjustStock(productId, -5, MAGASINIER);

        checkStock(service, productId, 90);

        check(!service.findById(productId).isActif(),
                "Stock adjustment reactivated the product");

        pass("T10 - Product deactivation");


        // T11: Invalid or missing product IDs
        expectBusiness(() ->
                service.findById(-1));

        expectBusiness(() ->
                service.disableProduct(-1, MAGASINIER));

        expectBusiness(() ->
                service.disableProduct(
                        Integer.MAX_VALUE, MAGASINIER));

        expectBusiness(() ->
                service.adjustStock(
                        Integer.MAX_VALUE, 10, MAGASINIER));

        product.setIdProduit(Integer.MAX_VALUE);

        expectBusiness(() ->
                service.updateProduct(product, MAGASINIER));

        check(service.findById(Integer.MAX_VALUE) == null,
                "Unexpected product found");

        product.setIdProduit(productId);

        pass("T11 - Invalid and missing products");


        // T12: Verify final database state
        List<Produit> finalProducts = service.findAll();

        check(finalProducts.size() == initialCount + 1,
                "Unexpected product count");

        for (Produit original : originalProducts) {

            Produit current = service.findById(
                    original.getIdProduit());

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

            check(original.getQuantiteStock()
                    == current.getQuantiteStock(),
                    "Original stock modified");

            check(original.isActif() == current.isActif(),
                    "Original active state modified");
        }

        check(!service.findById(productId).isActif(),
                "Test product must remain inactive");

        checkStock(service, productId, 90);

        pass("T12 - Final state");

        System.out.println("--------------------------");
        System.out.println("Initial products: " + initialCount);
        System.out.println("Final products: " + finalProducts.size());
        System.out.println("Test product: INACTIVE");
        System.out.println("Final test stock: 90");

        System.out.println(
                "ALL 12 PRODUCT SERVICE TESTS PASSED");
    }


    // Check whether a product exists in a list
    private static boolean containsProduct(
            List<Produit> products, int productId) {

        for (Produit product : products) {

            if (product.getIdProduit() == productId) {
                return true;
            }
        }

        return false;
    }


    // Verify product stock
    private static void checkStock(
            ProduitService service,
            int productId, int expected) {

        Produit product = service.findById(productId);

        check(product != null,
                "Product not found");

        check(product.getQuantiteStock() == expected,
                "Expected stock: " + expected
                + ", Actual: " + product.getQuantiteStock());
    }


    // Verify monetary value and decimal scale
    private static void checkMoney(
            String expected, BigDecimal actual) {

        check(new BigDecimal(expected).equals(actual),
                "Expected: " + expected
                + ", Actual: " + actual);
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
