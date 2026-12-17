package tn.isg.gestioncommerciale.controller;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import tn.isg.gestioncommerciale.service.DataAccessException;
import tn.isg.gestioncommerciale.model.Facture;
import tn.isg.gestioncommerciale.model.ModeReglement;
import tn.isg.gestioncommerciale.model.Reglement;
import tn.isg.gestioncommerciale.model.Role;
import tn.isg.gestioncommerciale.model.SessionUser;
import tn.isg.gestioncommerciale.service.BusinessException;
import tn.isg.gestioncommerciale.service.ReglementService;
import tn.isg.gestioncommerciale.util.WebUtils;

@WebServlet("/reglements")
public class ReglementServlet extends HttpServlet {

    private final ReglementService reglementService = new ReglementService();

    @Override
    protected void doGet(
            HttpServletRequest request,
            HttpServletResponse response)
            throws ServletException, IOException {

        transferFlashMessages(request);

        String action = request.getParameter("action");
        if (action == null || action.isBlank()) {
            action = "list";
        }

        try {
            switch (action) {
                case "list" -> showList(request, response);
                case "new" -> showCreateForm(request, response);
                case "details" -> showDetails(request, response);
                default -> response.sendError(HttpServletResponse.SC_BAD_REQUEST);
            }
        } catch (BusinessException e) {
            request.setAttribute("errorMessage", e.getMessage());
            try {
                showList(request, response);
            } catch (DataAccessException dae) {
                handleDatabaseError(request, response);
            }
        } catch (DataAccessException e) {
            handleDatabaseError(request, response);
        }
    }

