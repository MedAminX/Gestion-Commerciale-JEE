/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */

package tn.isg.gestioncommerciale.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import java.util.ArrayList;
import java.util.List;

import tn.isg.gestioncommerciale.model.Produit;

public class ProduitDAO {

    // Common columns
    private static final String COLUMNS =
            "id_produit, reference, designation, prix_ht, "
            + "taux_tva, quantite_stock, actif";

    // Convert a database row into a product object
    private Produit mapRow(ResultSet rs)
            throws SQLException {

        Produit product = new Produit();

        product.setIdProduit(rs.getInt("id_produit"));
        product.setReference(rs.getString("reference"));
        product.setDesignation(rs.getString("designation"));
        product.setPrixHt(rs.getBigDecimal("prix_ht"));
        product.setTauxTva(rs.getBigDecimal("taux_tva"));
        product.setQuantiteStock(rs.getInt("quantite_stock"));
        product.setActif(rs.getBoolean("actif"));

        return product;
    }

    // Find a product by ID
    public Produit findById(Connection c, int productId)
            throws SQLException {

        String sql = "SELECT " + COLUMNS
                + " FROM dbo.PRODUIT"
                + " WHERE id_produit = ?";

        try (PreparedStatement ps =
                c.prepareStatement(sql)) {

            ps.setInt(1, productId);

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {
                    return mapRow(rs);
                }
            }
        }

        return null;
    }

    // Retrieve all products
    public List<Produit> findAll(Connection c)
            throws SQLException {

        List<Produit> products = new ArrayList<>();

        String sql = "SELECT " + COLUMNS
                + " FROM dbo.PRODUIT"
                + " ORDER BY id_produit";

        try (
            PreparedStatement ps = c.prepareStatement(sql);
            ResultSet rs = ps.executeQuery()
        ) {

            while (rs.next()) {
                products.add(mapRow(rs));
            }
        }

        return products;
    }

    // Search products by reference or designation
    public List<Produit> search(
            Connection c, String keyword)
            throws SQLException {

        if (keyword == null || keyword.isBlank()) {
            return findAll(c);
        }

        List<Produit> products = new ArrayList<>();

        String sql = "SELECT " + COLUMNS
                + " FROM dbo.PRODUIT"
                + " WHERE reference LIKE ? ESCAPE '~'"
                + " OR designation LIKE ? ESCAPE '~'"
                + " ORDER BY id_produit";

        String escapedKeyword = keyword.strip()
                .replace("~", "~~")
                .replace("%", "~%")
                .replace("_", "~_")
                .replace("[", "~[");

        String pattern = "%" + escapedKeyword + "%";

        try (PreparedStatement ps =
                c.prepareStatement(sql)) {

            ps.setNString(1, pattern);
            ps.setNString(2, pattern);

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {
                    products.add(mapRow(rs));
                }
            }
        }

        return products;
    }

    // Insert a new product
    public int insert(Connection c, Produit product)
            throws SQLException {

        String sql = """
            INSERT INTO dbo.PRODUIT
                (reference, designation, prix_ht,
                 taux_tva, quantite_stock, actif)
            VALUES (?, ?, ?, ?, ?, ?)
            """;

        try (PreparedStatement ps = c.prepareStatement(
                sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setString(1, product.getReference());
            ps.setNString(2, product.getDesignation());
            ps.setBigDecimal(3, product.getPrixHt());
            ps.setBigDecimal(4, product.getTauxTva());
            ps.setInt(5, product.getQuantiteStock());
            ps.setBoolean(6, product.isActif());

            if (ps.executeUpdate() != 1) {
                throw new SQLException("Product insertion failed.");
            }

            try (ResultSet rs = ps.getGeneratedKeys()) {

                if (rs.next()) {
                    return rs.getInt(1);
                }
            }

            throw new SQLException("Generated product ID not found.");
        }
    }

    // Update catalog information without changing stock
    public int update(Connection c, Produit product)
            throws SQLException {

        String sql = """
            UPDATE dbo.PRODUIT
            SET reference = ?,
                designation = ?,
                prix_ht = ?,
                taux_tva = ?
            WHERE id_produit = ?
            """;

        try (PreparedStatement ps =
                c.prepareStatement(sql)) {

            ps.setString(1, product.getReference());
            ps.setNString(2, product.getDesignation());
            ps.setBigDecimal(3, product.getPrixHt());
            ps.setBigDecimal(4, product.getTauxTva());
            ps.setInt(5, product.getIdProduit());

            return ps.executeUpdate();
        }
    }

    // Enable or disable a product
    public int setActive(
            Connection c, int productId, boolean active)
            throws SQLException {

        String sql = """
            UPDATE dbo.PRODUIT
            SET actif = ?
            WHERE id_produit = ?
            """;

        try (PreparedStatement ps =
                c.prepareStatement(sql)) {

            ps.setBoolean(1, active);
            ps.setInt(2, productId);

            return ps.executeUpdate();
        }
    }

    // Decrease stock during delivery validation
    public int decreaseStock(
            Connection c, int productId, int quantity)
            throws SQLException {

        if (quantity <= 0) {
            return 0;
        }

        String sql = """
            UPDATE dbo.PRODUIT
            SET quantite_stock = quantite_stock - ?
            WHERE id_produit = ?
              AND quantite_stock >= ?
            """;

        try (PreparedStatement ps =
                c.prepareStatement(sql)) {

            ps.setInt(1, quantity);
            ps.setInt(2, productId);
            ps.setInt(3, quantity);

            return ps.executeUpdate();
        }
    }

    // Adjust stock without exceeding the SQL INT range
    public int adjustStock(
            Connection c, int productId, int delta)
            throws SQLException {

        if (delta == 0) {
            return 0;
        }

        String sql = """
            UPDATE dbo.PRODUIT
            SET quantite_stock =
                CAST(quantite_stock AS BIGINT) + ?
            WHERE id_produit = ?
              AND CAST(quantite_stock AS BIGINT) + ?
                  BETWEEN 0 AND 2147483647
            """;

        try (PreparedStatement ps =
                c.prepareStatement(sql)) {

            ps.setInt(1, delta);
            ps.setInt(2, productId);
            ps.setInt(3, delta);

            return ps.executeUpdate();
        }
    }
}
