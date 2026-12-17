/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */

package tn.isg.gestioncommerciale.controller;

import java.io.IOException;
import java.time.LocalDate;
import java.util.List;
import java.util.HashSet;
import java.util.Set;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import tn.isg.gestioncommerciale.model.Client;
import tn.isg.gestioncommerciale.model.Produit;
import tn.isg.gestioncommerciale.model.Commande;
import tn.isg.gestioncommerciale.model.LigneCommande;
import tn.isg.gestioncommerciale.model.StatutCommande;
import tn.isg.gestioncommerciale.model.Role;
import tn.isg.gestioncommerciale.model.SessionUser;

import tn.isg.gestioncommerciale.service.CommandeService;
import tn.isg.gestioncommerciale.service.ClientService;
import tn.isg.gestioncommerciale.service.ProduitService;
import tn.isg.gestioncommerciale.service.BusinessException;
import tn.isg.gestioncommerciale.service.DataAccessException;

import tn.isg.gestioncommerciale.util.WebUtils;

@WebServlet(
    name = "CommandeServlet",
    urlPatterns = {"/commandes"}
)
public class CommandeServlet extends HttpServlet {

    private final CommandeService commandeService =
            new CommandeService();

    private final ClientService clientService =
            new ClientService();

    private final ProduitService produitService =
            new ProduitService();

    private static final String LIST_VIEW =
            "commandes/list.jsp";

    private static final String FORM_VIEW =
            "commandes/form.jsp";

    private static final String DETAILS_VIEW =
            "commandes/details.jsp";

    private static final int MAX_LINES = 200;


    // ========================================
    // GET requests
    // ========================================

    @Override
    protected void doGet(
            HttpServletRequest request,
            HttpServletResponse response)
            throws ServletException, IOException {

        try {

            String action =
                    WebUtils.getAction(request, "list");

            if (!checkAccess(request, response, action)) {
                return;
            }

            switch (action) {

                case "list" ->
                    showList(request, response);

                case "search" ->
                    searchOrders(request, response);

                case "details" ->
                    showDetails(request, response);

                case "new" ->
                    showNewForm(request, response);

                case "edit" ->
                    showEditForm(request, response);

                default ->
                    response.sendError(400);
            }

        } catch (WebUtils.BadRequestException e) {

            response.sendError(400, "Invalid request.");

        } catch (BusinessException e) {

            response.sendError(
                    400, "Operation rejected by business rules.");

        } catch (DataAccessException e) {

            handleDataError(response);
        }
    }


    // ========================================
    // POST requests
    // ========================================

    @Override
    protected void doPost(
            HttpServletRequest request,
            HttpServletResponse response)
            throws ServletException, IOException {

        try {

            String action =
                    WebUtils.getAction(request, "list");

            if (!checkAccess(request, response, action)) {
                return;
            }

            int actorId =
                    WebUtils.getActorId(request);

            switch (action) {

                case "create" ->
                    createOrder(request, response, actorId);

                case "update" ->
                    updateOrder(request, response, actorId);

                case "validate" ->
                    validateOrder(request, response, actorId);

                case "cancel" ->
                    cancelOrder(request, response, actorId);

                default ->
                    response.sendError(400);
            }

        } catch (WebUtils.BadRequestException e) {

            response.sendError(400, "Invalid request.");

        } catch (BusinessException e) {

            response.sendError(
                    400, "Operation rejected by business rules.");

        } catch (DataAccessException e) {

            handleDataError(response);
        }
    }


    // ========================================
    // Display all orders
    // ========================================

    private void showList(
            HttpServletRequest request,
            HttpServletResponse response)
            throws ServletException, IOException {

        request.setAttribute(
                "commandes", commandeService.findAll());

        request.setAttribute(
                "statuts", StatutCommande.values());

        WebUtils.forward(
                request, response, LIST_VIEW);
    }


    // ========================================
    // Search orders
    // ========================================

