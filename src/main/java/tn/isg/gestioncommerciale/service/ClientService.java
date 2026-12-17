/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */

package tn.isg.gestioncommerciale.service;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

import tn.isg.gestioncommerciale.dao.ClientDAO;
import tn.isg.gestioncommerciale.dao.UtilisateurDAO;

import tn.isg.gestioncommerciale.model.Client;
import tn.isg.gestioncommerciale.model.Utilisateur;
import tn.isg.gestioncommerciale.model.Role;

import tn.isg.gestioncommerciale.util.DatabaseConnection;

public class ClientService {

    private final ClientDAO clientDAO = new ClientDAO();

    private final UtilisateurDAO utilisateurDAO =
            new UtilisateurDAO();


    // Retrieve all clients
    public List<Client> findAll() {

        return withConnection(c -> clientDAO.findAll(c));
    }


    // Search clients
    public List<Client> search(String keyword) {

        return withConnection(c ->
                clientDAO.search(c, keyword));
    }


    // Find a client by ID
    public Client findById(int clientId) {

        if (clientId <= 0) {
            throw new BusinessException(
                    "Invalid client ID.");
        }

        return withConnection(c ->
                clientDAO.findById(c, clientId));
    }


    // Create a new client
    public int createClient(Client client, int actorId) {

        return withCommercial(actorId, c -> {

            Client newClient = validateClient(client);

            // New clients are active by default
            newClient.setActif(true);

            return clientDAO.insert(c, newClient);
        });
    }


    // Update an existing client
    public void updateClient(Client client, int actorId) {

        withCommercial(actorId, c -> {

            Client updated = validateClient(client);

            Client existing = requireClient(
                    c, client.getIdClient());

            updated.setIdClient(existing.getIdClient());

            updated.setActif(existing.isActif());

            if (clientDAO.update(c, updated) != 1) {

                throw new BusinessException(
                        "Client update failed.");
            }

            return null;
        });
    }


    // Disable a client without deleting its history
    public void disableClient(int clientId, int actorId) {

        withCommercial(actorId, c -> {

            Client client = requireClient(c, clientId);

            // Nothing to do if already inactive
            if (!client.isActif()) {
                return null;
            }

            if (clientDAO.setActive(
                    c, clientId, false) != 1) {

                throw new BusinessException(
                        "Client deactivation failed.");
            }

            return null;
        });
    }


    // Validate client information
    private Client validateClient(Client client) {

        if (client == null) {

            throw new BusinessException(
                    "Client information is required.");
        }

        String raisonSociale = requiredText(
                client.getRaisonSociale(),
                150, "Company name");

        String adresse = requiredText(
                client.getAdresse(),
                255, "Address");

        String telephone = requiredText(
                client.getTelephone(),
                25, "Phone number");

        String email = optionalText(
                client.getEmail(),
                255, "Email");

        String identifiantFiscal = optionalText(
                client.getIdentifiantFiscal(),
                50, "Fiscal ID");

        // Validate email only when provided
        if (email != null && !email.matches(
                "^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {

            throw new BusinessException(
                    "Invalid email address.");
        }

        // Create a validated object
        Client validated = new Client();

        validated.setRaisonSociale(raisonSociale);
        validated.setAdresse(adresse);
        validated.setTelephone(telephone);
        validated.setEmail(email);
        validated.setIdentifiantFiscal(identifiantFiscal);

        return validated;
    }


    // Validate required text
    private String requiredText(
            String value, int maxLength, String field) {

        if (value == null || value.isBlank()) {

            throw new BusinessException(
                    field + " is required.");
        }

        String normalized = value.strip();

        if (normalized.length() > maxLength) {

            throw new BusinessException(
                    field + " is too long.");
        }

        return normalized;
    }


    // Validate optional text
    private String optionalText(
            String value, int maxLength, String field) {

        if (value == null || value.isBlank()) {
            return null;
        }

        return requiredText(value, maxLength, field);
    }


    // Verify that a client exists
    private Client requireClient(
            Connection c, int clientId)
            throws SQLException {

        if (clientId <= 0) {

            throw new BusinessException(
                    "Invalid client ID.");
        }

        Client client = clientDAO.findById(c, clientId);

        if (client == null) {

            throw new BusinessException(
                    "Client not found.");
        }

        return client;
    }


    // Check commercial permissions
    private void requireCommercial(
            Connection c, int actorId)
            throws SQLException {

        Utilisateur actor =
                utilisateurDAO.findById(c, actorId);

        if (actor == null
                || !actor.isActif()
                || actor.getRole() != Role.COMMERCIAL) {

            throw new BusinessException(
                    "Access denied. Commercial required.");
        }
    }


    // Shared database operation
    @FunctionalInterface
    private interface ClientAction<T> {

        T execute(Connection c) throws SQLException;
    }


    // Execute a read operation
    private <T> T withConnection(
            ClientAction<T> action) {

        try (Connection c =
                DatabaseConnection.getConnection()) {

            return action.execute(c);

        } catch (SQLException e) {

            throw new DataAccessException(
                    "Client retrieval failed.", e);
        }
    }


    // Execute an authorized write operation
    private <T> T withCommercial(
            int actorId, ClientAction<T> action) {

        try (Connection c =
                DatabaseConnection.getConnection()) {

            c.setTransactionIsolation(
                    Connection.TRANSACTION_SERIALIZABLE);

            c.setAutoCommit(false);

            try {

                requireCommercial(c, actorId);

                T result = action.execute(c);

                c.commit();

                return result;

            } catch (SQLException | RuntimeException e) {

                try {

                    c.rollback();

                } catch (SQLException rollbackError) {

                    e.addSuppressed(rollbackError);
                }

                throw e;
            }

        } catch (SQLException e) {

            throw new DataAccessException(
                    "Client management operation failed.", e);
        }
    }
}

