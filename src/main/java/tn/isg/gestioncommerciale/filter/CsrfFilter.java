/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */

package tn.isg.gestioncommerciale.filter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

public class CsrfFilter implements Filter {

    private static final String TOKEN_NAME = "csrfToken";

    private static final int TOKEN_BYTES = 32;

    private static final int TOKEN_LENGTH = 43;

    private static final SecureRandom RANDOM =
            new SecureRandom();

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

        String method = req.getMethod();

        String path = req.getServletPath();

        if (req.getPathInfo() != null) {
            path += req.getPathInfo();
        }

        // Allow public static resources
        if (isPublicResource(path, method)) {

            chain.doFilter(request, response);
            return;
        }

        // Prepare the token for GET requests
        if ("GET".equals(method)) {

            HttpSession session =
                    req.getSession(false);

            // Create a session for the login form
            if (session == null && "/login".equals(path)) {

                session = req.getSession(true);
            }

            if (session != null) {

                synchronized (session) {

                    Object token =
                            session.getAttribute(TOKEN_NAME);

                    if (!(token instanceof String value)
                            || value.length() != TOKEN_LENGTH) {

                        renewToken(session);
                    }
                }
            }

            chain.doFilter(request, response);
            return;
        }

        // Reject unsupported HTTP methods
        if (!"POST".equals(method)) {

            resp.sendError(
                    HttpServletResponse.SC_METHOD_NOT_ALLOWED);
            return;
        }

        // Retrieve the existing session
        HttpSession session = req.getSession(false);

        if (session == null) {

            reject(resp);
            return;
        }

        // Retrieve the expected token
        Object attribute =
                session.getAttribute(TOKEN_NAME);

        if (!(attribute instanceof String expectedToken)) {

            reject(resp);
            return;
        }

        // Retrieve the token submitted by the form
        String[] submittedTokens =
                req.getParameterValues(TOKEN_NAME);

        // Reject missing or duplicate parameters
        if (submittedTokens == null
                || submittedTokens.length != 1) {

            reject(resp);
            return;
        }

        String submittedToken = submittedTokens[0];

        // Verify token lengths
        if (submittedToken == null
                || submittedToken.length() != TOKEN_LENGTH
                || expectedToken.length() != TOKEN_LENGTH) {

            reject(resp);
            return;
        }

        // Compare tokens securely
        boolean valid = MessageDigest.isEqual(
                expectedToken.getBytes(StandardCharsets.UTF_8),
                submittedToken.getBytes(StandardCharsets.UTF_8)
        );

        if (!valid) {

            reject(resp);
            return;
        }

        // Continue to the servlet
        chain.doFilter(request, response);
    }


    // Generate and store a new secure token
    public static void renewToken(HttpSession session) {

        byte[] bytes = new byte[TOKEN_BYTES];

        RANDOM.nextBytes(bytes);

        String token = Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(bytes);

        session.setAttribute(TOKEN_NAME, token);
    }


    // Reject invalid CSRF tokens
    private void reject(HttpServletResponse response)
            throws IOException {

        response.sendError(
                HttpServletResponse.SC_FORBIDDEN,
                "Invalid CSRF token.");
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
}
