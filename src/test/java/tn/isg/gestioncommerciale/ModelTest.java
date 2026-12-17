
package tn.isg.gestioncommerciale;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;

import tn.isg.gestioncommerciale.model.*;
import tn.isg.gestioncommerciale.util.MoneyUtils;

public class ModelTest {

    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) {

        runTest("T01 - Utilisateur", ModelTest::testUtilisateur);
        runTest("T02 - SessionUser", ModelTest::testSessionUser);
        runTest("T03 - Client", ModelTest::testClient);
        runTest("T04 - Enums", ModelTest::testEnums);
        runTest("T05 - MoneyUtils", ModelTest::testMoneyUtils);
        runTest("T06 - Produit", ModelTest::testProduit);
        runTest("T07 - Order line", ModelTest::testLigneCommande);
        runTest("T08 - Historical price and tax", ModelTest::testHistoricalPrice);
        runTest("T09 - Empty order", ModelTest::testEmptyOrder);
        runTest("T10 - Order associations and totals", ModelTest::testCommande);
        runTest("T11 - Add and remove lines", ModelTest::testOrderLines);
        runTest("T12 - VAT rounding per line", ModelTest::testRounding);

        System.out.println("--------------------------");
        System.out.println("Total tests: " + (passed + failed));
        System.out.println("Passed: " + passed);
        System.out.println("Failed: " + failed);

        if (failed == 0) {
            System.out.println("ALL TESTS PASSED");
        } else {
            System.out.println("SOME TESTS FAILED");
            System.exit(1);
        }
    }

    // Test 01: User JavaBean
    private static void testUtilisateur() {

        Utilisateur user = new Utilisateur();

        check(user.isActif(), "Default active state");

        user.setIdUtilisateur(2);
        user.setNom("Ali");
        user.setPrenom("Mohamed");
        user.setEmail("commercial@example.invalid");
        user.setPasswordHash("TEST_ONLY");
        user.setRole(Role.COMMERCIAL);
        user.setActif(false);

        check(user.getIdUtilisateur() == 2, "User ID");
        check("Ali".equals(user.getNom()), "Last name");
        check("Mohamed".equals(user.getPrenom()), "First name");
        check("commercial@example.invalid".equals(
                user.getEmail()), "Email");
        check("TEST_ONLY".equals(
                user.getPasswordHash()), "Password hash property");
        check(user.getRole() == Role.COMMERCIAL, "Role");
        check(!user.isActif(), "Inactive user");
    }

    // Test 02: Session identity
    private static void testSessionUser() {

        SessionUser user = new SessionUser(
                2, "Ali", "Mohamed",
                "commercial@example.invalid",
                Role.COMMERCIAL);

        check(user.getIdUtilisateur() == 2, "Session user ID");
        check("Ali".equals(user.getNom()), "Session last name");
        check("Mohamed".equals(user.getPrenom()), "Session first name");
        check("commercial@example.invalid".equals(
                user.getEmail()), "Session email");
        check(user.getRole() == Role.COMMERCIAL, "Session role");
    }

    // Test 03: Client JavaBean
    private static void testClient() {

        Client client = new Client();

        check(client.isActif(), "Default active state");

        client.setIdClient(1);
        client.setRaisonSociale("Societe Alpha");
        client.setAdresse("Tunis");
        client.setTelephone("00000001");
        client.setEmail("alpha@example.invalid");
        client.setIdentifiantFiscal("TEST-ALPHA");
        client.setActif(false);

        check(client.getIdClient() == 1, "Client ID");
        check("Societe Alpha".equals(
                client.getRaisonSociale()), "Client name");
        check("Tunis".equals(client.getAdresse()), "Address");
        check("00000001".equals(client.getTelephone()), "Phone");
        check("alpha@example.invalid".equals(
                client.getEmail()), "Email");
        check("TEST-ALPHA".equals(
                client.getIdentifiantFiscal()), "Fiscal ID");
        check(!client.isActif(), "Inactive client");
    }

    // Test 04: Enum values
    private static void testEnums() {

        check(Arrays.equals(Role.values(), new Role[]{
            Role.ADMINISTRATEUR,
            Role.COMMERCIAL,
            Role.MAGASINIER,
            Role.COMPTABLE
        }), "Role values");

        check(Arrays.equals(StatutCommande.values(),
                new StatutCommande[]{
            StatutCommande.BROUILLON,
            StatutCommande.VALIDEE,
            StatutCommande.PARTIELLEMENT_LIVREE,
            StatutCommande.LIVREE,
            StatutCommande.ANNULEE
        }), "Order status values");

        check(Arrays.equals(StatutBL.values(), new StatutBL[]{
            StatutBL.BROUILLON,
            StatutBL.VALIDEE,
            StatutBL.ANNULEE
        }), "Delivery status values");

        check(Arrays.equals(StatutFacture.values(),
                new StatutFacture[]{
            StatutFacture.NON_REGLEE,
            StatutFacture.PARTIELLEMENT_REGLEE,
            StatutFacture.REGLEE
        }), "Invoice status values");

        check(Arrays.equals(ModeReglement.values(),
                new ModeReglement[]{
            ModeReglement.ESPECES,
            ModeReglement.VIREMENT,
            ModeReglement.CHEQUE,
            ModeReglement.AUTRE
        }), "Payment method values");

        check(Role.valueOf("COMMERCIAL") == Role.COMMERCIAL,
                "Enum conversion");
    }

    // Test 05: Monetary calculations
    private static void testMoneyUtils() {

        BigDecimal ht = MoneyUtils.calculateHt(
                2, new BigDecimal("50.000"));

        BigDecimal tva = MoneyUtils.calculateTva(
                ht, new BigDecimal("19.00"));

        BigDecimal ttc = MoneyUtils.calculateTtc(ht, tva);

        checkMoney("100.000", ht);
        checkMoney("19.000", tva);
        checkMoney("119.000", ttc);

        checkMoney("1.924", MoneyUtils.calculateTva(
                new BigDecimal("10.125"),
                new BigDecimal("19.00")));

        checkMoney("0.000", MoneyUtils.calculateTva(
                ht, BigDecimal.ZERO));
    }

    // Test 06: Product availability and price
    private static void testProduit() {

        Produit produit = createProduct(
                "Clavier", "50.000", 100);

        check(produit.isAvailable(), "Available product");
        checkMoney("59.500", produit.calculatePriceTtc());

        produit.setQuantiteStock(0);
        check(!produit.isAvailable(), "Out of stock");

        produit.setQuantiteStock(100);
        produit.setActif(false);
        check(!produit.isAvailable(), "Inactive product");
    }

    // Test 07: Order line calculations
    private static void testLigneCommande() {

        Produit produit = createProduct(
                "Clavier", "50.000", 100);

        LigneCommande ligne = createLine(produit, 10);

        check(ligne.getProduit() == produit, "Product association");
        checkMoney("500.000", ligne.calculateTotalHt());
        checkMoney("95.000", ligne.calculateTotalTva());
        checkMoney("595.000", ligne.calculateTotalTtc());

        check(produit.getQuantiteStock() == 100,
                "Stock must remain unchanged");
    }

    // Test 08: Historical price and tax
    private static void testHistoricalPrice() {

        Produit produit = createProduct(
                "Clavier", "50.000", 100);

        LigneCommande ligne = createLine(produit, 10);

        // Change current catalog values
        produit.setPrixHt(new BigDecimal("60.000"));
        produit.setTauxTva(new BigDecimal("20.00"));

        // Historical values must remain unchanged
        checkMoney("50.000", ligne.getPrixUnitaireHt());

        check(ligne.getTauxTva().compareTo(
                new BigDecimal("19.00")) == 0,
                "Historical tax rate");

        checkMoney("500.000", ligne.calculateTotalHt());
        checkMoney("95.000", ligne.calculateTotalTva());
        checkMoney("595.000", ligne.calculateTotalTtc());
    }

    // Test 09: Empty order
    private static void testEmptyOrder() {

        Commande commande = new Commande();

        check(commande.getStatut() == StatutCommande.BROUILLON,
                "Default order status");

        check(!commande.hasLines(), "Empty order");

        checkMoney("0.000", commande.calculateTotalHt());
        checkMoney("0.000", commande.calculateTotalTva());
        checkMoney("0.000", commande.calculateTotalTtc());
    }

    // Test 10: Order associations and totals
    private static void testCommande() {

        Commande commande = createOrder();

        check(commande.getClient().getIdClient() == 1,
                "Client association");

        check(commande.getUtilisateur().getIdUtilisateur() == 2,
                "User association");

        check(LocalDate.of(2026, 12, 4).equals(
                commande.getDateCommande()), "Order date");

        check(commande.getLignes().size() == 2, "Two lines");
        check(commande.hasLines(), "Non-empty order");

        checkMoney("650.000", commande.calculateTotalHt());
        checkMoney("123.500", commande.calculateTotalTva());
        checkMoney("773.500", commande.calculateTotalTtc());
    }

    // Test 11: Add and remove order lines
    private static void testOrderLines() {

        Commande commande = createOrder();

        LigneCommande firstLine = commande.getLignes().get(0);

        commande.removeLine(firstLine);

        check(commande.getLignes().size() == 1, "Remove line");
        checkMoney("150.000", commande.calculateTotalHt());
        checkMoney("28.500", commande.calculateTotalTva());
        checkMoney("178.500", commande.calculateTotalTtc());

        commande.addLine(firstLine);

        check(commande.getLignes().size() == 2, "Add line");
        checkMoney("773.500", commande.calculateTotalTtc());
    }

    // Test 12: Round VAT separately for each line
    private static void testRounding() {

        Commande commande = new Commande();

        Produit product1 = createProduct("Test A", "0.003", 10);
        Produit product2 = createProduct("Test B", "0.003", 10);

        commande.addLine(createLine(product1, 1));
        commande.addLine(createLine(product2, 1));

        checkMoney("0.006", commande.calculateTotalHt());
        checkMoney("0.002", commande.calculateTotalTva());
        checkMoney("0.008", commande.calculateTotalTtc());
    }

    // Create a sample product
    private static Produit createProduct(
            String name, String price, int stock) {

        Produit produit = new Produit();

        produit.setDesignation(name);
        produit.setPrixHt(new BigDecimal(price));
        produit.setTauxTva(new BigDecimal("19.00"));
        produit.setQuantiteStock(stock);
        produit.setActif(true);

        return produit;
    }

    // Create a sample order line
    private static LigneCommande createLine(
            Produit produit, int quantity) {

        LigneCommande ligne = new LigneCommande();

        ligne.setProduit(produit);
        ligne.setQuantite(quantity);
        ligne.setPrixUnitaireHt(produit.getPrixHt());
        ligne.setTauxTva(produit.getTauxTva());

        return ligne;
    }

    // Create a sample order with two lines
    private static Commande createOrder() {

        Client client = new Client();
        client.setIdClient(1);
        client.setRaisonSociale("Societe Alpha");

        Utilisateur user = new Utilisateur();
        user.setIdUtilisateur(2);
        user.setRole(Role.COMMERCIAL);

        Produit clavier = createProduct(
                "Clavier", "50.000", 100);

        Produit souris = createProduct(
                "Souris", "30.000", 80);

        Commande commande = new Commande();

        commande.setClient(client);
        commande.setUtilisateur(user);
        commande.setDateCommande(LocalDate.of(2026, 12, 4));

        commande.addLine(createLine(clavier, 10));
        commande.addLine(createLine(souris, 5));

        return commande;
    }

    // Check a boolean condition
    private static void check(
            boolean condition, String message) {

        if (!condition) {
            throw new AssertionError(message);
        }
    }

    // Check an exact monetary value and scale
    private static void checkMoney(
            String expected, BigDecimal actual) {

        BigDecimal expectedValue = new BigDecimal(expected);

        if (!expectedValue.equals(actual)) {
            throw new AssertionError(
                    "Expected: " + expected
                    + ", Actual: " + actual);
        }
    }

    // Execute one test and record its result
    private static void runTest(
            String name, Runnable test) {

        try {
            test.run();
            passed++;
            System.out.println("[PASS] " + name);

        } catch (AssertionError | RuntimeException e) {
            failed++;
            System.out.println("[FAIL] " + name);
            System.out.println("Reason: " + e.getMessage());
        }
    }
}
