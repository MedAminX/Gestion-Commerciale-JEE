package tn.isg.gestioncommerciale.service;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import tn.isg.gestioncommerciale.dao.BonLivraisonDAO;
import tn.isg.gestioncommerciale.dao.FactureDAO;
import tn.isg.gestioncommerciale.model.BonLivraison;
import tn.isg.gestioncommerciale.model.Facture;
import tn.isg.gestioncommerciale.model.LigneBL;
import tn.isg.gestioncommerciale.model.LigneCommande;
import tn.isg.gestioncommerciale.model.LigneFacture;
import tn.isg.gestioncommerciale.model.Role;
import tn.isg.gestioncommerciale.model.SessionUser;
import tn.isg.gestioncommerciale.model.StatutBL;
import tn.isg.gestioncommerciale.model.StatutFacture;
import tn.isg.gestioncommerciale.util.DatabaseConnection;
import tn.isg.gestioncommerciale.util.MoneyUtils;

public class FactureService {

    private final FactureDAO factureDAO = new FactureDAO();
    private final BonLivraisonDAO bonLivraisonDAO = new BonLivraisonDAO();

    public List<Facture> getAllInvoices() {
        try (Connection c = DatabaseConnection.getConnection()) {
            return factureDAO.findAll(c);
        } catch (SQLException e) {
            throw new DataAccessException("Error while retrieving invoices.", e);
        }
    }

    public List<Facture> searchInvoices(
            String numero, Integer clientId, StatutFacture status) {
        try (Connection c = DatabaseConnection.getConnection()) {
            return factureDAO.search(c, numero, clientId, status);
        } catch (SQLException e) {
            throw new DataAccessException("Error while searching invoices.", e);
        }
    }

    public Facture getInvoiceById(int factureId) {
        if (factureId <= 0) {
            throw new BusinessException("Invalid invoice identifier.");
        }
        try (Connection c = DatabaseConnection.getConnection()) {
            Facture facture = factureDAO.findById(c, factureId);
            if (facture == null) {
                throw new BusinessException("Invoice not found.");
            }
            return facture;
        } catch (SQLException e) {
            throw new DataAccessException(
                    "Error while loading invoice details.", e);
        }
    }

    public List<BonLivraison> getUninvoicedValidatedDeliveries() {
        try (Connection c = DatabaseConnection.getConnection()) {
            return bonLivraisonDAO.findUninvoicedValidatedDeliveries(c);
        } catch (SQLException e) {
            throw new DataAccessException(
                    "Error while retrieving uninvoiced deliveries.", e);
        }
    }

    public BonLivraison getDeliveryForInvoicing(int blId) {
        if (blId <= 0) {
            throw new BusinessException("Invalid delivery note identifier.");
        }
        try (Connection c = DatabaseConnection.getConnection()) {
            BonLivraison bl = bonLivraisonDAO.findById(c, blId);
            if (bl == null) {
                throw new BusinessException("Delivery note not found.");
            }
            if (bl.getStatut() != StatutBL.VALIDEE) {
                throw new BusinessException(
                        "Only validated delivery notes can be invoiced.");
            }
            if (bl.isFacturee() || factureDAO.isDeliveryAlreadyInvoiced(c, blId)) {
                throw new BusinessException(
                        "This delivery note has already been invoiced.");
            }
            if (!bl.hasLines()) {
                throw new BusinessException(
                        "Cannot invoice an empty delivery note.");
            }
            return bl;
        } catch (SQLException e) {
            throw new DataAccessException(
                    "Error while loading delivery note for invoicing.", e);
        }
    }

