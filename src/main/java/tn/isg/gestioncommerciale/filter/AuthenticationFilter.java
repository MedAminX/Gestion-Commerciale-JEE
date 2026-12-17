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

import tn.isg.gestioncommerciale.model.SessionUser;
import tn.isg.gestioncommerciale.service.AuthService;
import tn.isg.gestioncommerciale.service.DataAccessException;

public class AuthenticationFilter implements Filter {

    private final AuthService authService =
            new AuthService();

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

        // Allow access to the login page
        if ("/login".equals(path)) {

            resp.setHeader("Cache-Control", "no-store");

            chain.doFilter(request, response);

            return;
        }

        // Allow public static resources
        if (isPublicResource(path, req.getMethod())) {

            chain.doFilter(request, response);

            return;
        }

        // Prevent caching of protected pages
        resp.setHeader("Cache-Control", "no-store");

        // Retrieve the existing session
        HttpSession session = req.getSession(false);

        if (session == null) {

            redirectToLogin(req, resp);

            return;
        }

        // Retrieve the authenticated user
        Object attribute =
                session.getAttribute("currentUser");

        if (!(attribute instanceof SessionUser)) {

            session.invalidate();

            redirectToLogin(req, resp);

            return;
        }

        SessionUser currentUser =
                (SessionUser) attribute;

        SessionUser refreshedUser;

        try {

            // Verify current account information
            refreshedUser =
                    authService.refreshSessionUser(
                            currentUser.getIdUtilisateur());

        } catch (DataAccessException e) {

            resp.sendError(
                    HttpServletResponse.SC_SERVICE_UNAVAILABLE,
                    "Authentication service unavailable.");

            return;
        }

        // Reject deleted or inactive accounts
        if (refreshedUser == null) {

            session.invalidate();

            redirectToLogin(req, resp);

            return;
        }

        // Require a new login if the role has changed
        if (currentUser.getRole()
                != refreshedUser.getRole()) {

            session.invalidate();

            redirectToLogin(req, resp);

            return;
        }

        // Refresh session information
        session.setAttribute(
                "currentUser", refreshedUser);

        // Continue to the next filter
        chain.doFilter(request, response);
    }


    // Identify public static resources
    private boolean isPublicResource(
            String path, String method) {

        boolean readOnly =
                "GET".equals(method)
                || "HEAD".equals(method);

        return readOnly
                && (path.startsWith("/css/")
                || path.startsWith("/js/"));
    }


    // Redirect unauthenticated users to login
    private void redirectToLogin(
            HttpServletRequest request,
            HttpServletResponse response)
            throws IOException {

        response.sendRedirect(
                request.getContextPath() + "/login");
    }
}
