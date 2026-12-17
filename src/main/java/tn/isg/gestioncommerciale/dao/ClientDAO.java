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

import tn.isg.gestioncommerciale.model.Client;

public class ClientDAO {

    // Common columns
    private static final String COLUMNS =
            "id_client, raison_sociale, adresse, "
            + "telephone, email, identifiant_fiscal, actif";

    // Convert a database row into a Client object
    private Client mapRow(ResultSet rs)
            throws SQLException {

        Client client = new Client();

        client.setIdClient(rs.getInt("id_client"));

        client.setRaisonSociale(
                rs.getString("raison_sociale"));

        client.setAdresse(rs.getString("adresse"));

        client.setTelephone(rs.getString("telephone"));

        client.setEmail(rs.getString("email"));

        client.setIdentifiantFiscal(
                rs.getString("identifiant_fiscal"));

        client.setActif(rs.getBoolean("actif"));

        return client;
    }

    // Find a client by ID
    public Client findById(Connection c, int clientId)
            throws SQLException {

        String sql = "SELECT " + COLUMNS
                + " FROM dbo.CLIENT"
                + " WHERE id_client = ?";

        try (PreparedStatement ps =
                c.prepareStatement(sql)) {

            ps.setInt(1, clientId);

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {
                    return mapRow(rs);
                }
            }
        }

        return null;
    }

    // Retrieve all clients
    public List<Client> findAll(Connection c)
            throws SQLException {

        List<Client> clients = new ArrayList<>();

        String sql = "SELECT " + COLUMNS
                + " FROM dbo.CLIENT"
                + " ORDER BY id_client";

        try (
            PreparedStatement ps =
                    c.prepareStatement(sql);

            ResultSet rs = ps.executeQuery()
        ) {

            while (rs.next()) {
                clients.add(mapRow(rs));
            }
        }

        return clients;
    }

    // Search clients by keyword
    public List<Client> search(
            Connection c, String keyword)
            throws SQLException {

        if (keyword == null || keyword.isBlank()) {
            return findAll(c);
        }

        List<Client> clients = new ArrayList<>();

        String sql = "SELECT " + COLUMNS
                + " FROM dbo.CLIENT"
                + " WHERE raison_sociale LIKE ? ESCAPE '~'"
                + " OR telephone LIKE ? ESCAPE '~'"
                + " OR email LIKE ? ESCAPE '~'"
                + " OR identifiant_fiscal LIKE ? ESCAPE '~'"
                + " ORDER BY id_client";

        String escapedKeyword = keyword.strip()
                .replace("~", "~~")
                .replace("%", "~%")
                .replace("_", "~_")
                .replace("[", "~[");

        String pattern = "%" + escapedKeyword + "%";

        try (PreparedStatement ps =
                c.prepareStatement(sql)) {

            ps.setNString(1, pattern);
            ps.setString(2, pattern);
            ps.setNString(3, pattern);
            ps.setString(4, pattern);

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {
                    clients.add(mapRow(rs));
                }
            }
        }

        return clients;
    }

    // Insert a new client
    public int insert(Connection c, Client client)
            throws SQLException {

        String sql = """
            INSERT INTO dbo.CLIENT
                (raison_sociale, adresse, telephone,
                 email, identifiant_fiscal, actif)
            VALUES (?, ?, ?, ?, ?, ?)
            """;

        try (PreparedStatement ps = c.prepareStatement(
                sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setNString(1, client.getRaisonSociale());
            ps.setNString(2, client.getAdresse());
            ps.setString(3, client.getTelephone());
            ps.setNString(4, client.getEmail());
            ps.setString(5, client.getIdentifiantFiscal());
            ps.setBoolean(6, client.isActif());

            int affectedRows = ps.executeUpdate();

            if (affectedRows != 1) {
                throw new SQLException("Client insertion failed.");
            }

            try (ResultSet rs = ps.getGeneratedKeys()) {

                if (rs.next()) {
                    return rs.getInt(1);
                }
            }

            throw new SQLException("Generated client ID not found.");
        }
    }

    // Update general client information
    public int update(Connection c, Client client)
            throws SQLException {

        String sql = """
            UPDATE dbo.CLIENT
            SET raison_sociale = ?,
                adresse = ?,
                telephone = ?,
                email = ?,
                identifiant_fiscal = ?
            WHERE id_client = ?
            """;

        try (PreparedStatement ps =
                c.prepareStatement(sql)) {

            ps.setNString(1, client.getRaisonSociale());
            ps.setNString(2, client.getAdresse());
            ps.setString(3, client.getTelephone());
            ps.setNString(4, client.getEmail());
            ps.setString(5, client.getIdentifiantFiscal());
            ps.setInt(6, client.getIdClient());

            return ps.executeUpdate();
        }
    }

    // Enable or disable a client
    public int setActive(
            Connection c, int clientId, boolean active)
            throws SQLException {

        String sql = """
            UPDATE dbo.CLIENT
            SET actif = ?
            WHERE id_client = ?
            """;

        try (PreparedStatement ps =
                c.prepareStatement(sql)) {

            ps.setBoolean(1, active);
            ps.setInt(2, clientId);

            return ps.executeUpdate();
        }
    }
}
