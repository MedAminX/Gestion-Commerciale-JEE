package tn.isg.gestioncommerciale.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

import tn.isg.gestioncommerciale.dao.FactureDAO;
import tn.isg.gestioncommerciale.dao.ReglementDAO;
import tn.isg.gestioncommerciale.model.Facture;
import tn.isg.gestioncommerciale.model.ModeReglement;
import tn.isg.gestioncommerciale.model.Reglement;
import tn.isg.gestioncommerciale.model.Role;
import tn.isg.gestioncommerciale.model.SessionUser;
import tn.isg.gestioncommerciale.model.StatutFacture;
import tn.isg.gestioncommerciale.util.DatabaseConnection;

public class ReglementService {

    private final ReglementDAO reglementDAO = new ReglementDAO();
    private final FactureDAO factureDAO = new FactureDAO();

    public List<Reglement> getAllPayments() {
        try (Connection c = DatabaseConnection.getConnection()) {
            return reglementDAO.findAll(c);
        } catch (SQLException e) {
            throw new DataAccessException(
                    "Error while retrieving payments.", e);
        }
    }

    public List<Reglement> getPaymentsByInvoiceId(int factureId) {
        if (factureId <= 0) {
            throw new BusinessException("Invalid invoice identifier.");
        }
        try (Connection c = DatabaseConnection.getConnection()) {
            return reglementDAO.findByInvoiceId(c, factureId);
        } catch (SQLException e) {
            throw new DataAccessException(
                    "Error while retrieving invoice payment history.", e);
        }
    }

    public List<Facture> getPayableInvoices() {
        try (Connection c = DatabaseConnection.getConnection()) {
            return factureDAO.findPayableInvoices(c);
        } catch (SQLException e) {
            throw new DataAccessException(
                    "Error while retrieving unpaid invoices.", e);
        }
    }

    public Facture getInvoiceForPayment(int factureId) {
        if (factureId <= 0) {
            throw new BusinessException("Invalid invoice identifier.");
        }
        try (Connection c = DatabaseConnection.getConnection()) {
            Facture facture = factureDAO.findById(c, factureId);
            if (facture == null) {
                throw new BusinessException("Invoice not found.");
            }
            if (facture.getStatut() == StatutFacture.REGLEE) {
                throw new BusinessException(
                        "This invoice is already fully paid.");
            }
            return facture;
        } catch (SQLException e) {
            throw new DataAccessException(
                    "Error while loading invoice for payment.", e);
        }
    }

    /**
     * Record a partial or full payment for an invoice inside a single JDBC
     * transaction, preventing overpayments even under concurrent requests.
     */
    public int recordPayment(
            SessionUser actor,
            int factureId,
            LocalDate dateReglement,
            BigDecimal montant,
            ModeReglement modeReglement,
            String reference) {

        requireAccountantRole(actor);

        if (factureId <= 0) {
            throw new BusinessException("Invalid invoice identifier.");
        }
        if (dateReglement == null) {
            throw new BusinessException("Payment date is required.");
        }
        if (modeReglement == null) {
            throw new BusinessException("Payment method is required.");
        }
        if (montant == null || montant.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException(
                    "Payment amount must be strictly positive.");
        }
        if (montant.scale() > 3) {
            throw new BusinessException(
                    "Payment amount cannot exceed 3 decimal places.");
        }
        if (reference != null && reference.strip().length() > 100) {
            throw new BusinessException(
                    "Payment reference cannot exceed 100 characters.");
        }

        BigDecimal normalizedAmount = montant.setScale(3, RoundingMode.HALF_UP);

        try (Connection c = DatabaseConnection.getConnection()) {
            c.setAutoCommit(false);
            try {
                // Lock invoice row to prevent concurrent overpayments
                if (!reglementDAO.lockInvoiceForPayment(c, factureId)) {
                    throw new BusinessException("Invoice not found.");
                }

                Facture facture = factureDAO.findById(c, factureId);
                if (facture == null) {
                    throw new BusinessException("Invoice not found.");
                }
                if (facture.getStatut() == StatutFacture.REGLEE) {
                    throw new BusinessException(
                            "This invoice is already fully paid and cannot accept new payments.");
                }

                BigDecimal montantTtc = facture.getMontantTtc()
                        .setScale(3, RoundingMode.HALF_UP);
                BigDecimal alreadyPaid = reglementDAO
                        .sumPaidByInvoiceId(c, factureId)
                        .setScale(3, RoundingMode.HALF_UP);
                BigDecimal remaining = montantTtc
                        .subtract(alreadyPaid)
                        .setScale(3, RoundingMode.HALF_UP);

                if (remaining.compareTo(BigDecimal.ZERO) <= 0) {
                    throw new BusinessException(
                            "No remaining balance to pay on this invoice.");
                }

                if (normalizedAmount.compareTo(remaining) > 0) {
                    throw new BusinessException(
                            "Payment amount (" + normalizedAmount.toPlainString()
                                    + " DT) exceeds the remaining balance ("
                                    + remaining.toPlainString() + " DT).");
                }

                Reglement reglement = new Reglement();
                reglement.setDateReglement(dateReglement);
                reglement.setMontant(normalizedAmount);
                reglement.setModeReglement(modeReglement);
                reglement.setReference(
                        reference == null || reference.isBlank()
                                ? null
                                : reference.strip());
                reglement.setFacture(facture);

                int paymentId = reglementDAO.insert(c, reglement);

                BigDecimal newTotalPaid = alreadyPaid
                        .add(normalizedAmount)
                        .setScale(3, RoundingMode.HALF_UP);

                StatutFacture nextStatus;
                if (newTotalPaid.compareTo(montantTtc) >= 0) {
                    nextStatus = StatutFacture.REGLEE;
                } else if (newTotalPaid.compareTo(BigDecimal.ZERO) > 0) {
                    nextStatus = StatutFacture.PARTIELLEMENT_REGLEE;
                } else {
                    nextStatus = StatutFacture.NON_REGLEE;
                }

                if (factureDAO.updateStatus(c, factureId, nextStatus) != 1) {
                    throw new BusinessException(
                            "Invoice payment status update failed.");
                }

                c.commit();
                return paymentId;

            } catch (Exception ex) {
                c.rollback();
                if (ex instanceof BusinessException be) {
                    throw be;
                }
                if (ex instanceof SQLException se) {
                    throw new DataAccessException(
                            "Database error while recording payment.", se);
                }
                throw ex;
            } finally {
                c.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new DataAccessException(
                    "Connection error while recording payment.", e);
        }
    }

    private void requireAccountantRole(SessionUser actor) {
        if (actor == null || actor.getRole() != Role.COMPTABLE) {
            throw new BusinessException(
                    "Only an accountant (COMPTABLE) can record payments.");
        }
    }
}