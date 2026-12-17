package tn.isg.gestioncommerciale.controller;

import java.io.IOException;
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
import tn.isg.gestioncommerciale.model.BonLivraison;
import tn.isg.gestioncommerciale.model.Facture;
import tn.isg.gestioncommerciale.model.Role;
import tn.isg.gestioncommerciale.model.SessionUser;
import tn.isg.gestioncommerciale.model.StatutFacture;
import tn.isg.gestioncommerciale.service.BusinessException;
import tn.isg.gestioncommerciale.service.FactureService;
import tn.isg.gestioncommerciale.util.WebUtils;

@WebServlet("/factures")
public class FactureServlet extends HttpServlet {

    private final FactureService factureService = new FactureService();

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
                case "search" -> showSearch(request, response);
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

        List<Facture> factures = factureService.getAllInvoices();
        List<BonLivraison> billableDeliveries =
                factureService.getUninvoicedValidatedDeliveries();

        request.setAttribute("factures", factures);
        request.setAttribute("billableDeliveries", billableDeliveries);

        request.getRequestDispatcher("/WEB-INF/views/factures/list.jsp")
                .forward(request, response);
    }

    private void showSearch(
            HttpServletRequest request,
            HttpServletResponse response)
            throws ServletException, IOException {

        String numero = request.getParameter("numero");
        String clientParam = request.getParameter("idClient");
        String statusParam = request.getParameter("statut");

        Integer clientId = null;
        if (clientParam != null && !clientParam.isBlank()) {
            clientId = parsePositiveInt(
                    clientParam, "Identifiant client invalide.");
        }

        StatutFacture status = null;
        if (statusParam != null && !statusParam.isBlank()) {
            try {
                status = StatutFacture.valueOf(statusParam.strip());
            } catch (IllegalArgumentException e) {
                throw new BusinessException("Statut de facture invalide.");
            }
        }

        List<Facture> factures =
                factureService.searchInvoices(numero, clientId, status);
        List<BonLivraison> billableDeliveries =
                factureService.getUninvoicedValidatedDeliveries();

        request.setAttribute("factures", factures);
        request.setAttribute("billableDeliveries", billableDeliveries);

        request.getRequestDispatcher("/WEB-INF/views/factures/list.jsp")
                .forward(request, response);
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

        List<BonLivraison> billableDeliveries =
                factureService.getUninvoicedValidatedDeliveries();
        request.setAttribute("billableDeliveries", billableDeliveries);

        String blIdParam = request.getParameter("blId");
        if (blIdParam != null && !blIdParam.isBlank()) {
            int blId = parsePositiveInt(
                    blIdParam, "Identifiant de bon de livraison invalide.");
            BonLivraison selectedBl =
                    factureService.getDeliveryForInvoicing(blId);
            request.setAttribute("selectedBl", selectedBl);
        }

        request.getRequestDispatcher("/WEB-INF/views/factures/form.jsp")
                .forward(request, response);
    }

    private void showDetails(
            HttpServletRequest request,
            HttpServletResponse response)
            throws ServletException, IOException {

        int factureId = parsePositiveInt(
                request.getParameter("id"),
                "Identifiant de facture invalide.");

        Facture facture = factureService.getInvoiceById(factureId);
        request.setAttribute("facture", facture);

        request.getRequestDispatcher("/WEB-INF/views/factures/details.jsp")
                .forward(request, response);
    }

    private void handleCreate(
            HttpServletRequest request,
            HttpServletResponse response,
            SessionUser actor)
            throws ServletException, IOException {

        int blId = 0;
        try {
            blId = parsePositiveInt(
                    request.getParameter("blId"),
                    "Veuillez sélectionner un bon de livraison valide.");

            String dateParam = request.getParameter("dateFacture");
            LocalDate dateFacture;
            try {
                dateFacture = LocalDate.parse(dateParam);
            } catch (DateTimeParseException | NullPointerException e) {
                throw new BusinessException("La date de facture est obligatoire.");
            }

            int factureId = factureService.createInvoiceFromDelivery(
                    actor, blId, dateFacture);

            setSessionFlash(request,
                    "Facture générée avec succès à partir du bon de livraison.");
            response.sendRedirect(request.getContextPath()
                    + "/factures?action=details&id=" + factureId);

        } catch (BusinessException e) {
            request.setAttribute("errorMessage", e.getMessage());
            request.setAttribute("billableDeliveries",
                    factureService.getUninvoicedValidatedDeliveries());
            if (blId > 0) {
                try {
                    request.setAttribute("selectedBl",
                            factureService.getDeliveryForInvoicing(blId));
                } catch (BusinessException ignored) {
                }
            }
            request.getRequestDispatcher("/WEB-INF/views/factures/form.jsp")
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