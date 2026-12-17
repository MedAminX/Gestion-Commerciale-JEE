package tn.isg.gestioncommerciale.service;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

import tn.isg.gestioncommerciale.dao.BonLivraisonDAO;
import tn.isg.gestioncommerciale.dao.DashboardDAO;
import tn.isg.gestioncommerciale.dao.FactureDAO;
import tn.isg.gestioncommerciale.dao.ReglementDAO;
import tn.isg.gestioncommerciale.model.BonLivraison;
import tn.isg.gestioncommerciale.model.DashboardStats;
import tn.isg.gestioncommerciale.model.Facture;
import tn.isg.gestioncommerciale.model.Produit;
import tn.isg.gestioncommerciale.model.Reglement;
import tn.isg.gestioncommerciale.util.DatabaseConnection;

public class DashboardService {

    private final DashboardDAO dashboardDAO = new DashboardDAO();
    private final BonLivraisonDAO bonLivraisonDAO = new BonLivraisonDAO();
    private final FactureDAO factureDAO = new FactureDAO();
    private final ReglementDAO reglementDAO = new ReglementDAO();

    public DashboardStats getDashboardStats() {
        try (Connection c = DatabaseConnection.getConnection()) {
            return dashboardDAO.loadStats(c);
        } catch (SQLException e) {
            throw new DataAccessException(
                    "Error while loading dashboard statistics.", e);
        }
    }

    public List<Produit> getLowStockProducts(int threshold) {
        try (Connection c = DatabaseConnection.getConnection()) {
            return dashboardDAO.findLowStockProducts(c, threshold);
        } catch (SQLException e) {
            throw new DataAccessException(
                    "Error while loading low stock products.", e);
        }
    }

    public List<BonLivraison> getRecentDeliveries(int limit) {
        try (Connection c = DatabaseConnection.getConnection()) {
            List<BonLivraison> all = bonLivraisonDAO.findAll(c);
            return all.size() <= limit ? all : all.subList(0, limit);
        } catch (SQLException e) {
            throw new DataAccessException(
                    "Error while loading recent deliveries.", e);
        }
    }

    public List<Facture> getRecentInvoices(int limit) {
        try (Connection c = DatabaseConnection.getConnection()) {
            List<Facture> all = factureDAO.findAll(c);
            return all.size() <= limit ? all : all.subList(0, limit);
        } catch (SQLException e) {
            throw new DataAccessException(
                    "Error while loading recent invoices.", e);
        }
    }

    public List<Reglement> getRecentPayments(int limit) {
        try (Connection c = DatabaseConnection.getConnection()) {
            List<Reglement> all = reglementDAO.findAll(c);
            return all.size() <= limit ? all : all.subList(0, limit);
        } catch (SQLException e) {
            throw new DataAccessException(
                    "Error while loading recent payments.", e);
        }
    }
}