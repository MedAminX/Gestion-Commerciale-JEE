package tn.isg.gestioncommerciale.service;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import tn.isg.gestioncommerciale.dao.BonLivraisonDAO;
import tn.isg.gestioncommerciale.dao.CommandeDAO;
import tn.isg.gestioncommerciale.dao.ProduitDAO;
import tn.isg.gestioncommerciale.model.BonLivraison;
import tn.isg.gestioncommerciale.model.Commande;
import tn.isg.gestioncommerciale.model.LigneBL;
import tn.isg.gestioncommerciale.model.LigneCommande;
import tn.isg.gestioncommerciale.model.Role;
import tn.isg.gestioncommerciale.model.SessionUser;
import tn.isg.gestioncommerciale.model.StatutBL;
import tn.isg.gestioncommerciale.model.StatutCommande;
import tn.isg.gestioncommerciale.util.DatabaseConnection;

public class BonLivraisonService {

    private final CommandeDAO commandeDAO = new CommandeDAO();
    private final BonLivraisonDAO bonLivraisonDAO = new BonLivraisonDAO();
    private final ProduitDAO produitDAO = new ProduitDAO();

    public List<Commande> getDeliverableOrders() {
        try (Connection c = DatabaseConnection.getConnection()) {
            return commandeDAO.findDeliverableOrders(c);
        } catch (SQLException e) {
            throw new DataAccessException(
                    "Error while retrieving deliverable orders.", e);
        }
    }

    public List<BonLivraison> getAllDeliveries() {
        try (Connection c = DatabaseConnection.getConnection()) {
            return bonLivraisonDAO.findAll(c);
        } catch (SQLException e) {
            throw new DataAccessException(
                    "Error while retrieving delivery notes.", e);
        }
    }

    public BonLivraison getDeliveryById(int blId) {
        if (blId <= 0) {
            throw new BusinessException("Invalid delivery note identifier.");
        }
        try (Connection c = DatabaseConnection.getConnection()) {
            BonLivraison bl = bonLivraisonDAO.findById(c, blId);
            if (bl == null) {
                throw new BusinessException("Delivery note not found.");
            }
            return bl;
        } catch (SQLException e) {
            throw new DataAccessException(
                    "Error while loading delivery note details.", e);
        }
    }

    public Commande getOrderForDelivery(int orderId) {
        if (orderId <= 0) {
            throw new BusinessException("Invalid order identifier.");
        }
        try (Connection c = DatabaseConnection.getConnection()) {
            Commande order = commandeDAO.findById(c, orderId);
            if (order == null) {
                throw new BusinessException("Order not found.");
            }
            if (order.getStatut() != StatutCommande.VALIDEE
                    && order.getStatut() != StatutCommande.PARTIELLEMENT_LIVREE) {
                throw new BusinessException(
                        "Only validated or partially delivered orders can be delivered.");
            }
            return order;
        } catch (SQLException e) {
            throw new DataAccessException(
                    "Error while loading order details for delivery.", e);
        }
    }

    public Map<Integer, Integer> getDeliveredQuantitiesByOrderId(int orderId) {
        if (orderId <= 0) {
            throw new BusinessException("Invalid order identifier.");
        }
        try (Connection c = DatabaseConnection.getConnection()) {
            return bonLivraisonDAO.findDeliveredQuantitiesByOrderId(c, orderId);
        } catch (SQLException e) {
            throw new DataAccessException(
                    "Error while calculating delivered quantities.", e);
        }
    }

