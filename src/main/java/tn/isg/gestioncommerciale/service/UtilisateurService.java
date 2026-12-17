/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */

package tn.isg.gestioncommerciale.service;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

import tn.isg.gestioncommerciale.dao.UtilisateurDAO;
import tn.isg.gestioncommerciale.model.Utilisateur;
import tn.isg.gestioncommerciale.model.Role;
import tn.isg.gestioncommerciale.util.DatabaseConnection;
import tn.isg.gestioncommerciale.util.PasswordUtils;

public class UtilisateurService {

    private final UtilisateurDAO utilisateurDAO =
            new UtilisateurDAO();

    // Retrieve all users
    public List<Utilisateur> findAll(int actorId) {

        return withAdmin(actorId, c ->
                utilisateurDAO.findAll(c));
    }

    // Create a new user
    public int createUser(
            Utilisateur user, String password, int actorId) {

        return withAdmin(actorId, c -> {

            if (user == null) {
                throw new BusinessException(
                        "User information is required.");
            }

            String nom = requiredText(
                    user.getNom(), 100, "Last name");

            String prenom = requiredText(
                    user.getPrenom(), 100, "First name");

            String email = requiredText(
                    user.getEmail(), 255, "Email");

            if (!email.matches(
                    "^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {

                throw new BusinessException(
                        "Invalid email address.");
            }

            if (user.getRole() == null) {
                throw new BusinessException(
                        "A role is required.");
            }

            validatePassword(password);

            // Check email uniqueness
            if (utilisateurDAO.findByEmail(c, email) != null) {

                throw new BusinessException(
                        "Email already exists.");
            }

            // Create a new object with validated data
            Utilisateur newUser = new Utilisateur();

            newUser.setNom(nom);
            newUser.setPrenom(prenom);
            newUser.setEmail(email);
            newUser.setRole(user.getRole());
            newUser.setActif(true);

            // Store only the password hash
            try {

                newUser.setPasswordHash(
                        PasswordUtils.hashPassword(password));

            } catch (IllegalStateException e) {

                throw new DataAccessException(
                        "Password processing failed.", e);
            }

            try {

                return utilisateurDAO.insert(c, newUser);

            } catch (SQLException e) {

                // SQL Server duplicate key errors
                if (e.getErrorCode() == 2601
                        || e.getErrorCode() == 2627) {

                    throw new BusinessException(
                            "Email already exists.");
                }

                throw e;
            }
        });
    }

    // Change a user's role
    public void changeRole(
            int userId, Role role, int actorId) {

        withAdmin(actorId, c -> {

            if (role == null) {
                throw new BusinessException(
                        "A role is required.");
            }

            Utilisateur user = requireUser(c, userId);

            // Prevent administrators from removing
            // their own administrator role
            if (userId == actorId
                    && role != Role.ADMINISTRATEUR) {

                throw new BusinessException(
                        "You cannot remove your own administrator role.");
            }

            if (user.getRole() == role) {
                return null;
            }

            user.setRole(role);

            if (utilisateurDAO.update(c, user) != 1) {

                throw new BusinessException(
                        "Role update failed.");
            }

            return null;
        });
    }

    // Disable a user account
    public void disableUser(int userId, int actorId) {

        withAdmin(actorId, c -> {

            if (userId == actorId) {

                throw new BusinessException(
                        "You cannot disable your own account.");
            }

            Utilisateur user = requireUser(c, userId);

            if (!user.isActif()) {
                return null;
            }

            if (utilisateurDAO.setActive(
                    c, userId, false) != 1) {

                throw new BusinessException(
                        "Account deactivation failed.");
            }

            return null;
        });
    }

    // Verify that a user exists
    private Utilisateur requireUser(
            Connection c, int userId)
            throws SQLException {

        if (userId <= 0) {

            throw new BusinessException(
                    "Invalid user ID.");
        }

        Utilisateur user =
                utilisateurDAO.findById(c, userId);

        if (user == null) {

            throw new BusinessException(
                    "User not found.");
        }

        return user;
    }

    // Verify administrator permissions
    private void requireAdmin(
            Connection c, int actorId)
            throws SQLException {

        Utilisateur actor =
                utilisateurDAO.findById(c, actorId);

        if (actor == null
                || !actor.isActif()
                || actor.getRole() != Role.ADMINISTRATEUR) {

            throw new BusinessException(
                    "Access denied. Administrator required.");
        }
    }

    // Validate required text fields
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

    // Validate new passwords
    private void validatePassword(String password) {

        if (password == null
                || password.isBlank()
                || password.length() < 12
                || password.length() > 128) {

            throw new BusinessException(
                    "Password must contain 12 to 128 characters.");
        }
    }

    // Shared database operation
    @FunctionalInterface
    private interface AdminAction<T> {

        T execute(Connection c) throws SQLException;
    }

    // Execute an authorized operation in a transaction
    private <T> T withAdmin(
            int actorId, AdminAction<T> action) {

        try (Connection c =
                DatabaseConnection.getConnection()) {

            c.setTransactionIsolation(
                    Connection.TRANSACTION_SERIALIZABLE);

            c.setAutoCommit(false);

            try {

                requireAdmin(c, actorId);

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
                    "User management operation failed.", e);
        }
    }
}

