package tn.isg.gestioncommerciale.controller;

import java.io.IOException;
import java.util.List;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import tn.isg.gestioncommerciale.service.DataAccessException;
import tn.isg.gestioncommerciale.model.BonLivraison;
import tn.isg.gestioncommerciale.model.DashboardStats;
import tn.isg.gestioncommerciale.model.Facture;
import tn.isg.gestioncommerciale.model.Produit;
import tn.isg.gestioncommerciale.model.Reglement;
import tn.isg.gestioncommerciale.model.SessionUser;
import tn.isg.gestioncommerciale.service.DashboardService;
import tn.isg.gestioncommerciale.util.WebUtils;

@WebServlet("/dashboard")
public class DashboardServlet extends HttpServlet {

    private final DashboardService dashboardService = new DashboardService();

    @Override
    protected void doGet(
            HttpServletRequest request,
            HttpServletResponse response)
            throws ServletException, IOException {

        SessionUser actor = WebUtils.getCurrentUser(request);
        if (actor == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }

        transferFlashMessages(request);

        try {
            DashboardStats stats = dashboardService.getDashboardStats();
            List<Produit> lowStockProducts =
                    dashboardService.getLowStockProducts(5);
            List<BonLivraison> recentDeliveries =
                    dashboardService.getRecentDeliveries(5);
            List<Facture> recentInvoices =
                    dashboardService.getRecentInvoices(5);
            List<Reglement> recentPayments =
                    dashboardService.getRecentPayments(5);

            request.setAttribute("stats", stats);
            request.setAttribute("lowStockProducts", lowStockProducts);
            request.setAttribute("recentDeliveries", recentDeliveries);
            request.setAttribute("recentInvoices", recentInvoices);
            request.setAttribute("recentPayments", recentPayments);

            request.getRequestDispatcher("/WEB-INF/views/dashboard.jsp")
                    .forward(request, response);
        } catch (DataAccessException e) {
            String msg = "Service temporairement indisponible : erreur d'accès à la base de données.";
            request.setAttribute("errorMessage", msg);
            response.sendError(HttpServletResponse.SC_SERVICE_UNAVAILABLE, msg);
        }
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