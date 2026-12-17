/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */

package tn.isg.gestioncommerciale.controller;

import java.io.IOException;
import java.util.List;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import tn.isg.gestioncommerciale.model.Produit;
import tn.isg.gestioncommerciale.model.Role;
import tn.isg.gestioncommerciale.model.SessionUser;

import tn.isg.gestioncommerciale.service.ProduitService;
import tn.isg.gestioncommerciale.service.BusinessException;
import tn.isg.gestioncommerciale.service.DataAccessException;

import tn.isg.gestioncommerciale.util.WebUtils;

@WebServlet(
    name = "ProduitServlet",
    urlPatterns = {"/produits"}
)
public class ProduitServlet extends HttpServlet {

    private final ProduitService produitService =
            new ProduitService();

    private static final String LIST_VIEW =
            "produits/list.jsp";

    private static final String FORM_VIEW =
            "produits/form.jsp";

    private static final String DETAILS_VIEW =
            "produits/details.jsp";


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
                    searchProducts(request, response);

                case "details" ->
                    showDetails(request, response);

                case "new" ->
                    showNewForm(request, response);

                case "edit" ->
                    showEditForm(request, response);

                default ->
                    response.sendError(
                        HttpServletResponse.SC_BAD_REQUEST);
            }

        } catch (WebUtils.BadRequestException e) {

            response.sendError(
                    HttpServletResponse.SC_BAD_REQUEST,
                    "Invalid request.");

        } catch (BusinessException e) {

            response.sendError(
                    HttpServletResponse.SC_BAD_REQUEST,
                    "Operation rejected by business rules.");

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
                    createProduct(request, response, actorId);

                case "update" ->
                    updateProduct(request, response, actorId);

                case "disable" ->
                    disableProduct(request, response, actorId);

                case "adjustStock" ->
                    adjustStock(request, response, actorId);

                default ->
                    response.sendError(
                        HttpServletResponse.SC_BAD_REQUEST);
            }

        } catch (WebUtils.BadRequestException e) {

            response.sendError(
                    HttpServletResponse.SC_BAD_REQUEST,
                    "Invalid request.");

        } catch (BusinessException e) {

            response.sendError(
                    HttpServletResponse.SC_BAD_REQUEST,
                    "Operation rejected by business rules.");

        } catch (DataAccessException e) {

            handleDataError(response);
        }
    }


    // ========================================
    // Display all products
    // ========================================

    private void showList(
            HttpServletRequest request,
            HttpServletResponse response)
            throws ServletException, IOException {

        List<Produit> produits =
                produitService.findAll();

        request.setAttribute("produits", produits);

        WebUtils.forward(
                request, response, LIST_VIEW);
    }


    // ========================================
    // Search products
    // ========================================

    private void searchProducts(
            HttpServletRequest request,
            HttpServletResponse response)
            throws ServletException, IOException {

        String keyword =
                WebUtils.readText(request, "keyword");

        List<Produit> produits =
                produitService.search(keyword);

        request.setAttribute("produits", produits);

        request.setAttribute("keyword", keyword);

        WebUtils.forward(
                request, response, LIST_VIEW);
    }


    // ========================================
    // Display product details
    // ========================================

    private void showDetails(
            HttpServletRequest request,
            HttpServletResponse response)
            throws ServletException, IOException {

        int id = WebUtils.readPositiveInt(
                request, "id");

        Produit produit =
                produitService.findById(id);

        if (produit == null) {

            response.sendError(
                    HttpServletResponse.SC_NOT_FOUND,
                    "Product not found.");

            return;
        }

        request.setAttribute("produit", produit);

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

        request.setAttribute("produit", new Produit());

        request.setAttribute("editMode", false);

        WebUtils.forward(
                request, response, FORM_VIEW);
    }


    // ========================================
    // Display editing form
    // ========================================

    private void showEditForm(
            HttpServletRequest request,
            HttpServletResponse response)
            throws ServletException, IOException {

        int id = WebUtils.readPositiveInt(
                request, "id");

        Produit produit =
                produitService.findById(id);

        if (produit == null) {

            response.sendError(
                    HttpServletResponse.SC_NOT_FOUND,
                    "Product not found.");

            return;
        }

        request.setAttribute("produit", produit);

        request.setAttribute("editMode", true);

        WebUtils.forward(
                request, response, FORM_VIEW);
    }


    // ========================================
    // Create a product
    // ========================================

    private void createProduct(
            HttpServletRequest request,
            HttpServletResponse response,
            int actorId)
            throws IOException {

        Produit produit = readProduct(request);

        // Initial stock is accepted only during creation
        produit.setQuantiteStock(
                WebUtils.readInt(
                        request, "quantiteStock"));

        produitService.createProduct(
                produit, actorId);

        WebUtils.setFlashMessage(
                request, "Produit créé avec succès.");

        WebUtils.redirect(
                request, response, "/produits");
    }


    // ========================================
    // Update product information
    // ========================================

    private void updateProduct(
            HttpServletRequest request,
            HttpServletResponse response,
            int actorId)
            throws IOException {

        int id = WebUtils.readPositiveInt(
                request, "id");

        Produit produit = readProduct(request);

        produit.setIdProduit(id);

        // Stock and active state are preserved by the service
        produitService.updateProduct(
                produit, actorId);

        WebUtils.setFlashMessage(
                request, "Produit modifié avec succès.");

        WebUtils.redirect(
                request, response, "/produits");
    }


    // ========================================
    // Disable a product
    // ========================================

    private void disableProduct(
            HttpServletRequest request,
            HttpServletResponse response,
            int actorId)
            throws IOException {

        int id = WebUtils.readPositiveInt(
                request, "id");

        produitService.disableProduct(id, actorId);

        WebUtils.setFlashMessage(
                request, "Produit désactivé avec succès.");

        WebUtils.redirect(
                request, response, "/produits");
    }


    // ========================================
    // Adjust product stock
    // ========================================

    private void adjustStock(
            HttpServletRequest request,
            HttpServletResponse response,
            int actorId)
            throws IOException {

        int id = WebUtils.readPositiveInt(
                request, "id");

        int delta = WebUtils.readInt(
                request, "delta");

        produitService.adjustStock(
                id, delta, actorId);

        WebUtils.setFlashMessage(
                request, "Stock ajusté avec succès.");

        WebUtils.redirect(
                request, response,
                "/produits?action=details&id=" + id);
    }


    // ========================================
    // Read product form parameters
    // ========================================

    private Produit readProduct(
            HttpServletRequest request) {

        Produit produit = new Produit();

        produit.setReference(
                WebUtils.readText(request, "reference"));

        produit.setDesignation(
                WebUtils.readText(request, "designation"));

        produit.setPrixHt(
                WebUtils.readDecimal(request, "prixHt"));

        produit.setTauxTva(
                WebUtils.readDecimal(request, "tauxTva"));

        return produit;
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
                    role == Role.MAGASINIER;

                default -> false;
            };

        } else if ("POST".equals(request.getMethod())) {

            allowed = role == Role.MAGASINIER
                    && switch (action) {

                        case "create", "update",
                             "disable", "adjustStock" ->
                            true;

                        default -> false;
                    };
        }

        if (!allowed) {

            response.sendError(
                    HttpServletResponse.SC_FORBIDDEN);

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
                "Product management data access failed.");

        response.sendError(
                HttpServletResponse.SC_SERVICE_UNAVAILABLE,
                "Service temporarily unavailable.");
    }
}

