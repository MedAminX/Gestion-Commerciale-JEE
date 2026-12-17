/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */

package tn.isg.gestioncommerciale.util;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.URI;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import tn.isg.gestioncommerciale.model.Role;
import tn.isg.gestioncommerciale.model.SessionUser;

public final class WebUtils {

    private WebUtils() {
    }


    // ========================================
    // Session management
    // ========================================

    public static SessionUser getCurrentUser(
            HttpServletRequest request) {

        HttpSession session = request.getSession(false);

        if (session == null) {
            return null;
        }

        Object attribute =
                session.getAttribute("currentUser");

        return attribute instanceof SessionUser user
                ? user : null;
    }


    public static int getActorId(
            HttpServletRequest request) {

        SessionUser user = getCurrentUser(request);

        if (user == null) {

            throw new IllegalStateException(
                    "Authenticated user required.");
        }

        return user.getIdUtilisateur();
    }


    public static String getHomePath(Role role) {

        return switch (role) {

            case ADMINISTRATEUR -> "/dashboard";
            case COMMERCIAL -> "/commandes";
            case MAGASINIER -> "/livraisons";
            case COMPTABLE -> "/factures";
        };
    }


    // ========================================
    // HTTP parameter management
    // ========================================

    public static String readRawParameter(
            HttpServletRequest request,
            String name) {

        String[] values =
                request.getParameterValues(name);

        if (values == null) {
            return null;
        }

        if (values.length != 1) {

            throw new BadRequestException(
                    "Invalid parameter: " + name);
        }

        return values[0];
    }


    public static String readText(
            HttpServletRequest request,
            String name) {

        String value = readRawParameter(request, name);

        if (value == null || value.isBlank()) {
            return null;
        }

        return value.strip();
    }


    public static String getAction(
            HttpServletRequest request,
            String defaultGetAction) {

        String action =
                readRawParameter(request, "action");

        if (action == null
                && "GET".equals(request.getMethod())) {

            return defaultGetAction;
        }

        if (action == null || action.isBlank()) {

            throw new BadRequestException(
                    "Action is required.");
        }

        return action;
    }


    // ========================================
    // Integer parameters
    // ========================================

    public static int readInt(
            HttpServletRequest request,
            String name) {

        String value = readText(request, name);

        if (value == null) {

            throw new BadRequestException(
                    "Missing parameter: " + name);
        }

        try {

            return Integer.parseInt(value);

        } catch (NumberFormatException e) {

            throw new BadRequestException(
                    "Invalid integer: " + name);
        }
    }


    public static int readPositiveInt(
            HttpServletRequest request,
            String name) {

        int value = readInt(request, name);

        if (value <= 0) {

            throw new BadRequestException(
                    "Positive integer required: " + name);
        }

        return value;
    }


    public static Integer readOptionalPositiveInt(
            HttpServletRequest request,
            String name) {

        if (readText(request, name) == null) {
            return null;
        }

        return readPositiveInt(request, name);
    }


    // ========================================
    // Decimal parameters
    // ========================================

    public static BigDecimal readDecimal(
            HttpServletRequest request,
            String name) {

        String value = readText(request, name);

        if (value == null
                || !value.matches("-?[0-9]+(\\.[0-9]+)?")) {

            throw new BadRequestException(
                    "Invalid decimal: " + name);
        }

        try {

            return new BigDecimal(value);

        } catch (NumberFormatException e) {

            throw new BadRequestException(
                    "Invalid decimal: " + name);
        }
    }


    // ========================================
    // Date parameters
    // ========================================

    public static LocalDate readDate(
            HttpServletRequest request,
            String name) {

        String value = readText(request, name);

        if (value == null
                || !value.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}")) {

            throw new BadRequestException(
                    "Invalid date: " + name);
        }

        try {

            LocalDate date = LocalDate.parse(value);

            if (date.getYear() < 1) {

                throw new BadRequestException(
                        "Invalid date: " + name);
            }

            return date;

        } catch (DateTimeParseException e) {

            throw new BadRequestException(
                    "Invalid date: " + name);
        }
    }


    public static LocalDate readOptionalDate(
            HttpServletRequest request,
            String name) {

        if (readText(request, name) == null) {
            return null;
        }

        return readDate(request, name);
    }


    // ========================================
    // Enum parameters
    // ========================================

    public static <E extends Enum<E>> E readEnum(
            HttpServletRequest request,
            String name,
            Class<E> enumClass) {

        String value = readText(request, name);

        if (value == null) {

            throw new BadRequestException(
                    "Missing parameter: " + name);
        }

        try {

            return Enum.valueOf(enumClass, value);

        } catch (IllegalArgumentException e) {

            throw new BadRequestException(
                    "Invalid value: " + name);
        }
    }


    public static <E extends Enum<E>> E readOptionalEnum(
            HttpServletRequest request,
            String name,
            Class<E> enumClass) {

        if (readText(request, name) == null) {
            return null;
        }

        return readEnum(request, name, enumClass);
    }


    // ========================================
    // Flash message management
    // ========================================

    public static void setFlashMessage(
            HttpServletRequest request,
            String message) {

        HttpSession session = request.getSession(false);

        if (session == null) {

            throw new IllegalStateException(
                    "Session required.");
        }

        session.setAttribute("flashMessage", message);
    }


    public static void consumeFlashMessage(
            HttpServletRequest request) {

        HttpSession session = request.getSession(false);

        if (session == null) {
            return;
        }

        synchronized (session) {

            Object message =
                    session.getAttribute("flashMessage");

            session.removeAttribute("flashMessage");

            if (message instanceof String text) {

                request.setAttribute(
                        "flashMessage", text);
            }
        }
    }


    // ========================================
    // Navigation
    // ========================================

    public static void forward(
            HttpServletRequest request,
            HttpServletResponse response,
            String view)
            throws ServletException, IOException {

        // Accept only internal module JSP paths
        if (view == null
                || !view.matches(
                    "[a-z]+/[a-zA-Z0-9_-]+\\.jsp")) {

            throw new IllegalArgumentException(
                    "Invalid view path.");
        }

        if ("GET".equals(request.getMethod())) {

            consumeFlashMessage(request);
        }

        request.getRequestDispatcher(
                "/WEB-INF/views/" + view
        ).forward(request, response);
    }


    public static void redirect(
            HttpServletRequest request,
            HttpServletResponse response,
            String path)
            throws IOException {

        // Accept only internal application routes
        URI uri = URI.create(path);

        if (uri.isAbsolute()
                || uri.getRawAuthority() != null
                || uri.getRawFragment() != null
                || uri.getRawPath() == null
                || !uri.getRawPath().matches("/[a-z]*")) {

            throw new IllegalArgumentException(
                    "Invalid redirect path.");
        }

        response.sendRedirect(
                request.getContextPath() + path);
    }


    // ========================================
    // HTTP parameter exception
    // ========================================

    public static final class BadRequestException
            extends RuntimeException {

        private static final long serialVersionUID = 1L;

        public BadRequestException(String message) {

            super(message);
        }
    }
    // Escape dynamic HTML content
    public static String escapeHtml(String value) {

        if (value == null) {
            return "";
         }

        return value.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
}
}