    /**
     * Create a single complete invoice from one validated delivery note
     * in a single JDBC transaction, preventing duplicate invoicing even
     * under concurrent requests.
     */
    public int createInvoiceFromDelivery(
            SessionUser actor, int blId, LocalDate dateFacture) {

        requireAccountantRole(actor);

        if (blId <= 0) {
            throw new BusinessException("Invalid delivery note identifier.");
        }
        if (dateFacture == null) {
            throw new BusinessException("Invoice date is required.");
        }

        try (Connection c = DatabaseConnection.getConnection()) {
            c.setAutoCommit(false);
            try {
                // Lock BL row to serialize concurrent invoice attempts on the same BL
                if (!factureDAO.lockDeliveryForInvoicing(c, blId)) {
                    throw new BusinessException("Delivery note not found.");
                }

                BonLivraison bl = bonLivraisonDAO.findById(c, blId);
                if (bl == null) {
                    throw new BusinessException("Delivery note not found.");
                }
                if (bl.getStatut() != StatutBL.VALIDEE) {
                    throw new BusinessException(
                            "Only validated delivery notes can be invoiced.");
                }
                if (factureDAO.isDeliveryAlreadyInvoiced(c, blId)) {
                    throw new BusinessException(
                            "Double invoicing refused: this delivery note is already invoiced.");
                }
                if (!bl.hasLines()) {
                    throw new BusinessException(
                            "Cannot generate an invoice without lines.");
                }

                BigDecimal totalHt = BigDecimal.ZERO.setScale(3);
                BigDecimal totalTva = BigDecimal.ZERO.setScale(3);
                List<LigneFacture> invoiceLines = new ArrayList<>();

                for (LigneBL blLine : bl.getLignes()) {
                    int qtyDelivered = blLine.getQuantiteLivree();
                    if (qtyDelivered <= 0) {
                        throw new BusinessException(
                                "Cannot invoice a zero or negative quantity.");
                    }

                    LigneCommande orderLine = blLine.getLigneCommande();
                    BigDecimal historicalPriceHt = orderLine.getPrixUnitaireHt();
                    BigDecimal historicalTvaRate = orderLine.getTauxTva();

                    BigDecimal lineHt = MoneyUtils.calculateHt(
                            qtyDelivered, historicalPriceHt);
                    BigDecimal lineTva = MoneyUtils.calculateTva(
                            lineHt, historicalTvaRate);

                    totalHt = totalHt.add(lineHt);
                    totalTva = totalTva.add(lineTva);

                    LigneFacture invLine = new LigneFacture();
                    invLine.setLigneBl(blLine);
                    invLine.setQuantiteFacturee(qtyDelivered);
                    invLine.setPrixUnitaireHt(historicalPriceHt);
                    invLine.setTauxTva(historicalTvaRate);
                    invoiceLines.add(invLine);
                }

                BigDecimal totalTtc = MoneyUtils.calculateTtc(totalHt, totalTva);

                // Contract rule: a zero-TTC invoice is immediately REGLEE
                StatutFacture initialStatus =
                        totalTtc.compareTo(BigDecimal.ZERO) == 0
                                ? StatutFacture.REGLEE
                                : StatutFacture.NON_REGLEE;

                long seq = factureDAO.nextInvoiceSequence(c);
                String numero = String.format("FAC%010d", seq);

                Facture facture = new Facture();
                facture.setNumero(numero);
                facture.setDateFacture(dateFacture);
                facture.setMontantHt(totalHt);
                facture.setMontantTva(totalTva);
                facture.setMontantTtc(totalTtc);
                facture.setStatut(initialStatus);

                int factureId = factureDAO.insert(c, facture);
                for (LigneFacture invLine : invoiceLines) {
                    factureDAO.insertLine(c, factureId, invLine);
                }

                c.commit();
                return factureId;

            } catch (Exception ex) {
                c.rollback();
                if (ex instanceof BusinessException be) {
                    throw be;
                }
                if (ex instanceof SQLException se) {
                    // SQL Server unique constraint violation (2627 or 2601)
                    if (se.getErrorCode() == 2627
                            || se.getErrorCode() == 2601
                            || "23000".equals(se.getSQLState())) {
                        throw new BusinessException(
                                "Double invoicing refused: delivery line already invoiced.");
                    }
                    throw new DataAccessException(
                            "Database error while creating invoice.", se);
                }
                throw ex;
            } finally {
                c.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new DataAccessException(
                    "Connection error while creating invoice.", e);
        }
    }

    private void requireAccountantRole(SessionUser actor) {
        if (actor == null || actor.getRole() != Role.COMPTABLE) {
            throw new BusinessException(
                    "Only an accountant (COMPTABLE) can create invoices.");
        }
    }
}