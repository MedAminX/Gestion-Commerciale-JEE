/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */

package tn.isg.gestioncommerciale.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Date;
import java.sql.Statement;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import tn.isg.gestioncommerciale.model.*;

public class CommandeDAO {

    // Retrieve orders with client and creator information
    private static final String SELECT_ORDERS = """
        SELECT o.id_commande, o.numero,
               o.date_commande, o.statut,
               cl.id_client, cl.raison_sociale,
               cl.adresse, cl.telephone,
               cl.email AS client_email,
               cl.identifiant_fiscal,
               cl.actif AS client_actif,
               u.id_utilisateur, u.nom, u.prenom,
               u.email AS user_email,
               u.role, u.actif AS user_actif
        FROM dbo.COMMANDE o
        INNER JOIN dbo.CLIENT cl
            ON o.id_client = cl.id_client
        INNER JOIN dbo.UTILISATEUR u
            ON o.id_utilisateur = u.id_utilisateur
        """;

    // Convert a database row into an order object
    private Commande mapRow(ResultSet rs)
            throws SQLException {

        Client client = new Client();

        client.setIdClient(rs.getInt("id_client"));
        client.setRaisonSociale(rs.getString("raison_sociale"));
        client.setAdresse(rs.getString("adresse"));
        client.setTelephone(rs.getString("telephone"));
        client.setEmail(rs.getString("client_email"));
        client.setIdentifiantFiscal(
                rs.getString("identifiant_fiscal"));
        client.setActif(rs.getBoolean("client_actif"));

        Utilisateur user = new Utilisateur();

        user.setIdUtilisateur(rs.getInt("id_utilisateur"));
        user.setNom(rs.getString("nom"));
        user.setPrenom(rs.getString("prenom"));
        user.setEmail(rs.getString("user_email"));
        user.setRole(Role.valueOf(rs.getString("role")));
        user.setActif(rs.getBoolean("user_actif"));

        Commande order = new Commande();

        order.setIdCommande(rs.getInt("id_commande"));
        order.setNumero(rs.getString("numero"));

        order.setDateCommande(
                rs.getDate("date_commande").toLocalDate());

        order.setStatut(
                StatutCommande.valueOf(rs.getString("statut")));

        order.setClient(client);
        order.setUtilisateur(user);

        return order;
    }

    // Execute a shared order query
    private List<Commande> readOrders(
            Connection c, String condition,
            List<Object> parameters)
            throws SQLException {

        List<Commande> orders = new ArrayList<>();

        String sql = SELECT_ORDERS + condition
                + " ORDER BY o.id_commande";

        try (PreparedStatement ps =
                c.prepareStatement(sql)) {

            for (int i = 0; i < parameters.size(); i++) {
                ps.setObject(i + 1, parameters.get(i));
            }

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {
                    orders.add(mapRow(rs));
                }
            }
        }

        // Load lines after closing the first ResultSet
        for (Commande order : orders) {

            order.setLignes(findLinesByOrderId(
                    c, order.getIdCommande()));
        }

