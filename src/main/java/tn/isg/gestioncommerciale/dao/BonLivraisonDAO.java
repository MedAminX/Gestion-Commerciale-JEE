package tn.isg.gestioncommerciale.dao;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import tn.isg.gestioncommerciale.model.BonLivraison;
import tn.isg.gestioncommerciale.model.Client;
import tn.isg.gestioncommerciale.model.Commande;
import tn.isg.gestioncommerciale.model.LigneBL;
import tn.isg.gestioncommerciale.model.LigneCommande;
import tn.isg.gestioncommerciale.model.Produit;
import tn.isg.gestioncommerciale.model.StatutBL;
import tn.isg.gestioncommerciale.model.StatutCommande;

public class BonLivraisonDAO {

    private static final String SELECT_DELIVERIES = """
        SELECT bl.id_bl, bl.numero AS bl_numero, bl.date_bl, bl.statut AS bl_statut,
               o.id_commande, o.numero AS cmd_numero, o.date_commande, o.statut AS cmd_statut,
               cl.id_client, cl.raison_sociale, cl.adresse, cl.telephone,
               cl.email AS client_email, cl.identifiant_fiscal, cl.actif AS client_actif,
               CASE WHEN EXISTS (
                   SELECT 1
                   FROM dbo.LIGNE_FACTURE lf
                   INNER JOIN dbo.LIGNE_BL lb2 ON lf.id_ligne_bl = lb2.id_ligne_bl
                   WHERE lb2.id_bl = bl.id_bl
               ) THEN 1 ELSE 0 END AS is_invoiced
        FROM dbo.BON_LIVRAISON bl
        INNER JOIN dbo.COMMANDE o ON bl.id_commande = o.id_commande
        INNER JOIN dbo.CLIENT cl ON o.id_client = cl.id_client
        """;

    private BonLivraison mapRow(ResultSet rs) throws SQLException {
        Client client = new Client();
        client.setIdClient(rs.getInt("id_client"));
        client.setRaisonSociale(rs.getString("raison_sociale"));
        client.setAdresse(rs.getString("adresse"));
        client.setTelephone(rs.getString("telephone"));
        client.setEmail(rs.getString("client_email"));
        client.setIdentifiantFiscal(rs.getString("identifiant_fiscal"));
        client.setActif(rs.getBoolean("client_actif"));

        Commande commande = new Commande();
        commande.setIdCommande(rs.getInt("id_commande"));
        commande.setNumero(rs.getString("cmd_numero"));
        commande.setDateCommande(rs.getDate("date_commande").toLocalDate());
        commande.setStatut(StatutCommande.valueOf(rs.getString("cmd_statut")));
        commande.setClient(client);

        BonLivraison bl = new BonLivraison();
        bl.setIdBl(rs.getInt("id_bl"));
        bl.setNumero(rs.getString("bl_numero"));
        bl.setDateBl(rs.getDate("date_bl").toLocalDate());
        bl.setStatut(StatutBL.valueOf(rs.getString("bl_statut")));
        bl.setCommande(commande);
        bl.setFacturee(rs.getInt("is_invoiced") == 1);

        return bl;
    }

