/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */

package tn.isg.gestioncommerciale.service;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import tn.isg.gestioncommerciale.dao.*;
import tn.isg.gestioncommerciale.model.*;
import tn.isg.gestioncommerciale.util.DatabaseConnection;

public class CommandeService {

    private final CommandeDAO commandeDAO =
            new CommandeDAO();

    private final ClientDAO clientDAO =
            new ClientDAO();

    private final ProduitDAO produitDAO =
            new ProduitDAO();

    private final UtilisateurDAO utilisateurDAO =
            new UtilisateurDAO();

    private static final BigDecimal MAX_AMOUNT =
            new BigDecimal("999999999999999.999");


    // Create a new draft order
    public int createOrder(Commande order, int actorId) {

        return withCommercial(actorId, (c, actor) -> {

            Commande validated =
                    validateHeader(c, order);

            // The creator comes from the authenticated session
            validated.setUtilisateur(actor);

            validated.setStatut(
                    StatutCommande.BROUILLON);

            validated.setLignes(prepareLines(
                    c, order.getLignes(), List.of()));

            validateTotals(validated);

            // Generate the commercial order number
            long sequence =
                    commandeDAO.nextOrderSequence(c);

            validated.setNumero(String.format(
                    Locale.ROOT, "CMD%010d", sequence));

            // Insert the order header
            int orderId =
                    commandeDAO.insert(c, validated);

            // Insert all order lines
            for (LigneCommande line :
                    validated.getLignes()) {

                commandeDAO.insertLine(
                        c, orderId, line);
            }

            return orderId;
        });
    }


    // Update an existing draft order
    public void updateDraftOrder(
            Commande order, int actorId) {

        withCommercial(actorId, (c, actor) -> {

            if (order == null) {

                throw new BusinessException(
                        "Order information is required.");
            }

            Commande existing = requireLockedOrder(
                    c, order.getIdCommande());

            requireEditableDraft(c, existing);

            Commande validated =
                    validateHeader(c, order);

            validated.setIdCommande(
                    existing.getIdCommande());

            validated.setNumero(existing.getNumero());

            validated.setUtilisateur(
                    existing.getUtilisateur());

            validated.setStatut(
                    StatutCommande.BROUILLON);

            // Preserve historical values for existing lines
            validated.setLignes(prepareLines(
                    c,
                    order.getLignes(),
                    existing.getLignes()));

            validateTotals(validated);

            // Update the order header
            if (commandeDAO.update(c, validated) != 1) {

                throw new BusinessException(
                        "Order update failed.");
            }

            // Replace the previous draft lines
            int deleted =
                    commandeDAO.deleteLinesByOrderId(
                            c, existing.getIdCommande());

            if (deleted != existing.getLignes().size()) {

                throw new BusinessException(
                        "Order line replacement failed.");
            }

            for (LigneCommande line :
                    validated.getLignes()) {

                commandeDAO.insertLine(
                        c, existing.getIdCommande(), line);
            }

            return null;
        });
    }


    // Find an order by ID
    public Commande findById(int orderId) {

        requirePositiveId(orderId, "Order");

        return withConnection(c ->
                commandeDAO.findById(c, orderId));
    }


    // Retrieve all orders
    public List<Commande> findAll() {

        return withConnection(c ->
                commandeDAO.findAll(c));
    }


    // Retrieve a client's order history
    public List<Commande> findByClientId(int clientId) {

        requirePositiveId(clientId, "Client");

        return withConnection(c ->
                commandeDAO.findByClientId(c, clientId));
    }


    // Retrieve orders with remaining delivery quantities
    public List<Commande> findDeliverableOrders() {

        return withConnection(c ->
                commandeDAO.findDeliverableOrders(c));
    }


    // Search orders using optional filters
    public List<Commande> search(
            Integer clientId,
            LocalDate startDate,
            LocalDate endDate,
            StatutCommande status) {

        if (clientId != null) {

            requirePositiveId(clientId, "Client");
        }

        if (startDate != null) {
            validateDate(startDate);
        }

        if (endDate != null) {
            validateDate(endDate);
        }

        if (startDate != null && endDate != null
                && startDate.isAfter(endDate)) {

            throw new BusinessException(
                    "Invalid date range.");
        }

        return withConnection(c ->
                commandeDAO.search(
                        c, clientId, startDate,
                        endDate, status));
    }


