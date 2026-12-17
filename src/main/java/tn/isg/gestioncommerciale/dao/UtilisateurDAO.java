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

import tn.isg.gestioncommerciale.model.Utilisateur;
import tn.isg.gestioncommerciale.model.Role;

public class UtilisateurDAO {

    // Common columns without sensitive data
    private static final String COLUMNS =
            "id_utilisateur, nom, prenom, email, role, actif";

    // Convert a database row into a Java object
    private Utilisateur mapRow(ResultSet rs)
            throws SQLException {

        Utilisateur user = new Utilisateur();

        user.setIdUtilisateur(
                rs.getInt("id_utilisateur"));

        user.setNom(rs.getString("nom"));

        user.setPrenom(rs.getString("prenom"));

        user.setEmail(rs.getString("email"));

        user.setRole(
                Role.valueOf(rs.getString("role")));

        user.setActif(rs.getBoolean("actif"));

        return user;
    }

    // Find a user by ID
    public Utilisateur findById(
            Connection c, int userId)
            throws SQLException {

        String sql = "SELECT " + COLUMNS
                + " FROM dbo.UTILISATEUR"
                + " WHERE id_utilisateur = ?";

        try (PreparedStatement ps =
                c.prepareStatement(sql)) {

            ps.setInt(1, userId);

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {
                    return mapRow(rs);
                }
            }
        }

        return null;
    }

    // Find a user by email for authentication
    public Utilisateur findByEmail(
            Connection c, String email)
            throws SQLException {

        String sql = "SELECT " + COLUMNS
                + ", password_hash"
                + " FROM dbo.UTILISATEUR"
                + " WHERE email = ?";

        try (PreparedStatement ps =
                c.prepareStatement(sql)) {

            ps.setNString(1, email);

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {

                    Utilisateur user = mapRow(rs);

                    user.setPasswordHash(
                            rs.getString("password_hash"));

                    return user;
                }
            }
        }

        return null;
    }

    // Retrieve all users
    public List<Utilisateur> findAll(Connection c)
            throws SQLException {

        List<Utilisateur> users = new ArrayList<>();

        String sql = "SELECT " + COLUMNS
                + " FROM dbo.UTILISATEUR"
                + " ORDER BY id_utilisateur";

        try (
            PreparedStatement ps =
                    c.prepareStatement(sql);

            ResultSet rs = ps.executeQuery()
        ) {

            while (rs.next()) {
                users.add(mapRow(rs));
            }
        }

        return users;
    }
    
    // Insert a new user and return the generated ID
    public int insert(Connection c, Utilisateur user)
            throws SQLException {

        String sql = """
            INSERT INTO dbo.UTILISATEUR
                (nom, prenom, email, password_hash, role, actif)
            VALUES (?, ?, ?, ?, ?, ?)
            """;

        try (PreparedStatement ps = c.prepareStatement(
                sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setNString(1, user.getNom());
            ps.setNString(2, user.getPrenom());
            ps.setNString(3, user.getEmail());
            ps.setString(4, user.getPasswordHash());
            ps.setString(5, user.getRole().name());
            ps.setBoolean(6, user.isActif());

            int affectedRows = ps.executeUpdate();

            if (affectedRows != 1) {
                throw new SQLException("User insertion failed.");
            }

            try (ResultSet rs = ps.getGeneratedKeys()) {

                if (rs.next()) {
                    return rs.getInt(1);
                }
            }

            throw new SQLException("Generated user ID not found.");
        }
    }
    
    // Update general user information
    public int update(Connection c, Utilisateur user)
            throws SQLException {

        String sql = """
            UPDATE dbo.UTILISATEUR
            SET nom = ?,
                prenom = ?,
                email = ?,
                role = ?
            WHERE id_utilisateur = ?
            """;

        try (PreparedStatement ps =
                c.prepareStatement(sql)) {

            ps.setNString(1, user.getNom());
            ps.setNString(2, user.getPrenom());
            ps.setNString(3, user.getEmail());
            ps.setString(4, user.getRole().name());
            ps.setInt(5, user.getIdUtilisateur());

            return ps.executeUpdate();
        }
    }
    
    // Enable or disable a user account
    public int setActive(
            Connection c, int userId, boolean active)
            throws SQLException {

        String sql = """
            UPDATE dbo.UTILISATEUR
            SET actif = ?
            WHERE id_utilisateur = ?
            """;

        try (PreparedStatement ps =
                c.prepareStatement(sql)) {

            ps.setBoolean(1, active);
            ps.setInt(2, userId);

            return ps.executeUpdate();
        }
    }

}