    @Override
    protected void doPost(
            HttpServletRequest request,
            HttpServletResponse response)
            throws ServletException, IOException {

        SessionUser actor = WebUtils.getCurrentUser(request);
        if (actor == null || actor.getRole() != Role.COMPTABLE) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "Access denied.");
            return;
        }

        String action = request.getParameter("action");
        if (!"create".equals(action)) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST);
            return;
        }

        try {
            handleCreate(request, response, actor);
        } catch (DataAccessException e) {
            handleDatabaseError(request, response);
        }
    }

    private void showList(
            HttpServletRequest request,
            HttpServletResponse response)
            throws ServletException, IOException {

        List<Facture> payableInvoices = reglementService.getPayableInvoices();
        List<Reglement> reglements = reglementService.getAllPayments();

        request.setAttribute("payableInvoices", payableInvoices);
        request.setAttribute("reglements", reglements);

        request.getRequestDispatcher("/WEB-INF/views/reglements/list.jsp")
                .forward(request, response);
    }

    private void showDetails(
            HttpServletRequest request,
            HttpServletResponse response)
            throws IOException {

        int reglementId = parsePositiveInt(
                request.getParameter("id"),
                "Identifiant de règlement invalide.");

        Reglement target = reglementService.getAllPayments().stream()
                .filter(r -> r.getIdReglement() == reglementId)
                .findFirst()
                .orElseThrow(() -> new BusinessException("Règlement introuvable."));

        if (target.getFacture() == null || target.getFacture().getIdFacture() <= 0) {
            throw new BusinessException("Facture associée introuvable.");
        }

        response.sendRedirect(request.getContextPath()
                + "/factures?action=details&id=" + target.getFacture().getIdFacture());
    }

    private void showCreateForm(
            HttpServletRequest request,
            HttpServletResponse response)
            throws ServletException, IOException {

        SessionUser actor = WebUtils.getCurrentUser(request);
        if (actor == null || actor.getRole() != Role.COMPTABLE) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "Access denied.");
            return;
        }

        List<Facture> payableInvoices = reglementService.getPayableInvoices();
        request.setAttribute("payableInvoices", payableInvoices);

        String factureIdParam = request.getParameter("factureId");
        if (factureIdParam != null && !factureIdParam.isBlank()) {
            int factureId = parsePositiveInt(
                    factureIdParam, "Identifiant de facture invalide.");
            Facture selectedFacture =
                    reglementService.getInvoiceForPayment(factureId);
            List<Reglement> invoicePayments =
                    reglementService.getPaymentsByInvoiceId(factureId);

            request.setAttribute("selectedFacture", selectedFacture);
            request.setAttribute("invoicePayments", invoicePayments);
        }

        request.getRequestDispatcher("/WEB-INF/views/reglements/form.jsp")
                .forward(request, response);
    }

    private void handleCreate(
            HttpServletRequest request,
            HttpServletResponse response,
            SessionUser actor)
            throws ServletException, IOException {

        int factureId = 0;
        try {
            factureId = parsePositiveInt(
                    request.getParameter("factureId"),
                    "Veuillez sélectionner une facture valide.");

            String dateParam = request.getParameter("dateReglement");
            LocalDate dateReglement;
            try {
                dateReglement = LocalDate.parse(dateParam);
            } catch (DateTimeParseException | NullPointerException e) {
                throw new BusinessException("La date du règlement est obligatoire.");
            }

            String montantParam = request.getParameter("montant");
            BigDecimal montant;
            if (montantParam == null || montantParam.isBlank()) {
                throw new BusinessException("Le montant du règlement est obligatoire.");
            }
            try {
                montant = new BigDecimal(montantParam.strip().replace(',', '.'));
            } catch (NumberFormatException e) {
                throw new BusinessException("Format de montant invalide.");
            }

            String modeParam = request.getParameter("modeReglement");
            ModeReglement modeReglement;
            try {
                modeReglement = ModeReglement.valueOf(
                        modeParam == null ? "" : modeParam.strip());
            } catch (IllegalArgumentException e) {
                throw new BusinessException("Mode de règlement invalide.");
            }

            String reference = request.getParameter("reference");

            reglementService.recordPayment(
                    actor,
                    factureId,
                    dateReglement,
                    montant,
                    modeReglement,
                    reference);

            setSessionFlash(request,
                    "Règlement enregistré avec succès. Le statut de la facture a été mis à jour.");
            response.sendRedirect(request.getContextPath()
                    + "/factures?action=details&id=" + factureId);

        } catch (BusinessException e) {
            request.setAttribute("errorMessage", e.getMessage());
            request.setAttribute("payableInvoices",
                    reglementService.getPayableInvoices());
            if (factureId > 0) {
                try {
                    request.setAttribute("selectedFacture",
                            reglementService.getInvoiceForPayment(factureId));
                    request.setAttribute("invoicePayments",
                            reglementService.getPaymentsByInvoiceId(factureId));
                } catch (BusinessException ignored) {
                }
            }
            request.getRequestDispatcher("/WEB-INF/views/reglements/form.jsp")
                    .forward(request, response);
        }
    }

    private int parsePositiveInt(String raw, String errorMsg) {
        if (raw == null || raw.isBlank()) {
            throw new BusinessException(errorMsg);
        }
        try {
            int val = Integer.parseInt(raw.strip());
            if (val <= 0) {
                throw new BusinessException(errorMsg);
            }
            return val;
        } catch (NumberFormatException e) {
            throw new BusinessException(errorMsg);
        }
    }

    private void handleDatabaseError(
            HttpServletRequest request,
            HttpServletResponse response)
            throws IOException {
        String msg = "Service temporairement indisponible : erreur d'accès à la base de données.";
        request.setAttribute("errorMessage", msg);
        response.sendError(HttpServletResponse.SC_SERVICE_UNAVAILABLE, msg);
    }

    private void setSessionFlash(HttpServletRequest req, String msg) {
        HttpSession session = req.getSession(true);
        session.setAttribute("flashMessage", msg);
    }

    private void transferFlashMessages(HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        if (session != null) {
            Object flash = session.getAttribute("flashMessage");
            if (flash != null) {
                req.setAttribute("flashMessage", flash);
                session.removeAttribute("flashMessage");
            }
            Object err = session.getAttribute("errorMessage");
            if (err != null) {
                req.setAttribute("errorMessage", err);
                session.removeAttribute("errorMessage");
            }
        }
    }
}