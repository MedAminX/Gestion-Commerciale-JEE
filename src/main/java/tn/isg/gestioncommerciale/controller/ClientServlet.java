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

import tn.isg.gestioncommerciale.model.Client;
import tn.isg.gestioncommerciale.model.Role;
import tn.isg.gestioncommerciale.model.SessionUser;

import tn.isg.gestioncommerciale.service.ClientService;
import tn.isg.gestioncommerciale.service.BusinessException;
import tn.isg.gestioncommerciale.service.DataAccessException;

import tn.isg.gestioncommerciale.util.WebUtils;

@WebServlet(
    name = "ClientServlet",
    urlPatterns = {"/clients"}
)
public class ClientServlet extends HttpServlet {

    private final ClientService clientService =
            new ClientService();

    private static final String LIST_VIEW =
            "clients/list.jsp";

    private static final String FORM_VIEW =
            "clients/form.jsp";

    private static final String DETAILS_VIEW =
            "clients/details.jsp";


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
                    searchClients(request, response);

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
                    createClient(request, response, actorId);

                case "update" ->
                    updateClient(request, response, actorId);

                case "disable" ->
                    disableClient(request, response, actorId);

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
    // Display all clients
    // ========================================

    private void showList(
            HttpServletRequest request,
            HttpServletResponse response)
            throws ServletException, IOException {

        List<Client> clients =
                clientService.findAll();

        request.setAttribute("clients", clients);

        WebUtils.forward(
                request, response, LIST_VIEW);
    }


    // ========================================
    // Search clients
    // ========================================

    private void searchClients(
            HttpServletRequest request,
            HttpServletResponse response)
            throws ServletException, IOException {

        String keyword =
                WebUtils.readText(request, "keyword");

        List<Client> clients =
                clientService.search(keyword);

        request.setAttribute("clients", clients);

        request.setAttribute("keyword", keyword);

        WebUtils.forward(
                request, response, LIST_VIEW);
    }


    // ========================================
    // Display client details
    // ========================================

    private void showDetails(
            HttpServletRequest request,
            HttpServletResponse response)
            throws ServletException, IOException {

        int id = WebUtils.readPositiveInt(
                request, "id");

        Client client =
                clientService.findById(id);

        if (client == null) {

            response.sendError(
                    HttpServletResponse.SC_NOT_FOUND,
                    "Client not found.");

            return;
        }

        request.setAttribute("client", client);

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

        request.setAttribute("client", new Client());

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

        Client client =
                clientService.findById(id);

        if (client == null) {

            response.sendError(
                    HttpServletResponse.SC_NOT_FOUND,
                    "Client not found.");

            return;
        }

        request.setAttribute("client", client);

        request.setAttribute("editMode", true);

        WebUtils.forward(
                request, response, FORM_VIEW);
    }


    // ========================================
    // Create a client
    // ========================================

    private void createClient(
            HttpServletRequest request,
            HttpServletResponse response,
            int actorId)
            throws IOException {

        Client client = readClient(request);

        clientService.createClient(client, actorId);

        WebUtils.setFlashMessage(
                request, "Client créé avec succès.");

        WebUtils.redirect(
                request, response, "/clients");
    }


    // ========================================
    // Update a client
    // ========================================

    private void updateClient(
            HttpServletRequest request,
            HttpServletResponse response,
            int actorId)
            throws IOException {

        int id = WebUtils.readPositiveInt(
                request, "id");

        Client client = readClient(request);

        client.setIdClient(id);

        clientService.updateClient(client, actorId);

        WebUtils.setFlashMessage(
                request, "Client modifié avec succès.");

        WebUtils.redirect(
                request, response, "/clients");
    }


    // ========================================
    // Disable a client
    // ========================================

    private void disableClient(
            HttpServletRequest request,
            HttpServletResponse response,
            int actorId)
            throws IOException {

        int id = WebUtils.readPositiveInt(
                request, "id");

        clientService.disableClient(id, actorId);

        WebUtils.setFlashMessage(
                request, "Client désactivé avec succès.");

        WebUtils.redirect(
                request, response, "/clients");
    }


    // ========================================
    // Read client form parameters
    // ========================================

    private Client readClient(
            HttpServletRequest request) {

        Client client = new Client();

        client.setRaisonSociale(
                WebUtils.readText(request, "raisonSociale"));

        client.setAdresse(
                WebUtils.readText(request, "adresse"));

        client.setTelephone(
                WebUtils.readText(request, "telephone"));

        client.setEmail(
                WebUtils.readText(request, "email"));

        client.setIdentifiantFiscal(
                WebUtils.readText(
                        request, "identifiantFiscal"));

        return client;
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

                case "list", "search" ->
                    role == Role.ADMINISTRATEUR
                    || role == Role.COMMERCIAL
                    || role == Role.COMPTABLE;

                case "details" ->
                    role != null;

                case "new", "edit" ->
                    role == Role.COMMERCIAL;

                default -> false;
            };

        } else if ("POST".equals(request.getMethod())) {

            allowed = role == Role.COMMERCIAL
                    && switch (action) {

                        case "create", "update", "disable" ->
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
                "Client management data access failed.");

        response.sendError(
                HttpServletResponse.SC_SERVICE_UNAVAILABLE,
                "Service temporarily unavailable.");
    }
}
