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

import tn.isg.gestioncommerciale.model.Role;
import tn.isg.gestioncommerciale.model.SessionUser;
import tn.isg.gestioncommerciale.model.Utilisateur;

import tn.isg.gestioncommerciale.service.UtilisateurService;
import tn.isg.gestioncommerciale.service.BusinessException;
import tn.isg.gestioncommerciale.service.DataAccessException;

import tn.isg.gestioncommerciale.util.WebUtils;

@WebServlet(
    name = "UtilisateurServlet",
    urlPatterns = {"/utilisateurs"}
)
public class UtilisateurServlet extends HttpServlet {

    private final UtilisateurService utilisateurService =
            new UtilisateurService();

    private static final String LIST_VIEW =
            "utilisateurs/list.jsp";

    private static final String FORM_VIEW =
            "utilisateurs/form.jsp";

    private static final String DETAILS_VIEW =
            "utilisateurs/details.jsp";


    // ========================================
    // GET requests
    // ========================================

    @Override
    protected void doGet(
            HttpServletRequest request,
            HttpServletResponse response)
            throws ServletException, IOException {

        if (!requireAdmin(request, response)) {
            return;
        }

        try {

            String action =
                    WebUtils.getAction(request, "list");

            int actorId =
                    WebUtils.getActorId(request);

            switch (action) {

                case "list" ->
                    showList(request, response, actorId);

                case "new" ->
                    showNewForm(request, response);

                case "details" ->
                    showDetails(request, response, actorId);

                case "edit" ->
                    showEditForm(request, response, actorId);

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
                    HttpServletResponse.SC_FORBIDDEN,
                    "Access denied.");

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

        if (!requireAdmin(request, response)) {
            return;
        }

        try {

            String action =
                    WebUtils.getAction(request, "list");

            int actorId =
                    WebUtils.getActorId(request);

            switch (action) {

                case "create" ->
                    createUser(request, response, actorId);

                case "update" ->
                    updateRole(request, response, actorId);

                case "disable" ->
                    disableUser(request, response, actorId);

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
    // Display the user list
    // ========================================

    private void showList(
            HttpServletRequest request,
            HttpServletResponse response,
            int actorId)
            throws ServletException, IOException {

        List<Utilisateur> utilisateurs =
                utilisateurService.findAll(actorId);

        request.setAttribute(
                "utilisateurs", utilisateurs);

        WebUtils.forward(
                request, response, LIST_VIEW);
    }


    // ========================================
    // Display the creation form
    // ========================================

    private void showNewForm(
            HttpServletRequest request,
            HttpServletResponse response)
            throws ServletException, IOException {

        request.setAttribute(
                "utilisateur", new Utilisateur());

        request.setAttribute("roles", Role.values());

        request.setAttribute("editMode", false);

        WebUtils.forward(
                request, response, FORM_VIEW);
    }


    // ========================================
    // Display user details
    // ========================================

    private void showDetails(
            HttpServletRequest request,
            HttpServletResponse response,
            int actorId)
            throws ServletException, IOException {

        int id = WebUtils.readPositiveInt(
                request, "id");

        Utilisateur user = findUser(id, actorId);

        if (user == null) {

            response.sendError(
                    HttpServletResponse.SC_NOT_FOUND,
                    "User not found.");

            return;
        }

        request.setAttribute("utilisateur", user);

        WebUtils.forward(
                request, response, DETAILS_VIEW);
    }


    // ========================================
    // Display the role editing form
    // ========================================

    private void showEditForm(
            HttpServletRequest request,
            HttpServletResponse response,
            int actorId)
            throws ServletException, IOException {

        int id = WebUtils.readPositiveInt(
                request, "id");

        Utilisateur user = findUser(id, actorId);

        if (user == null) {

            response.sendError(
                    HttpServletResponse.SC_NOT_FOUND,
                    "User not found.");

            return;
        }

        request.setAttribute("utilisateur", user);

        request.setAttribute("roles", Role.values());

        request.setAttribute("editMode", true);

        WebUtils.forward(
                request, response, FORM_VIEW);
    }


    // ========================================
    // Create a new user
    // ========================================

    private void createUser(
            HttpServletRequest request,
            HttpServletResponse response,
            int actorId)
            throws IOException {

        Utilisateur user = new Utilisateur();

        user.setNom(
                WebUtils.readText(request, "nom"));

        user.setPrenom(
                WebUtils.readText(request, "prenom"));

        user.setEmail(
                WebUtils.readText(request, "email"));

        user.setRole(
                WebUtils.readEnum(
                        request, "role", Role.class));

        String password =
                WebUtils.readRawParameter(
                        request, "password");

        utilisateurService.createUser(
                user, password, actorId);

        WebUtils.setFlashMessage(
                request,
                "Utilisateur créé avec succès.");

        WebUtils.redirect(
                request, response, "/utilisateurs");
    }


    // ========================================
    // Update the user role
    // ========================================

    private void updateRole(
            HttpServletRequest request,
            HttpServletResponse response,
            int actorId)
            throws IOException {

        int id = WebUtils.readPositiveInt(
                request, "id");

        Role role = WebUtils.readEnum(
                request, "role", Role.class);

        utilisateurService.changeRole(
                id, role, actorId);

        WebUtils.setFlashMessage(
                request,
                "Rôle modifié avec succès.");

        WebUtils.redirect(
                request, response, "/utilisateurs");
    }


    // ========================================
    // Disable a user
    // ========================================

    private void disableUser(
            HttpServletRequest request,
            HttpServletResponse response,
            int actorId)
            throws IOException {

        int id = WebUtils.readPositiveInt(
                request, "id");

        utilisateurService.disableUser(id, actorId);

        WebUtils.setFlashMessage(
                request,
                "Utilisateur désactivé avec succès.");

        WebUtils.redirect(
                request, response, "/utilisateurs");
    }


    // ========================================
    // Retrieve a user without password hash
    // ========================================

    private Utilisateur findUser(
            int id, int actorId) {

        return utilisateurService.findAll(actorId)
                .stream()
                .filter(user ->
                    user.getIdUtilisateur() == id)
                .findFirst()
                .orElse(null);
    }


    // ========================================
    // Administrator access control
    // ========================================

    private boolean requireAdmin(
            HttpServletRequest request,
            HttpServletResponse response)
            throws IOException {

        SessionUser user =
                WebUtils.getCurrentUser(request);

        if (user == null) {

            WebUtils.redirect(
                    request, response, "/login");

            return false;
        }

        if (user.getRole() != Role.ADMINISTRATEUR) {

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
                "User management data access failed.");

        response.sendError(
                HttpServletResponse.SC_SERVICE_UNAVAILABLE,
                "Service temporarily unavailable.");
    }
}