    private void searchOrders(
            HttpServletRequest request,
            HttpServletResponse response)
            throws ServletException, IOException {

        Integer clientId =
                WebUtils.readOptionalPositiveInt(
                        request, "idClient");

        LocalDate startDate =
                WebUtils.readOptionalDate(
                        request, "startDate");

        LocalDate endDate =
                WebUtils.readOptionalDate(
                        request, "endDate");

        StatutCommande status =
                WebUtils.readOptionalEnum(
                        request,
                        "statut",
                        StatutCommande.class);

        List<Commande> commandes =
                commandeService.search(
                        clientId,
                        startDate,
                        endDate,
                        status);

        request.setAttribute("commandes", commandes);

        request.setAttribute("idClient", clientId);
        request.setAttribute("startDate", startDate);
        request.setAttribute("endDate", endDate);
        request.setAttribute("statut", status);

        request.setAttribute(
                "statuts", StatutCommande.values());

        WebUtils.forward(
                request, response, LIST_VIEW);
    }


    // ========================================
    // Display order details
    // ========================================

    private void showDetails(
            HttpServletRequest request,
            HttpServletResponse response)
            throws ServletException, IOException {

        int id = WebUtils.readPositiveInt(
                request, "id");

        Commande commande =
                commandeService.findById(id);

        if (commande == null) {

            response.sendError(404, "Order not found.");
            return;
        }

        request.setAttribute("commande", commande);

        WebUtils.forward(
                request, response, DETAILS_VIEW);
    }


    // ========================================
    // Display creation form
    // ========================================

    private void showNewForm(
            HttpServletRequest request,
            HttpServletResponse response)
            throws ServletException, IOException {

        Commande commande = new Commande();

        commande.setDateCommande(LocalDate.now());

        prepareForm(request, commande, false);

        WebUtils.forward(
                request, response, FORM_VIEW);
    }


    // ========================================
    // Display draft editing form
    // ========================================

    private void showEditForm(
            HttpServletRequest request,
            HttpServletResponse response)
            throws ServletException, IOException {

        int id = WebUtils.readPositiveInt(
                request, "id");

        Commande commande =
                commandeService.findById(id);

        if (commande == null) {

            response.sendError(404, "Order not found.");
            return;
        }

        if (commande.getStatut()
                != StatutCommande.BROUILLON) {

            response.sendError(
                    409, "Only draft orders can be edited.");

            return;
        }

        prepareForm(request, commande, true);

        WebUtils.forward(
                request, response, FORM_VIEW);
    }


    // ========================================
    // Prepare form data
    // ========================================

    private void prepareForm(
            HttpServletRequest request,
            Commande commande,
            boolean editMode) {

        List<Client> clients =
                clientService.findAll();

        List<Produit> produits =
                produitService.findAll()
                        .stream()
                        .filter(Produit::isActif)
                        .toList();

        request.setAttribute("commande", commande);
        request.setAttribute("clients", clients);
        request.setAttribute("produits", produits);
        request.setAttribute("editMode", editMode);
        request.setAttribute("maxLines", MAX_LINES);
    }


    // ========================================
    // Create an order
    // ========================================

    private void createOrder(
            HttpServletRequest request,
            HttpServletResponse response,
            int actorId)
            throws IOException {

        Commande commande =
                readOrder(request, false);

        int id = commandeService.createOrder(
                commande, actorId);

        WebUtils.setFlashMessage(
                request, "Commande créée avec succès.");

        redirectToDetails(request, response, id);
    }


    // ========================================
    // Update a draft order
    // ========================================

    private void updateOrder(
            HttpServletRequest request,
            HttpServletResponse response,
            int actorId)
            throws IOException {

        int id = WebUtils.readPositiveInt(
                request, "id");

        Commande commande =
                readOrder(request, true);

        commande.setIdCommande(id);

        commandeService.updateDraftOrder(
                commande, actorId);

        WebUtils.setFlashMessage(
                request, "Commande modifiée avec succès.");

        redirectToDetails(request, response, id);
    }


    // ========================================
    // Validate an order
    // ========================================

    private void validateOrder(
            HttpServletRequest request,
            HttpServletResponse response,
            int actorId)
            throws IOException {

        int id = WebUtils.readPositiveInt(
                request, "id");

        commandeService.validateOrder(id, actorId);

        WebUtils.setFlashMessage(
                request, "Commande validée avec succès.");

        redirectToDetails(request, response, id);
    }


    // ========================================
    // Cancel an order
    // ========================================

    private void cancelOrder(
            HttpServletRequest request,
            HttpServletResponse response,
            int actorId)
            throws IOException {

        int id = WebUtils.readPositiveInt(
                request, "id");

        commandeService.cancelOrder(id, actorId);

        WebUtils.setFlashMessage(
                request, "Commande annulée avec succès.");

        redirectToDetails(request, response, id);
    }