    // Validate a draft order
    public void validateOrder(int orderId, int actorId) {

        withCommercial(actorId, (c, actor) -> {

            Commande order =
                    requireLockedOrder(c, orderId);

            requireEditableDraft(c, order);

            // Check that the client is still active
            requireActiveClient(
                    c, order.getClient().getIdClient());

            if (!order.hasLines()) {

                throw new BusinessException(
                        "An order must contain at least one line.");
            }

            // Check all products and quantities again
            // Existing historical prices are preserved
            prepareLines(
                    c, order.getLignes(),
                    order.getLignes());

            validateTotals(order);

            // Do not decrease or reserve stock
            if (commandeDAO.updateStatus(
                    c, orderId,
                    StatutCommande.VALIDEE) != 1) {

                throw new BusinessException(
                        "Order validation failed.");
            }

            return null;
        });
    }


    // Cancel an order
    public void cancelOrder(int orderId, int actorId) {

        withCommercial(actorId, (c, actor) -> {

            Commande order =
                    requireLockedOrder(c, orderId);

            StatutCommande status = order.getStatut();

            if (status != StatutCommande.BROUILLON
                    && status != StatutCommande.VALIDEE) {

                throw new BusinessException(
                        "This order cannot be cancelled.");
            }

            // The DAO rejects orders with validated deliveries
            if (commandeDAO.updateStatus(
                    c, orderId,
                    StatutCommande.ANNULEE) != 1) {

                throw new BusinessException(
                        "Order cancellation refused.");
            }

            // Cancel associated draft deliveries
            // within the same transaction
            commandeDAO.cancelDraftDeliveries(
                    c, orderId);

            return null;
        });
    }


    // Validate the order header
    private Commande validateHeader(
            Connection c, Commande order)
            throws SQLException {

        if (order == null) {

            throw new BusinessException(
                    "Order information is required.");
        }

        validateDate(order.getDateCommande());

        if (order.getClient() == null) {

            throw new BusinessException(
                    "A client is required.");
        }

        Client client = requireActiveClient(
                c, order.getClient().getIdClient());

        Commande validated = new Commande();

        validated.setDateCommande(
                order.getDateCommande());

        validated.setClient(client);

        return validated;
    }


    // Validate lines and determine historical prices
    private List<LigneCommande> prepareLines(
            Connection c,
            List<LigneCommande> requestedLines,
            List<LigneCommande> previousLines)
            throws SQLException {

        if (requestedLines == null) {

            throw new BusinessException(
                    "Order lines are required.");
        }

        Map<Integer, LigneCommande> historical =
                new HashMap<>();

        for (LigneCommande oldLine : previousLines) {

            historical.put(
                    oldLine.getIdLigne(), oldLine);
        }

        Set<Integer> productIds = new TreeSet<>();

        // Validate basic input
        for (LigneCommande line : requestedLines) {

            if (line == null
                    || line.getProduit() == null) {

                throw new BusinessException(
                        "A product is required.");
            }

            requirePositiveId(
                    line.getProduit().getIdProduit(),
                    "Product");

            if (line.getQuantite() <= 0) {

                throw new BusinessException(
                        "Quantity must be positive.");
            }

            productIds.add(
                    line.getProduit().getIdProduit());
        }

        // Read products in a stable ID order
        Map<Integer, Produit> products =
                new HashMap<>();

        for (int productId : productIds) {

            products.put(productId,
                    requireActiveProduct(c, productId));
        }

        Set<Integer> usedLineIds = new HashSet<>();

        List<LigneCommande> validatedLines =
                new ArrayList<>();

        for (LigneCommande requested : requestedLines) {

            int productId =
                    requested.getProduit().getIdProduit();

            int lineId = requested.getIdLigne();

            Produit product = products.get(productId);

            LigneCommande validated =
                    new LigneCommande();

            validated.setProduit(product);

            validated.setQuantite(
                    requested.getQuantite());

            if (lineId == 0) {

                // New line: use current catalog values
                validated.setPrixUnitaireHt(
                        product.getPrixHt());

                validated.setTauxTva(
                        product.getTauxTva());

            } else {

                // Existing line: verify its identity
                LigneCommande oldLine =
                        historical.get(lineId);

                if (oldLine == null
                        || !usedLineIds.add(lineId)) {

                    throw new BusinessException(
                            "Invalid or duplicate order line.");
                }

                if (oldLine.getProduit().getIdProduit()
                        != productId) {

                    throw new BusinessException(
                            "Use a new line to change the product.");
                }

                // Preserve historical price and VAT
                validated.setPrixUnitaireHt(
                        oldLine.getPrixUnitaireHt());

                validated.setTauxTva(
                        oldLine.getTauxTva());
            }

            validatedLines.add(validated);
        }

        return validatedLines;
    }


