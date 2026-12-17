package tn.isg.gestioncommerciale.dao;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import tn.isg.gestioncommerciale.model.DashboardStats;
import tn.isg.gestioncommerciale.model.Produit;

public class DashboardDAO {

    public DashboardStats loadStats(Connection c) throws SQLException {
        DashboardStats stats = new DashboardStats();

        loadReferenceCounts(c, stats);
        loadOrderCounts(c, stats);
        loadOrderSalesTotal(c, stats);
        loadDeliveryCounts(c, stats);
        loadInvoiceStats(c, stats);
        loadPaymentStats(c, stats);

        BigDecimal remaining = stats.getMontantTotalFactureTtc()
                .subtract(stats.getMontantTotalEncaisse())
                .setScale(3, RoundingMode.HALF_UP);
        stats.setMontantResteAEncaisser(
                remaining.compareTo(BigDecimal.ZERO) < 0
                        ? BigDecimal.ZERO.setScale(3)
                        : remaining);

        return stats;
    }

    public List<Produit> findLowStockProducts(Connection c, int threshold)
            throws SQLException {
        List<Produit> products = new ArrayList<>();
        String sql = """
            SELECT id_produit, reference, designation, prix_ht, taux_tva, quantite_stock, actif
            FROM dbo.PRODUIT
            WHERE actif = 1 AND quantite_stock <= ?
            ORDER BY quantite_stock ASC, reference ASC
            """;
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, threshold);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Produit p = new Produit();
                    p.setIdProduit(rs.getInt("id_produit"));
                    p.setReference(rs.getString("reference"));
                    p.setDesignation(rs.getString("designation"));
                    p.setPrixHt(rs.getBigDecimal("prix_ht"));
                    p.setTauxTva(rs.getBigDecimal("taux_tva"));
                    p.setQuantiteStock(rs.getInt("quantite_stock"));
                    p.setActif(rs.getBoolean("actif"));
                    products.add(p);
                }
            }
        }
        return products;
    }

    private void loadReferenceCounts(Connection c, DashboardStats stats)
            throws SQLException {
        String sql = """
            SELECT
                (SELECT COUNT(*) FROM dbo.CLIENT WHERE actif = 1) AS active_clients,
                (SELECT COUNT(*) FROM dbo.PRODUIT WHERE actif = 1) AS active_products,
                (SELECT COUNT(*) FROM dbo.PRODUIT WHERE actif = 1 AND quantite_stock <= 5) AS low_stock_products
            """;
        try (PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                stats.setNombreClientsActifs(rs.getInt("active_clients"));
                stats.setNombreProduitsActifs(rs.getInt("active_products"));
                stats.setProduitsStockFaible(rs.getInt("low_stock_products"));
            }
        }
    }

    private void loadOrderCounts(Connection c, DashboardStats stats)
            throws SQLException {
        String sql = """
            SELECT
                COUNT(*) AS total_orders,
                COALESCE(SUM(CASE WHEN statut = 'BROUILLON' THEN 1 ELSE 0 END), 0) AS draft_orders,
                COALESCE(SUM(CASE WHEN statut = 'VALIDEE' THEN 1 ELSE 0 END), 0) AS validated_orders,
                COALESCE(SUM(CASE WHEN statut = 'PARTIELLEMENT_LIVREE' THEN 1 ELSE 0 END), 0) AS partially_delivered_orders,
                COALESCE(SUM(CASE WHEN statut = 'LIVREE' THEN 1 ELSE 0 END), 0) AS delivered_orders,
                COALESCE(SUM(CASE WHEN statut = 'ANNULEE' THEN 1 ELSE 0 END), 0) AS cancelled_orders
            FROM dbo.COMMANDE
            """;
        try (PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                stats.setNombreCommandes(rs.getInt("total_orders"));
                stats.setCommandesBrouillon(rs.getInt("draft_orders"));
                stats.setCommandesValidees(rs.getInt("validated_orders"));
                stats.setCommandesPartiellementLivrees(
                        rs.getInt("partially_delivered_orders"));
                stats.setCommandesLivrees(rs.getInt("delivered_orders"));
                stats.setCommandesAnnulees(rs.getInt("cancelled_orders"));
            }
        }
    }

    private void loadOrderSalesTotal(Connection c, DashboardStats stats)
            throws SQLException {
        String sql = """
            SELECT
                COALESCE(SUM(
                    ROUND(lc.quantite * lc.prix_unitaire_ht, 3)
                    + ROUND(ROUND(lc.quantite * lc.prix_unitaire_ht, 3) * lc.taux_tva / 100.0, 3)
                ), 0.000) AS total_orders_ttc
            FROM dbo.COMMANDE o
            INNER JOIN dbo.LIGNE_COMMANDE lc ON o.id_commande = lc.id_commande
            WHERE o.statut IN ('VALIDEE', 'PARTIELLEMENT_LIVREE', 'LIVREE')
            """;
        try (PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                stats.setMontantCommandesValideesTtc(
                        rs.getBigDecimal("total_orders_ttc"));
            }
        }
    }

    private void loadDeliveryCounts(Connection c, DashboardStats stats)
            throws SQLException {
        String sql = """
            SELECT
                COUNT(*) AS total_deliveries,
                COALESCE(SUM(CASE WHEN statut = 'BROUILLON' THEN 1 ELSE 0 END), 0) AS draft_deliveries,
                COALESCE(SUM(CASE WHEN statut = 'VALIDEE' THEN 1 ELSE 0 END), 0) AS validated_deliveries,
                COALESCE(SUM(CASE WHEN statut = 'ANNULEE' THEN 1 ELSE 0 END), 0) AS cancelled_deliveries
            FROM dbo.BON_LIVRAISON
            """;
        try (PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                stats.setBonsLivraisonBrouillon(rs.getInt("draft_deliveries"));
                stats.setBonsLivraisonValides(rs.getInt("validated_deliveries"));
                stats.setBonsLivraisonAnnules(rs.getInt("cancelled_deliveries"));
            }
        }
    }

    private void loadInvoiceStats(Connection c, DashboardStats stats)
            throws SQLException {
        String sql = """
            SELECT
                COUNT(*) AS total_invoices,
                COALESCE(SUM(CASE WHEN statut = 'NON_REGLEE' THEN 1 ELSE 0 END), 0) AS strictly_unpaid,
                COALESCE(SUM(CASE WHEN statut = 'PARTIELLEMENT_REGLEE' THEN 1 ELSE 0 END), 0) AS partially_paid,
                COALESCE(SUM(CASE WHEN statut = 'REGLEE' THEN 1 ELSE 0 END), 0) AS paid_invoices,
                COALESCE(SUM(montant_ht), 0.000) AS total_ht,
                COALESCE(SUM(montant_tva), 0.000) AS total_tva,
                COALESCE(SUM(montant_ttc), 0.000) AS total_ttc
            FROM dbo.FACTURE
            """;
        try (PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                int strictlyUnpaid = rs.getInt("strictly_unpaid");
                int partiallyPaid = rs.getInt("partially_paid");
                BigDecimal totalTtc = rs.getBigDecimal("total_ttc");

                stats.setTotalFactures(rs.getInt("total_invoices"));
                stats.setFacturesStrictementNonReglees(strictlyUnpaid);
                stats.setFacturesPartiellementReglees(partiallyPaid);
                stats.setFacturesNonReglees(strictlyUnpaid + partiallyPaid);
                stats.setFacturesReglees(rs.getInt("paid_invoices"));

                stats.setMontantTotalFactureHt(rs.getBigDecimal("total_ht"));
                stats.setMontantTotalFactureTva(rs.getBigDecimal("total_tva"));
                stats.setMontantTotalFactureTtc(totalTtc);
                stats.setMontantVentesTtc(totalTtc);
            }
        }
    }

    private void loadPaymentStats(Connection c, DashboardStats stats)
            throws SQLException {
        String sql = """
            SELECT
                COUNT(*) AS total_payments,
                COALESCE(SUM(montant), 0.000) AS total_collected,
                COALESCE(SUM(CASE WHEN mode_reglement = 'ESPECES' THEN montant ELSE 0 END), 0.000) AS sum_especes,
                COALESCE(SUM(CASE WHEN mode_reglement = 'CHEQUE' THEN montant ELSE 0 END), 0.000) AS sum_cheque,
                COALESCE(SUM(CASE WHEN mode_reglement = 'VIREMENT' THEN montant ELSE 0 END), 0.000) AS sum_virement,
                COALESCE(SUM(CASE WHEN mode_reglement = 'AUTRE' THEN montant ELSE 0 END), 0.000) AS sum_autre
            FROM dbo.REGLEMENT
            """;
        try (PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                stats.setReglementsEnregistres(rs.getInt("total_payments"));
                stats.setMontantTotalEncaisse(rs.getBigDecimal("total_collected"));
                stats.setMontantEncaisseEspeces(rs.getBigDecimal("sum_especes"));
                stats.setMontantEncaisseCheque(rs.getBigDecimal("sum_cheque"));
                stats.setMontantEncaisseVirement(rs.getBigDecimal("sum_virement"));
                stats.setMontantEncaisseAutre(rs.getBigDecimal("sum_autre"));
            }
        }
    }
}