    // ========================================
    // Read order form parameters
    // ========================================

    private Commande readOrder(
            HttpServletRequest request,
            boolean editMode) {

        Commande commande = new Commande();

        Client client = new Client();

        client.setIdClient(
                WebUtils.readPositiveInt(
                        request, "idClient"));

        commande.setClient(client);

        commande.setDateCommande(
                WebUtils.readDate(
                        request, "dateCommande"));

        // Read parallel arrays
        String[] lineIds =
                request.getParameterValues("idLigne");

        String[] productIds =
                request.getParameterValues("idProduit");

        String[] quantities =
                request.getParameterValues("quantite");

        // An empty draft is allowed
        if (lineIds == null
                && productIds == null
                && quantities == null) {

            return commande;
        }

        // Validate array consistency
        if (lineIds == null
                || productIds == null
                || quantities == null
                || lineIds.length != productIds.length
                || productIds.length != quantities.length
                || productIds.length > MAX_LINES) {

            throw new WebUtils.BadRequestException(
                    "Invalid order lines.");
        }

        Set<Integer> existingIds = new HashSet<>();

        for (int i = 0; i < productIds.length; i++) {

            int lineId = parseInteger(
                    lineIds[i], "idLigne");

            int productId = parseInteger(
                    productIds[i], "idProduit");

            int quantity = parseInteger(
                    quantities[i], "quantite");

            if (lineId < 0
                    || productId <= 0
                    || quantity <= 0) {

                throw new WebUtils.BadRequestException(
                        "Invalid order line.");
            }

            if (!editMode && lineId != 0) {

                throw new WebUtils.BadRequestException(
                        "Unexpected existing line.");
            }

            if (lineId > 0
                    && !existingIds.add(lineId)) {

                throw new WebUtils.BadRequestException(
                        "Duplicate line ID.");
            }

            Produit produit = new Produit();

            produit.setIdProduit(productId);

            LigneCommande ligne =
                    new LigneCommande();

            ligne.setIdLigne(lineId);
            ligne.setProduit(produit);
            ligne.setQuantite(quantity);

            // Prices and VAT are determined by the service

            commande.addLine(ligne);
        }

        return commande;
    }


    // ========================================
    // Parse an integer from an array
    // ========================================

    private int parseInteger(
            String value, String name) {

        if (value == null) {

            throw new WebUtils.BadRequestException(
                    "Missing parameter: " + name);
        }

        try {

            return Integer.parseInt(value.strip());

        } catch (NumberFormatException e) {

            throw new WebUtils.BadRequestException(
                    "Invalid integer: " + name);
        }
    }


    // ========================================
    // Redirect to order details
    // ========================================

    private void redirectToDetails(
            HttpServletRequest request,
            HttpServletResponse response,
            int id)
            throws IOException {

        WebUtils.redirect(
                request,
                response,
                "/commandes?action=details&id=" + id);
    }


    // ========================================
    // Additional access control
    // ========================================

    private boolean checkAccess(
            HttpServletRequest request,
            HttpServletResponse response,
            String action)
            throws IOException {

        SessionUser user =
                WebUtils.getCurrentUser(request);

        if (user == null) {

            WebUtils.redirect(
                    request, response, "/login");

            return false;
        }

        Role role = user.getRole();

        boolean allowed = false;

        if ("GET".equals(request.getMethod())) {

            allowed = switch (action) {

                case "list", "search", "details" ->
                    role != null;

                case "new", "edit" ->
                    role == Role.COMMERCIAL;

                default -> false;
            };

        } else if ("POST".equals(request.getMethod())) {

            allowed = role == Role.COMMERCIAL
                    && switch (action) {

                        case "create", "update",
                             "validate", "cancel" ->
                            true;

                        default -> false;
                    };
        }

        if (!allowed) {

            response.sendError(403);
            return false;
        }

        return true;
    }


    // ========================================
    // Technical error handling
    // ========================================

    private void handleDataError(
            HttpServletResponse response)
            throws IOException {

        getServletContext().log(
                "Order management data access failed.");

        response.sendError(
                503, "Service temporarily unavailable.");
    }
}