        return orders;
    }

    // Find an order by ID
    public Commande findById(Connection c, int orderId)
            throws SQLException {

        List<Commande> orders = readOrders(
                c,
                " WHERE o.id_commande = ?",
                List.of(orderId));

        return orders.isEmpty() ? null : orders.get(0);
    }

    // Retrieve all orders
    public List<Commande> findAll(Connection c)
            throws SQLException {

        return readOrders(c, "", List.of());
    }

    // Retrieve a client's orders
    public List<Commande> findByClientId(
            Connection c, int clientId)
            throws SQLException {

        return readOrders(
                c,
                " WHERE o.id_client = ?",
                List.of(clientId));
    }

    // Find validated orders with remaining quantities
    public List<Commande> findDeliverableOrders(Connection c)
            throws SQLException {

        String condition = """
            WHERE o.statut IN (
                'VALIDEE', 'PARTIELLEMENT_LIVREE'
            )
            AND EXISTS (
                SELECT 1
                FROM dbo.LIGNE_COMMANDE lc
                WHERE lc.id_commande = o.id_commande
                  AND lc.quantite > (
                      SELECT COALESCE(
                          SUM(CAST(lb.quantite_livree AS BIGINT)),
                          0
                      )
                      FROM dbo.LIGNE_BL lb
                      INNER JOIN dbo.BON_LIVRAISON bl
                          ON lb.id_bl = bl.id_bl
                      WHERE lb.id_ligne_commande = lc.id_ligne
                        AND bl.statut = 'VALIDEE'
                  )
            )
            """;

        return readOrders(c, condition, List.of());
    }

    // Search orders using optional filters
    public List<Commande> search(
            Connection c, Integer clientId,
            LocalDate startDate, LocalDate endDate,
            StatutCommande status)
            throws SQLException {

        StringBuilder condition =
                new StringBuilder(" WHERE 1 = 1");

        List<Object> parameters = new ArrayList<>();

        if (clientId != null) {
            condition.append(" AND o.id_client = ?");
            parameters.add(clientId);
        }

        if (startDate != null) {
            condition.append(" AND o.date_commande >= ?");
            parameters.add(Date.valueOf(startDate));
        }

        if (endDate != null) {
            condition.append(" AND o.date_commande <= ?");
            parameters.add(Date.valueOf(endDate));
        }

        if (status != null) {
            condition.append(" AND o.statut = ?");
            parameters.add(status.name());
        }

        return readOrders(
                c, condition.toString(), parameters);
    }

    // Retrieve all lines belonging to an order
    public List<LigneCommande> findLinesByOrderId(
            Connection c, int orderId)
            throws SQLException {

        List<LigneCommande> lines = new ArrayList<>();

        String sql = """
            SELECT lc.id_ligne, lc.quantite,
                   lc.prix_unitaire_ht,
                   lc.taux_tva AS line_tva,
                   p.id_produit, p.reference,
                   p.designation, p.prix_ht,
                   p.taux_tva AS product_tva,
                   p.quantite_stock, p.actif
            FROM dbo.LIGNE_COMMANDE lc
            INNER JOIN dbo.PRODUIT p
                ON lc.id_produit = p.id_produit
            WHERE lc.id_commande = ?
            ORDER BY lc.id_ligne
            """;

        try (PreparedStatement ps =
                c.prepareStatement(sql)) {

            ps.setInt(1, orderId);

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {

                    Produit product = new Produit();

                    product.setIdProduit(
                            rs.getInt("id_produit"));

                    product.setReference(
                            rs.getString("reference"));

                    product.setDesignation(
                            rs.getString("designation"));

                    product.setPrixHt(
                            rs.getBigDecimal("prix_ht"));

                    product.setTauxTva(
                            rs.getBigDecimal("product_tva"));

                    product.setQuantiteStock(
                            rs.getInt("quantite_stock"));

                    product.setActif(
                            rs.getBoolean("actif"));

                    LigneCommande line = new LigneCommande();

                    line.setIdLigne(rs.getInt("id_ligne"));
                    line.setProduit(product);
                    line.setQuantite(rs.getInt("quantite"));

                    line.setPrixUnitaireHt(
                            rs.getBigDecimal("prix_unitaire_ht"));

                    line.setTauxTva(
                            rs.getBigDecimal("line_tva"));

                    lines.add(line);
                }
            }
        }

        return lines;
    }
    
    
    // Insert a new draft order
    public int insert(Connection c, Commande order)
            throws SQLException {

        String sql = """
            INSERT INTO dbo.COMMANDE
                (numero, date_commande, statut,
                 id_client, id_utilisateur)
            VALUES (?, ?, 'BROUILLON', ?, ?)
            """;

        try (PreparedStatement ps = c.prepareStatement(
                sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setString(1, order.getNumero());

            ps.setDate(2,
                    Date.valueOf(order.getDateCommande()));

            ps.setInt(3,
                    order.getClient().getIdClient());

            ps.setInt(4,
                    order.getUtilisateur().getIdUtilisateur());

            if (ps.executeUpdate() != 1) {
                throw new SQLException("Order insertion failed.");
            }

            try (ResultSet rs = ps.getGeneratedKeys()) {

                if (rs.next()) {
                    return rs.getInt(1);
                }
            }

            throw new SQLException("Generated order ID not found.");
        }
    }
    
    // Update a draft order without changing its creator
    public int update(Connection c, Commande order)
            throws SQLException {

        String sql = """
            UPDATE dbo.COMMANDE
            SET date_commande = ?,
                id_client = ?
            WHERE id_commande = ?
              AND statut = 'BROUILLON'
            """;

        try (PreparedStatement ps =
                c.prepareStatement(sql)) {

            ps.setDate(1,
                    Date.valueOf(order.getDateCommande()));

            ps.setInt(2,
                    order.getClient().getIdClient());

            ps.setInt(3, order.getIdCommande());

            return ps.executeUpdate();
        }
    }
    
    // Insert a line into a draft order
    public int insertLine(
            Connection c, int orderId,
            LigneCommande line)
            throws SQLException {

        String sql = """
            INSERT INTO dbo.LIGNE_COMMANDE
                (id_commande, id_produit, quantite,
                 prix_unitaire_ht, taux_tva)
            SELECT o.id_commande, ?, ?, ?, ?
            FROM dbo.COMMANDE o
            WHERE o.id_commande = ?
              AND o.statut = 'BROUILLON'
              AND NOT EXISTS (
                  SELECT 1
                  FROM dbo.BON_LIVRAISON bl
                  WHERE bl.id_commande = o.id_commande
              )
            """;

        try (PreparedStatement ps = c.prepareStatement(
                sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setInt(1,
                    line.getProduit().getIdProduit());

            ps.setInt(2, line.getQuantite());

            ps.setBigDecimal(3,
                    line.getPrixUnitaireHt());

            ps.setBigDecimal(4, line.getTauxTva());

            ps.setInt(5, orderId);

            if (ps.executeUpdate() != 1) {
                throw new SQLException("Order line insertion failed.");
            }

            try (ResultSet rs = ps.getGeneratedKeys()) {

                if (rs.next()) {
                    return rs.getInt(1);
                }
            }

            throw new SQLException("Generated line ID not found.");
        }
    }
    
    // Update the order status using allowed transitions
    public int updateStatus(
            Connection c, int orderId,
            StatutCommande status)
            throws SQLException {

        if (status == null) {
            return 0;
        }

        String condition = switch (status) {

            case VALIDEE -> """
                o.statut = 'BROUILLON'
                AND EXISTS (
                    SELECT 1
                    FROM dbo.LIGNE_COMMANDE lc
                    WHERE lc.id_commande = o.id_commande
                )
                """;

            case PARTIELLEMENT_LIVREE ->
                "o.statut IN ('VALIDEE', 'PARTIELLEMENT_LIVREE')";

            case LIVREE ->
                "o.statut IN ('VALIDEE', 'PARTIELLEMENT_LIVREE')";

            case ANNULEE -> """
                o.statut IN ('BROUILLON', 'VALIDEE')
                AND NOT EXISTS (
                    SELECT 1
                    FROM dbo.BON_LIVRAISON bl
                    WHERE bl.id_commande = o.id_commande
                      AND bl.statut = 'VALIDEE'
                )
                """;

            case BROUILLON -> null;
        };

        if (condition == null) {
            return 0;
        }

        String sql = """
            UPDATE o
            SET statut = ?
            FROM dbo.COMMANDE o
            WHERE o.id_commande = ?
              AND
            """ + condition;

        try (PreparedStatement ps =
                c.prepareStatement(sql)) {

            ps.setString(1, status.name());
            ps.setInt(2, orderId);

            return ps.executeUpdate();
        }
    }
    
    // Delete lines from a draft order without deliveries
    public int deleteLinesByOrderId(
            Connection c, int orderId)
            throws SQLException {

        String sql = """
            DELETE lc
            FROM dbo.LIGNE_COMMANDE lc
            INNER JOIN dbo.COMMANDE o
                ON lc.id_commande = o.id_commande
            WHERE o.id_commande = ?
              AND o.statut = 'BROUILLON'
              AND NOT EXISTS (
                  SELECT 1
                  FROM dbo.BON_LIVRAISON bl
                  WHERE bl.id_commande = o.id_commande
              )
            """;

        try (PreparedStatement ps =
                c.prepareStatement(sql)) {

            ps.setInt(1, orderId);

            return ps.executeUpdate();
        }
    }
    
    // Generate the next commercial sequence value
    public long nextOrderSequence(Connection c)
            throws SQLException {

        String sql =
                "SELECT NEXT VALUE FOR dbo.SEQ_COMMANDE";

        try (
            PreparedStatement ps = c.prepareStatement(sql);
            ResultSet rs = ps.executeQuery()
        ) {

            if (rs.next()) {
                return rs.getLong(1);
            }

            throw new SQLException(
                    "Order sequence unavailable.");
        }
    }


    // Lock an order until the end of the transaction
    public boolean lockById(Connection c, int orderId)
            throws SQLException {

        String sql = """
            SELECT id_commande
            FROM dbo.COMMANDE WITH (UPDLOCK, HOLDLOCK)
            WHERE id_commande = ?
            """;

        try (PreparedStatement ps =
                c.prepareStatement(sql)) {

            ps.setInt(1, orderId);

            try (ResultSet rs = ps.executeQuery()) {

                return rs.next();
            }
        }
    }


    // Check whether an order has delivery documents
    public boolean hasDeliveries(
            Connection c, int orderId)
            throws SQLException {

        String sql = """
            SELECT TOP (1) id_bl
            FROM dbo.BON_LIVRAISON
            WHERE id_commande = ?
            """;

        try (PreparedStatement ps =
                c.prepareStatement(sql)) {

            ps.setInt(1, orderId);

            try (ResultSet rs = ps.executeQuery()) {

                return rs.next();
            }
        }
    }


    // Cancel draft deliveries belonging to an order
    public int cancelDraftDeliveries(
            Connection c, int orderId)
            throws SQLException {

        String sql = """
            UPDATE dbo.BON_LIVRAISON
            SET statut = 'ANNULEE'
            WHERE id_commande = ?
              AND statut = 'BROUILLON'
            """;

        try (PreparedStatement ps =
                c.prepareStatement(sql)) {

            ps.setInt(1, orderId);

            return ps.executeUpdate();
        }
    }

}
