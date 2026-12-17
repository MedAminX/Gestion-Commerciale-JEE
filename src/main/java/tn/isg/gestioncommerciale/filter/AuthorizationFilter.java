/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */

package tn.isg.gestioncommerciale.filter;

import java.io.IOException;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import tn.isg.gestioncommerciale.model.Role;
import tn.isg.gestioncommerciale.model.SessionUser;

public class AuthorizationFilter implements Filter {

    @Override
    public void doFilter(
            ServletRequest request,
            ServletResponse response,
            FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest req =
                (HttpServletRequest) request;

        HttpServletResponse resp =
                (HttpServletResponse) response;

        String path = req.getServletPath();

        if (req.getPathInfo() != null) {
            path += req.getPathInfo();
        }

        String method = req.getMethod();

        // Allow public static resources
        if (isPublicResource(path, method)) {

            chain.doFilter(request, response);
            return;
        }

        // Accept only GET and POST for application routes
        if (!"GET".equals(method)
                && !"POST".equals(method)) {

            resp.sendError(
                    HttpServletResponse.SC_METHOD_NOT_ALLOWED);
            return;
        }

        // Login is accessible without authentication
        if ("/login".equals(path)) {

            chain.doFilter(request, response);
            return;
        }

        // Retrieve the authenticated user
        HttpSession session = req.getSession(false);

        Object attribute = session == null
                ? null
                : session.getAttribute("currentUser");

        if (!(attribute instanceof SessionUser user)) {

            resp.sendRedirect(
                    req.getContextPath() + "/login");
            return;
        }

        Role role = user.getRole();

        if (role == null) {

            resp.sendError(
                    HttpServletResponse.SC_FORBIDDEN);
            return;
        }

        // Redirect users to their authorized home page
        if (path.isEmpty()
                || "/".equals(path)
                || "/index.html".equals(path)) {

            if (!"GET".equals(method)) {

                resp.sendError(
                        HttpServletResponse.SC_METHOD_NOT_ALLOWED);
                return;
            }

            redirectToHome(req, resp, role);
            return;
        }

        // Logout is allowed only through POST
        if ("/logout".equals(path)) {

            if ("POST".equals(method)) {

                chain.doFilter(request, response);

            } else {

                resp.setHeader("Allow", "POST");

                resp.sendError(
                        HttpServletResponse.SC_METHOD_NOT_ALLOWED);
            }

            return;
        }

        // Reject ambiguous action parameters
        String[] actions =
                req.getParameterValues("action");

        if (actions != null && actions.length != 1) {

            resp.sendError(
                    HttpServletResponse.SC_BAD_REQUEST);
            return;
        }

        String action = req.getParameter("action");

        // Apply default GET actions
        if (action == null && "GET".equals(method)) {

            action = "/dashboard".equals(path)
                    ? "index"
                    : "list";
        }

        // POST requires an explicit action
        if (action == null || action.isBlank()) {

            resp.sendError(
                    HttpServletResponse.SC_BAD_REQUEST);
            return;
        }

        // Check permissions
        if (!isAllowed(path, method, action, role)) {

            resp.sendError(
                    HttpServletResponse.SC_FORBIDDEN,
                    "Access denied.");
            return;
        }

        // Continue to the next filter
        chain.doFilter(request, response);
    }


    // Check permissions by route, action and role
    private boolean isAllowed(
            String path, String method,
            String action, Role role) {

        boolean get = "GET".equals(method);

        boolean admin = role == Role.ADMINISTRATEUR;
        boolean commercial = role == Role.COMMERCIAL;
        boolean magasinier = role == Role.MAGASINIER;
        boolean comptable = role == Role.COMPTABLE;

        return switch (path) {

            // User management
            case "/utilisateurs" -> admin
                    && (get
                    ? oneOf(action,
                            "list", "details", "new", "edit")
                    : oneOf(action,
                            "create", "update", "disable"));


            // Client management
            case "/clients" -> get
                    ? ((admin || commercial || comptable)
                            && oneOf(action,
                                "list", "search", "details"))
                        || (magasinier
                            && "details".equals(action))
                        || (commercial
                            && oneOf(action, "new", "edit"))
                    : commercial
                        && oneOf(action,
                            "create", "update", "disable");


            // Product management
            case "/produits" -> get
                    ? oneOf(action,
                            "list", "search", "details")
                        || (magasinier
                            && oneOf(action, "new", "edit"))
                    : magasinier
                        && oneOf(action,
                            "create", "update",
                            "disable", "adjustStock");


            // Order management
            case "/commandes" -> get
                    ? oneOf(action,
                            "list", "search", "details")
                        || (commercial
                            && oneOf(action, "new", "edit"))
                    : commercial
                        && oneOf(action,
                            "create", "update",
                            "validate", "cancel");


            // Delivery management
            case "/livraisons" -> get
                    ? oneOf(action, "list", "details")
                        || (magasinier
                            && "new".equals(action))
                    : magasinier
                        && oneOf(action,
                            "create", "validate", "cancel");


            // Invoice management
            case "/factures" -> get
                    ? ((admin || commercial || comptable)
                            && oneOf(action,
                                "list", "search", "details"))
                        || (comptable
                            && "new".equals(action))
                    : comptable
                        && "create".equals(action);


            // Payment management
            case "/reglements" -> get
                    ? ((admin || commercial || comptable)
                            && oneOf(action, "list", "details"))
                        || (comptable
                            && "new".equals(action))
                    : comptable
                        && "create".equals(action);


            // Dashboard
            case "/dashboard" -> admin
                    && get
                    && "index".equals(action);


            // Reject unknown routes
            default -> false;
        };
    }


    // Check whether a value belongs to an allowed list
    private boolean oneOf(
            String value, String... allowedValues) {

        for (String allowed : allowedValues) {

            if (allowed.equals(value)) {
                return true;
            }
        }

        return false;
    }


    // Identify public static resources
    private boolean isPublicResource(
            String path, String method) {

        boolean readOnly = "GET".equals(method)
                || "HEAD".equals(method);

        return readOnly
                && (path.startsWith("/css/")
                || path.startsWith("/js/"));
    }


    // Redirect users according to their role
    private void redirectToHome(
            HttpServletRequest request,
            HttpServletResponse response,
            Role role)
            throws IOException {

        String home = switch (role) {

            case ADMINISTRATEUR -> "/dashboard";
            case COMMERCIAL -> "/commandes";
            case MAGASINIER -> "/livraisons";
            case COMPTABLE -> "/factures";
        };

        response.sendRedirect(
                request.getContextPath() + home);
    }
}