    private List<BonLivraison> readDeliveries(
            Connection c, String condition, List<Object> parameters)
            throws SQLException {

        List<BonLivraison> list = new ArrayList<>();
        String sql = SELECT_DELIVERIES + condition + " ORDER BY bl.id_bl DESC";

        try (PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 0; i < parameters.size(); i++) {
                ps.setObject(i + 1, parameters.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }

        for (BonLivraison bl : list) {
            bl.setLignes(findLinesByDeliveryId(c, bl.getIdBl()));
        }

        return list;
    }

    public BonLivraison findById(Connection c, int blId) throws SQLException {
        List<BonLivraison> list = readDeliveries(
                c, " WHERE bl.id_bl = ?", List.of(blId));
        return list.isEmpty() ? null : list.get(0);
    }

    public List<BonLivraison> findAll(Connection c) throws SQLException {
        return readDeliveries(c, "", List.of());
    }

    public List<BonLivraison> findByOrderId(Connection c, int orderId)
            throws SQLException {
        return readDeliveries(
                c, " WHERE bl.id_commande = ?", List.of(orderId));
    }

    public List<BonLivraison> findUninvoicedValidatedDeliveries(Connection c)
            throws SQLException {
        String condition = """
            WHERE bl.statut = 'VALIDEE'
              AND NOT EXISTS (
                  SELECT 1
                  FROM dbo.LIGNE_FACTURE lf
                  INNER JOIN dbo.LIGNE_BL lb ON lf.id_ligne_bl = lb.id_ligne_bl
                  WHERE lb.id_bl = bl.id_bl
              )
            """;
        return readDeliveries(c, condition, List.of());
    }

    public List<LigneBL> findLinesByDeliveryId(Connection c, int blId)
            throws SQLException {

        List<LigneBL> lines = new ArrayList<>();
        String sql = """
            SELECT lb.id_ligne_bl, lb.quantite_livree,
                   lc.id_ligne, lc.quantite AS cmd_quantite,
                   lc.prix_unitaire_ht, lc.taux_tva AS line_tva,
                   p.id_produit, p.reference, p.designation,
                   p.prix_ht, p.taux_tva AS product_tva,
                   p.quantite_stock, p.actif
            FROM dbo.LIGNE_BL lb
            INNER JOIN dbo.LIGNE_COMMANDE lc ON lb.id_ligne_commande = lc.id_ligne
            INNER JOIN dbo.PRODUIT p ON lc.id_produit = p.id_produit
            WHERE lb.id_bl = ?
            ORDER BY lb.id_ligne_bl
            """;

        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, blId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Produit product = new Produit();
                    product.setIdProduit(rs.getInt("id_produit"));
                    product.setReference(rs.getString("reference"));
                    product.setDesignation(rs.getString("designation"));
                    product.setPrixHt(rs.getBigDecimal("prix_ht"));
                    product.setTauxTva(rs.getBigDecimal("product_tva"));
                    product.setQuantiteStock(rs.getInt("quantite_stock"));
                    product.setActif(rs.getBoolean("actif"));

                    LigneCommande orderLine = new LigneCommande();
                    orderLine.setIdLigne(rs.getInt("id_ligne"));
                    orderLine.setProduit(product);
                    orderLine.setQuantite(rs.getInt("cmd_quantite"));
                    orderLine.setPrixUnitaireHt(rs.getBigDecimal("prix_unitaire_ht"));
                    orderLine.setTauxTva(rs.getBigDecimal("line_tva"));

                    LigneBL blLine = new LigneBL();
                    blLine.setIdLigneBl(rs.getInt("id_ligne_bl"));
                    blLine.setLigneCommande(orderLine);
                    blLine.setQuantiteLivree(rs.getInt("quantite_livree"));

                    lines.add(blLine);
                }
            }
        }

        return lines;
    }

    public Map<Integer, Integer> findDeliveredQuantitiesByOrderId(
            Connection c, int orderId) throws SQLException {

        Map<Integer, Integer> deliveredByLine = new HashMap<>();
        String sql = """
            SELECT lb.id_ligne_commande,
                   COALESCE(SUM(lb.quantite_livree), 0) AS total_delivered
            FROM dbo.LIGNE_BL lb
            INNER JOIN dbo.BON_LIVRAISON bl ON lb.id_bl = bl.id_bl
            INNER JOIN dbo.LIGNE_COMMANDE lc ON lb.id_ligne_commande = lc.id_ligne
            WHERE lc.id_commande = ?
              AND bl.statut = 'VALIDEE'
            GROUP BY lb.id_ligne_commande
            """;

        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, orderId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    deliveredByLine.put(
                            rs.getInt("id_ligne_commande"),
                            rs.getInt("total_delivered"));
                }
            }
        }

        return deliveredByLine;
    }

    public long nextDeliverySequence(Connection c) throws SQLException {
        String sql = "SELECT NEXT VALUE FOR dbo.SEQ_BON_LIVRAISON";
        try (PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                return rs.getLong(1);
            }
            throw new SQLException("Delivery sequence unavailable.");
        }
    }

    public int insert(Connection c, BonLivraison bl) throws SQLException {
        String sql = """
            INSERT INTO dbo.BON_LIVRAISON (numero, date_bl, statut, id_commande)
            VALUES (?, ?, 'BROUILLON', ?)
            """;

        try (PreparedStatement ps = c.prepareStatement(
                sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, bl.getNumero());
            ps.setDate(2, Date.valueOf(bl.getDateBl()));
            ps.setInt(3, bl.getCommande().getIdCommande());

            if (ps.executeUpdate() != 1) {
                throw new SQLException("Delivery note insertion failed.");
            }
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
            throw new SQLException("Generated delivery note ID not found.");
        }
    }

    public int insertLine(Connection c, int blId, LigneBL line)
            throws SQLException {
        String sql = """
            INSERT INTO dbo.LIGNE_BL (id_bl, id_ligne_commande, quantite_livree)
            VALUES (?, ?, ?)
            """;

        try (PreparedStatement ps = c.prepareStatement(
                sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, blId);
            ps.setInt(2, line.getLigneCommande().getIdLigne());
            ps.setInt(3, line.getQuantiteLivree());

            if (ps.executeUpdate() != 1) {
                throw new SQLException("Delivery line insertion failed.");
            }
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
            throw new SQLException("Generated delivery line ID not found.");
        }
    }

    public int updateStatus(Connection c, int blId, StatutBL newStatus)
            throws SQLException {
        if (newStatus == null || newStatus == StatutBL.BROUILLON) {
            return 0;
        }
        String sql = """
            UPDATE dbo.BON_LIVRAISON
            SET statut = ?
            WHERE id_bl = ?
              AND statut = 'BROUILLON'
            """;

        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, newStatus.name());
            ps.setInt(2, blId);
            return ps.executeUpdate();
        }
    }
}