    // Verify that a client exists and is active
    private Client requireActiveClient(
            Connection c, int clientId)
            throws SQLException {

        requirePositiveId(clientId, "Client");

        Client client =
                clientDAO.findById(c, clientId);

        if (client == null || !client.isActif()) {

            throw new BusinessException(
                    "Client not found or inactive.");
        }

        return client;
    }


    // Verify that a product exists and is active
    private Produit requireActiveProduct(
            Connection c, int productId)
            throws SQLException {

        requirePositiveId(productId, "Product");

        Produit product =
                produitDAO.findById(c, productId);

        if (product == null || !product.isActif()) {

            throw new BusinessException(
                    "Product not found or inactive.");
        }

        return product;
    }


    // Lock an order before modifying it
    private Commande requireLockedOrder(
            Connection c, int orderId)
            throws SQLException {

        requirePositiveId(orderId, "Order");

        if (!commandeDAO.lockById(c, orderId)) {

            throw new BusinessException(
                    "Order not found.");
        }

        Commande order =
                commandeDAO.findById(c, orderId);

        if (order == null) {

            throw new BusinessException(
                    "Order not found.");
        }

        return order;
    }


    // Check whether a draft can be modified
    private void requireEditableDraft(
            Connection c, Commande order)
            throws SQLException {

        if (order.getStatut()
                != StatutCommande.BROUILLON) {

            throw new BusinessException(
                    "Only draft orders can be modified.");
        }

        if (commandeDAO.hasDeliveries(
                c, order.getIdCommande())) {

            throw new BusinessException(
                    "Order already has delivery documents.");
        }
    }


    // Verify the monetary limits
    private void validateTotals(Commande order) {

        if (order.calculateTotalHt()
                    .compareTo(MAX_AMOUNT) > 0

                || order.calculateTotalTva()
                    .compareTo(MAX_AMOUNT) > 0

                || order.calculateTotalTtc()
                    .compareTo(MAX_AMOUNT) > 0) {

            throw new BusinessException(
                    "Order totals exceed allowed limits.");
        }
    }


    // Validate a database identifier
    private void requirePositiveId(
            int id, String field) {

        if (id <= 0) {

            throw new BusinessException(
                    "Invalid " + field + " ID.");
        }
    }


    // Validate the SQL Server DATE range
    private void validateDate(LocalDate date) {

        if (date == null
                || date.getYear() < 1
                || date.getYear() > 9999) {

            throw new BusinessException(
                    "Invalid date.");
        }
    }


    // Verify commercial permissions
    private Utilisateur requireCommercial(
            Connection c, int actorId)
            throws SQLException {

        Utilisateur actor =
                utilisateurDAO.findById(c, actorId);

        if (actor == null
                || !actor.isActif()
                || actor.getRole() != Role.COMMERCIAL) {

            throw new BusinessException(
                    "Access denied. Commercial required.");
        }

        return actor;
    }


    // Shared read operation
    @FunctionalInterface
    private interface ReadAction<T> {

        T execute(Connection c) throws SQLException;
    }


    // Shared authorized write operation
    @FunctionalInterface
    private interface WriteAction<T> {

        T execute(Connection c, Utilisateur actor)
                throws SQLException;
    }


    // Execute a read operation
    private <T> T withConnection(
            ReadAction<T> action) {

        try (Connection c =
                DatabaseConnection.getConnection()) {

            return action.execute(c);

        } catch (SQLException e) {

            throw new DataAccessException(
                    "Order retrieval failed.", e);
        }
    }


    // Execute an authorized transaction
    private <T> T withCommercial(
            int actorId, WriteAction<T> action) {

        try (Connection c =
                DatabaseConnection.getConnection()) {

            c.setTransactionIsolation(
                    Connection.TRANSACTION_SERIALIZABLE);

            c.setAutoCommit(false);

            try {

                Utilisateur actor =
                        requireCommercial(c, actorId);

                T result = action.execute(c, actor);

                c.commit();

                return result;

            } catch (SQLException | RuntimeException e) {

                try {

                    c.rollback();

                } catch (SQLException rollbackError) {

                    e.addSuppressed(rollbackError);
                }

                throw e;
            }

        } catch (SQLException e) {

            throw new DataAccessException(
                    "Order management operation failed.", e);
        }
    }
}