    /**
     * Create a draft delivery note (statut = BROUILLON) for a validated
     * or partially delivered order.
     */
    public int createDelivery(
            SessionUser actor,
            int orderId,
            LocalDate dateBl,
            Map<Integer, Integer> quantitiesByOrderLineId) {

        requireWarehouseRole(actor);

        if (orderId <= 0) {
            throw new BusinessException("Invalid order identifier.");
        }
        if (dateBl == null) {
            throw new BusinessException("Delivery date is required.");
        }
        if (quantitiesByOrderLineId == null || quantitiesByOrderLineId.isEmpty()) {
            throw new BusinessException("No delivery lines provided.");
        }

        try (Connection c = DatabaseConnection.getConnection()) {
            c.setAutoCommit(false);
            try {
                if (!commandeDAO.lockById(c, orderId)) {
                    throw new BusinessException("Order not found.");
                }

                Commande order = commandeDAO.findById(c, orderId);
                if (order == null) {
                    throw new BusinessException("Order not found.");
                }
                if (order.getStatut() != StatutCommande.VALIDEE
                        && order.getStatut() != StatutCommande.PARTIELLEMENT_LIVREE) {
                    throw new BusinessException(
                            "This order cannot be delivered in its current status.");
                }

                Map<Integer, LigneCommande> orderLinesMap = new HashMap<>();
                for (LigneCommande lc : order.getLignes()) {
                    orderLinesMap.put(lc.getIdLigne(), lc);
                }

                Map<Integer, Integer> alreadyDeliveredMap =
                        bonLivraisonDAO.findDeliveredQuantitiesByOrderId(c, orderId);

                List<LigneBL> validLines = new ArrayList<>();
                Set<Integer> seenLineIds = new HashSet<>();

                for (Map.Entry<Integer, Integer> entry : quantitiesByOrderLineId.entrySet()) {
                    int lineId = entry.getKey();
                    int qtyToDeliver = entry.getValue() == null ? 0 : entry.getValue();

                    if (!seenLineIds.add(lineId)) {
                        throw new BusinessException("Duplicate order line in delivery.");
                    }
                    if (qtyToDeliver < 0) {
                        throw new BusinessException(
                                "Delivered quantity cannot be negative.");
                    }
                    if (qtyToDeliver == 0) {
                        continue;
                    }

                    LigneCommande orderLine = orderLinesMap.get(lineId);
                    if (orderLine == null) {
                        throw new BusinessException(
                                "Order line does not belong to this order.");
                    }

                    int alreadyDelivered = alreadyDeliveredMap.getOrDefault(lineId, 0);
                    int remaining = orderLine.getQuantite() - alreadyDelivered;

                    if (qtyToDeliver > remaining) {
                        throw new BusinessException(
                                "Delivered quantity (" + qtyToDeliver
                                        + ") exceeds remaining quantity (" + remaining
                                        + ") for product "
                                        + orderLine.getProduit().getReference() + ".");
                    }

                    if (qtyToDeliver > orderLine.getProduit().getQuantiteStock()) {
                        throw new BusinessException(
                                "Insufficient stock ("
                                        + orderLine.getProduit().getQuantiteStock()
                                        + " available) for product "
                                        + orderLine.getProduit().getReference() + ".");
                    }

                    LigneBL blLine = new LigneBL();
                    blLine.setLigneCommande(orderLine);
                    blLine.setQuantiteLivree(qtyToDeliver);
                    validLines.add(blLine);
                }

                if (validLines.isEmpty()) {
                    throw new BusinessException(
                            "Please enter at least one positive quantity to deliver.");
                }

                long seq = bonLivraisonDAO.nextDeliverySequence(c);
                String numero = String.format("BL%010d", seq);

                BonLivraison bl = new BonLivraison();
                bl.setNumero(numero);
                bl.setDateBl(dateBl);
                bl.setStatut(StatutBL.BROUILLON);
                bl.setCommande(order);

                int blId = bonLivraisonDAO.insert(c, bl);
                for (LigneBL line : validLines) {
                    bonLivraisonDAO.insertLine(c, blId, line);
                }

                c.commit();
                return blId;

            } catch (Exception ex) {
                c.rollback();
                if (ex instanceof BusinessException be) {
                    throw be;
                }
                if (ex instanceof SQLException se) {
                    throw new DataAccessException(
                            "Database error while creating delivery note.", se);
                }
                throw ex;
            } finally {
                c.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new DataAccessException(
                    "Connection error while creating delivery note.", e);
        }
    }

    /**
     * Validate a draft delivery note in a single JDBC transaction:
     * 1. Lock parent order against concurrent validations
     * 2. Re-verify remaining quantities
     * 3. Update BL status to VALIDEE
     * 4. Decrement product stock
     * 5. Update order status (PARTIELLEMENT_LIVREE or LIVREE)
     */
    public void validateDelivery(SessionUser actor, int blId) {
        requireWarehouseRole(actor);

        if (blId <= 0) {
            throw new BusinessException("Invalid delivery note identifier.");
        }

        try (Connection c = DatabaseConnection.getConnection()) {
            c.setAutoCommit(false);
            try {
                BonLivraison bl = bonLivraisonDAO.findById(c, blId);
                if (bl == null) {
                    throw new BusinessException("Delivery note not found.");
                }
                if (bl.getStatut() != StatutBL.BROUILLON) {
                    throw new BusinessException(
                            "Only draft delivery notes can be validated.");
                }
                if (!bl.hasLines()) {
                    throw new BusinessException(
                            "Cannot validate an empty delivery note.");
                }

                int orderId = bl.getCommande().getIdCommande();
                if (!commandeDAO.lockById(c, orderId)) {
                    throw new BusinessException("Parent order not found.");
                }

                Commande order = commandeDAO.findById(c, orderId);
                if (order == null
                        || (order.getStatut() != StatutCommande.VALIDEE
                        && order.getStatut() != StatutCommande.PARTIELLEMENT_LIVREE)) {
                    throw new BusinessException(
                            "Parent order is not eligible for delivery.");
                }

                Map<Integer, Integer> alreadyDeliveredMap =
                        bonLivraisonDAO.findDeliveredQuantitiesByOrderId(c, orderId);

                for (LigneBL line : bl.getLignes()) {
                    LigneCommande lc = line.getLigneCommande();
                    int alreadyDelivered =
                            alreadyDeliveredMap.getOrDefault(lc.getIdLigne(), 0);
                    int remaining = lc.getQuantite() - alreadyDelivered;

                    if (line.getQuantiteLivree() > remaining) {
                        throw new BusinessException(
                                "Concurrent delivery conflict: quantity ("
                                        + line.getQuantiteLivree()
                                        + ") exceeds remaining (" + remaining
                                        + ") for product "
                                        + lc.getProduit().getReference() + ".");
                    }
                }

                if (bonLivraisonDAO.updateStatus(c, blId, StatutBL.VALIDEE) != 1) {
                    throw new BusinessException(
                            "Delivery note status could not be updated.");
                }

                for (LigneBL line : bl.getLignes()) {
                    int productId = line.getLigneCommande().getProduit().getIdProduit();
                    int qty = line.getQuantiteLivree();
                    if (produitDAO.decreaseStock(c, productId, qty) != 1) {
                        throw new BusinessException(
                                "Insufficient stock for product "
                                        + line.getLigneCommande().getProduit().getReference()
                                        + ".");
                    }
                }

                Map<Integer, Integer> updatedDeliveredMap =
                        bonLivraisonDAO.findDeliveredQuantitiesByOrderId(c, orderId);

                boolean completelyDelivered = true;
                for (LigneCommande lc : order.getLignes()) {
                    int totalDelivered =
                            updatedDeliveredMap.getOrDefault(lc.getIdLigne(), 0);
                    if (totalDelivered < lc.getQuantite()) {
                        completelyDelivered = false;
                        break;
                    }
                }

                StatutCommande nextOrderStatus = completelyDelivered
                        ? StatutCommande.LIVREE
                        : StatutCommande.PARTIELLEMENT_LIVREE;

                if (commandeDAO.updateStatus(c, orderId, nextOrderStatus) != 1) {
                    throw new BusinessException(
                            "Order delivery status update failed.");
                }

                c.commit();

            } catch (Exception ex) {
                c.rollback();
                if (ex instanceof BusinessException be) {
                    throw be;
                }
                if (ex instanceof SQLException se) {
                    throw new DataAccessException(
                            "Database error while validating delivery note.", se);
                }
                throw ex;
            } finally {
                c.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new DataAccessException(
                    "Connection error while validating delivery note.", e);
        }
    }

    /**
     * Cancel a draft delivery note (statut = BROUILLON -> ANNULEE).
     * Validated delivery notes cannot be cancelled or deleted.
     */
    public void cancelDelivery(SessionUser actor, int blId) {
        requireWarehouseRole(actor);

        if (blId <= 0) {
            throw new BusinessException("Invalid delivery note identifier.");
        }

        try (Connection c = DatabaseConnection.getConnection()) {
            c.setAutoCommit(false);
            try {
                BonLivraison bl = bonLivraisonDAO.findById(c, blId);
                if (bl == null) {
                    throw new BusinessException("Delivery note not found.");
                }
                if (bl.getStatut() != StatutBL.BROUILLON) {
                    throw new BusinessException(
                            "Only draft delivery notes can be cancelled.");
                }
                if (bonLivraisonDAO.updateStatus(c, blId, StatutBL.ANNULEE) != 1) {
                    throw new BusinessException(
                            "Delivery note cancellation failed.");
                }
                c.commit();
            } catch (Exception ex) {
                c.rollback();
                if (ex instanceof BusinessException be) {
                    throw be;
                }
                if (ex instanceof SQLException se) {
                    throw new DataAccessException(
                            "Database error while cancelling delivery note.", se);
                }
                throw ex;
            } finally {
                c.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new DataAccessException(
                    "Connection error while cancelling delivery note.", e);
        }
    }

    private void requireWarehouseRole(SessionUser actor) {
        if (actor == null || actor.getRole() != Role.MAGASINIER) {
            throw new BusinessException(
                    "Only a warehouse manager (MAGASINIER) can perform this operation.");
        }
    }
}