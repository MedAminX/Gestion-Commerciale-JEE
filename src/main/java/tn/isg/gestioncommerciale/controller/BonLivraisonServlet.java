package tn.isg.gestioncommerciale.controller;

import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import tn.isg.gestioncommerciale.service.DataAccessException;
import tn.isg.gestioncommerciale.model.BonLivraison;
import tn.isg.gestioncommerciale.model.Commande;
import tn.isg.gestioncommerciale.model.Role;
import tn.isg.gestioncommerciale.model.SessionUser;
import tn.isg.gestioncommerciale.service.BonLivraisonService;
import tn.isg.gestioncommerciale.service.BusinessException;
import tn.isg.gestioncommerciale.util.WebUtils;

@WebServlet("/livraisons")
public class BonLivraisonServlet extends HttpServlet {

    private final BonLivraisonService bonLivraisonService =
            new BonLivraisonService();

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
        if (actor == null || actor.getRole() != Role.MAGASINIER) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "Access denied.");
            return;
        }

        String action = request.getParameter("action");
        if (action == null || action.isBlank()) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST);
            return;
        }

        try {
            switch (action) {
                case "create" -> handleCreate(request, response, actor);
                case "validate" -> handleValidate(request, response, actor);
                case "cancel" -> handleCancel(request, response, actor);
                default -> response.sendError(HttpServletResponse.SC_BAD_REQUEST);
            }
        } catch (DataAccessException e) {
            handleDatabaseError(request, response);
        }
    }

    private void showList(
            HttpServletRequest request,
            HttpServletResponse response)
            throws ServletException, IOException {

        List<Commande> deliverableOrders =
                bonLivraisonService.getDeliverableOrders();
        List<BonLivraison> deliveries =
                bonLivraisonService.getAllDeliveries();

        request.setAttribute("deliverableOrders", deliverableOrders);
        request.setAttribute("livraisons", deliveries);

        request.getRequestDispatcher("/WEB-INF/views/livraisons/list.jsp")
                .forward(request, response);
    }

    private void showCreateForm(
            HttpServletRequest request,
            HttpServletResponse response)
            throws ServletException, IOException {

        SessionUser actor = WebUtils.getCurrentUser(request);
        if (actor == null || actor.getRole() != Role.MAGASINIER) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "Access denied.");
            return;
        }

        int orderId = parsePositiveInt(
                getCommandeIdParam(request),
                "Identifiant de commande invalide.");

        Commande order = bonLivraisonService.getOrderForDelivery(orderId);
        Map<Integer, Integer> deliveredQuantities =
                bonLivraisonService.getDeliveredQuantitiesByOrderId(orderId);

        request.setAttribute("commande", order);
        request.setAttribute("deliveredQuantities", deliveredQuantities);

        request.getRequestDispatcher("/WEB-INF/views/livraisons/form.jsp")
                .forward(request, response);
    }

    private void showDetails(
            HttpServletRequest request,
            HttpServletResponse response)
            throws ServletException, IOException {

        int blId = parsePositiveInt(
                request.getParameter("id"),
                "Identifiant de bon de livraison invalide.");

        BonLivraison bl = bonLivraisonService.getDeliveryById(blId);
        request.setAttribute("bonLivraison", bl);

        request.getRequestDispatcher("/WEB-INF/views/livraisons/details.jsp")
                .forward(request, response);
    }

    private void handleCreate(
            HttpServletRequest request,
            HttpServletResponse response,
            SessionUser actor)
            throws ServletException, IOException {

        int orderId = 0;
        try {
            orderId = parsePositiveInt(
                    getCommandeIdParam(request),
                    "Identifiant de commande invalide.");

            String dateParam = request.getParameter("dateBl");
            LocalDate dateBl;
            try {
                dateBl = LocalDate.parse(dateParam);
            } catch (DateTimeParseException | NullPointerException e) {
                throw new BusinessException("La date de livraison est obligatoire.");
            }

            String[] lineIds = request.getParameterValues("idLigneCommande");
            String[] quantities = request.getParameterValues("quantiteLivree");

            if (lineIds == null || quantities == null
                    || lineIds.length != quantities.length) {
                throw new BusinessException("Lignes de livraison invalides.");
            }

            Map<Integer, Integer> qtyMap = new LinkedHashMap<>();
            for (int i = 0; i < lineIds.length; i++) {
                int lineId = parsePositiveInt(
                        lineIds[i], "Ligne de commande invalide.");
                String rawQty = quantities[i] == null ? "" : quantities[i].strip();
                int qty;
                if (rawQty.isEmpty()) {
                    qty = 0;
                } else {
                    try {
                        qty = Integer.parseInt(rawQty);
                    } catch (NumberFormatException e) {
                        throw new BusinessException(
                                "La quantité livrée doit être un nombre entier.");
                    }
                }
                if (qtyMap.put(lineId, qty) != null) {
                    throw new BusinessException("Ligne de commande en double.");
                }
            }

            int createdBlId = bonLivraisonService.createDelivery(
                    actor, orderId, dateBl, qtyMap);

            setSessionFlash(request,
                    "Brouillon de bon de livraison créé. Veuillez le valider pour mettre à jour le stock.");
            response.sendRedirect(request.getContextPath()
                    + "/livraisons?action=details&id=" + createdBlId);

        } catch (BusinessException e) {
            request.setAttribute("errorMessage", e.getMessage());
            if (orderId > 0) {
                try {
                    request.setAttribute("commande",
                            bonLivraisonService.getOrderForDelivery(orderId));
                    request.setAttribute("deliveredQuantities",
                            bonLivraisonService.getDeliveredQuantitiesByOrderId(orderId));
                    request.getRequestDispatcher("/WEB-INF/views/livraisons/form.jsp")
                            .forward(request, response);
                    return;
                } catch (BusinessException ignored) {
                }
            }
            showList(request, response);
        }
    }

    private void handleValidate(
            HttpServletRequest request,
            HttpServletResponse response,
            SessionUser actor)
            throws IOException {

        int blId = 0;
        try {
            blId = parsePositiveInt(
                    request.getParameter("id"),
                    "Identifiant de bon de livraison invalide.");

            bonLivraisonService.validateDelivery(actor, blId);

            setSessionFlash(request,
                    "Bon de livraison validé avec succès. Stock et statut de commande mis à jour.");
            response.sendRedirect(request.getContextPath()
                    + "/livraisons?action=details&id=" + blId);

        } catch (BusinessException e) {
            setSessionError(request, e.getMessage());
            if (blId > 0) {
                response.sendRedirect(request.getContextPath()
                        + "/livraisons?action=details&id=" + blId);
            } else {
                response.sendRedirect(request.getContextPath() + "/livraisons");
            }
        }
    }

    private void handleCancel(
            HttpServletRequest request,
            HttpServletResponse response,
            SessionUser actor)
            throws IOException {

        int blId = 0;
        try {
            blId = parsePositiveInt(
                    request.getParameter("id"),
                    "Identifiant de bon de livraison invalide.");

            bonLivraisonService.cancelDelivery(actor, blId);

            setSessionFlash(request, "Brouillon de bon de livraison annulé.");
            response.sendRedirect(request.getContextPath()
                    + "/livraisons?action=details&id=" + blId);

        } catch (BusinessException e) {
            setSessionError(request, e.getMessage());
            if (blId > 0) {
                response.sendRedirect(request.getContextPath()
                        + "/livraisons?action=details&id=" + blId);
            } else {
                response.sendRedirect(request.getContextPath() + "/livraisons");
            }
        }
    }

    private String getCommandeIdParam(HttpServletRequest request) {
        String commandeId = request.getParameter("commandeId");
        if (commandeId == null || commandeId.isBlank()) {
            commandeId = request.getParameter("idCommande");
        }
        return commandeId;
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

    private void setSessionError(HttpServletRequest req, String msg) {
        HttpSession session = req.getSession(true);
        session.setAttribute("errorMessage", msg);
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