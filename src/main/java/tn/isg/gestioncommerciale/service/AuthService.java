/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */

package tn.isg.gestioncommerciale.service;

import java.sql.Connection;
import java.sql.SQLException;

import tn.isg.gestioncommerciale.dao.UtilisateurDAO;
import tn.isg.gestioncommerciale.model.Utilisateur;
import tn.isg.gestioncommerciale.model.SessionUser;
import tn.isg.gestioncommerciale.util.DatabaseConnection;
import tn.isg.gestioncommerciale.util.PasswordUtils;

public class AuthService {

    private final UtilisateurDAO utilisateurDAO =
            new UtilisateurDAO();

    // Dummy hash for unknown accounts
    private static final String DUMMY_HASH =
            "pbkdf2-sha256$600000$"
            + "AAAAAAAAAAAAAAAAAAAAAA==$"
            + "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=";

    // Authenticate a user
    public SessionUser authenticate(
            String email, String password) {

        // Validate credentials
        if (email == null || email.isBlank()
                || password == null || password.isEmpty()) {

            return null;
        }

        String normalizedEmail = email.strip();

        if (normalizedEmail.length() > 255) {
            return null;
        }

        try (Connection c =
                DatabaseConnection.getConnection()) {

            // Find the user by email
            Utilisateur user = utilisateurDAO.findByEmail(
                    c, normalizedEmail);

            // Reject unknown accounts
            if (user == null) {

                PasswordUtils.verifyPassword(
                        password, DUMMY_HASH);

                return null;
            }

            // Verify the password
            boolean valid = PasswordUtils.verifyPassword(
                    password, user.getPasswordHash());

            // Reject invalid credentials or inactive accounts
            if (!valid || !user.isActif()) {

                return null;
            }

            // Return session data without the password hash
            return new SessionUser(
                    user.getIdUtilisateur(),
                    user.getNom(),
                    user.getPrenom(),
                    user.getEmail(),
                    user.getRole()
            );

        } catch (SQLException | IllegalStateException e) {

            throw new DataAccessException(
                    "Authentication service unavailable.", e);
        }
    }
    
    // Retrieve current session information from the database
    public SessionUser refreshSessionUser(int userId) {

        if (userId <= 0) {
            return null;
        }

        try (Connection c =
                DatabaseConnection.getConnection()) {

            Utilisateur user =
                    utilisateurDAO.findById(c, userId);

            if (user == null || !user.isActif()) {

                return null;
            }

            return new SessionUser(
                    user.getIdUtilisateur(),
                    user.getNom(),
                    user.getPrenom(),
                    user.getEmail(),
                    user.getRole()
            );

        } catch (SQLException | IllegalStateException e) {

            throw new DataAccessException(
                    "Session verification failed.", e);
        }
    }

}
