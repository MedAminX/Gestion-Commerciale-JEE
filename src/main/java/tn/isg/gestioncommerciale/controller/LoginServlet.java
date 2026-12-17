/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */

package tn.isg.gestioncommerciale.controller;

import java.io.IOException;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import tn.isg.gestioncommerciale.filter.CsrfFilter;
import tn.isg.gestioncommerciale.model.SessionUser;
import tn.isg.gestioncommerciale.service.AuthService;
import tn.isg.gestioncommerciale.service.DataAccessException;
import tn.isg.gestioncommerciale.util.WebUtils;

@WebServlet(name = "LoginServlet", urlPatterns = {"/login"})
public class LoginServlet extends HttpServlet {

    private final AuthService authService =
            new AuthService();

    private static final String LOGIN_VIEW =
            "auth/login.jsp";


    // Display the login page
    @Override
    protected void doGet(
            HttpServletRequest request,
            HttpServletResponse response)
            throws ServletException, IOException {

        SessionUser currentUser =
                WebUtils.getCurrentUser(request);

        // Redirect already authenticated users
        if (currentUser != null) {

            WebUtils.redirect(
                    request,
                    response,
                    WebUtils.getHomePath(
                            currentUser.getRole()));

            return;
        }

        WebUtils.forward(
                request, response, LOGIN_VIEW);
    }


    // Process the login form
    @Override
    protected void doPost(
            HttpServletRequest request,
            HttpServletResponse response)
            throws ServletException, IOException {

        HttpSession session =
                request.getSession(false);

        // A valid session is required for CSRF protection
        if (session == null) {

            response.sendError(
                    HttpServletResponse.SC_FORBIDDEN);
            return;
        }

        SessionUser currentUser =
                WebUtils.getCurrentUser(request);

        // Prevent account switching without logout
        if (currentUser != null) {

            WebUtils.redirect(
                    request,
                    response,
                    WebUtils.getHomePath(
                            currentUser.getRole()));

            return;
        }

        try {

            // Read submitted credentials
            String email =
                    WebUtils.readText(request, "email");

            String password =
                    WebUtils.readRawParameter(
                            request, "password");

            // Authenticate the user
            SessionUser user =
                    authService.authenticate(
                            email, password);

            // Reject invalid credentials
            if (user == null) {

                response.setStatus(
                        HttpServletResponse.SC_UNAUTHORIZED);

                request.setAttribute(
                        "errorMessage",
                        "Email ou mot de passe incorrect.");

                WebUtils.forward(
                        request, response, LOGIN_VIEW);

                return;
            }

            // Prevent session fixation
            // Ensure a valid session exists
            session = request.getSession(true);

            // Prevent session fixation
            request.changeSessionId();

            // Remove any previous flash message
            session.removeAttribute("flashMessage");

            // Store the authenticated user
            session.setAttribute("currentUser", user);

            // Renew the CSRF token
            CsrfFilter.renewToken(session);

            // Redirect according to the user's role
            WebUtils.redirect(
                    request,
                    response,
                    WebUtils.getHomePath(user.getRole()));

        } catch (WebUtils.BadRequestException e) {

            response.sendError(
                    HttpServletResponse.SC_BAD_REQUEST,
                    "Invalid login request.");

        } catch (DataAccessException e) {
            e.printStackTrace();

            response.setStatus(
                    HttpServletResponse.SC_SERVICE_UNAVAILABLE);

            request.setAttribute(
                    "errorMessage",
                    "Service temporairement indisponible.");

            WebUtils.forward(
                    request, response, LOGIN_VIEW);
        }
    }
}
