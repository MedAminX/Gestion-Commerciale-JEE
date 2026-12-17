/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */

package tn.isg.gestioncommerciale.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

import tn.isg.gestioncommerciale.dao.ProduitDAO;
import tn.isg.gestioncommerciale.dao.UtilisateurDAO;

import tn.isg.gestioncommerciale.model.Produit;
import tn.isg.gestioncommerciale.model.Utilisateur;
import tn.isg.gestioncommerciale.model.Role;

import tn.isg.gestioncommerciale.util.DatabaseConnection;

public class ProduitService {

    private final ProduitDAO produitDAO =
            new ProduitDAO();

    private final UtilisateurDAO utilisateurDAO =
            new UtilisateurDAO();

    private static final BigDecimal MAX_PRICE =
            new BigDecimal("999999999999999.999");

    private static final BigDecimal MAX_TVA =
            new BigDecimal("100.00");


    // Retrieve all products
    public List<Produit> findAll() {

        return withConnection(c -> produitDAO.findAll(c));
    }


    // Search products
    public List<Produit> search(String keyword) {

        return withConnection(c ->
                produitDAO.search(c, keyword));
    }


    // Find a product by ID
    public Produit findById(int productId) {

        if (productId <= 0) {

            throw new BusinessException(
                    "Invalid product ID.");
        }

        return withConnection(c ->
                produitDAO.findById(c, productId));
    }


    // Create a new product
    public int createProduct(
            Produit product, int actorId) {

        return withMagasinier(actorId, c -> {

            Produit validated = validateProduct(product);

            if (product.getQuantiteStock() < 0) {

                throw new BusinessException(
                        "Initial stock cannot be negative.");
            }

            validated.setQuantiteStock(
                    product.getQuantiteStock());

            validated.setActif(true);

            try {

                return produitDAO.insert(c, validated);

            } catch (SQLException e) {

                if (isDuplicateKey(e)) {

                    throw new BusinessException(
                            "Product reference already exists.");
                }

                throw e;
            }
        });
    }


    // Update product information without changing stock
    public void updateProduct(
            Produit product, int actorId) {

        withMagasinier(actorId, c -> {

            Produit validated = validateProduct(product);

            Produit existing = requireProduct(
                    c, product.getIdProduit());

            validated.setIdProduit(
                    existing.getIdProduit());

            validated.setQuantiteStock(
                    existing.getQuantiteStock());

            validated.setActif(existing.isActif());

            try {

                if (produitDAO.update(c, validated) != 1) {

                    throw new BusinessException(
                            "Product update failed.");
                }

            } catch (SQLException e) {

                if (isDuplicateKey(e)) {

                    throw new BusinessException(
                            "Product reference already exists.");
                }

                throw e;
            }

            return null;
        });
    }


    // Disable a product without deleting its history
    public void disableProduct(
            int productId, int actorId) {

        withMagasinier(actorId, c -> {

            Produit product = requireProduct(
                    c, productId);

            if (!product.isActif()) {
                return null;
            }

            if (produitDAO.setActive(
                    c, productId, false) != 1) {

                throw new BusinessException(
                        "Product deactivation failed.");
            }

            return null;
        });
    }


    // Adjust stock
    public void adjustStock(
            int productId, int delta, int actorId) {

        withMagasinier(actorId, c -> {

            requireProduct(c, productId);

            if (delta == 0) {

                throw new BusinessException(
                        "Stock adjustment cannot be zero.");
            }

            if (produitDAO.adjustStock(
                    c, productId, delta) != 1) {

                throw new BusinessException(
                        "Stock adjustment exceeds allowed limits.");
            }

            return null;
        });
    }


    // Validate product information
    private Produit validateProduct(Produit product) {

        if (product == null) {

            throw new BusinessException(
                    "Product information is required.");
        }

        String reference = requiredText(
                product.getReference(),
                30, "Reference");

        String designation = requiredText(
                product.getDesignation(),
                150, "Designation");

        BigDecimal prixHt = validateDecimal(
                product.getPrixHt(),
                MAX_PRICE, 3, "Price");

        BigDecimal tauxTva = validateDecimal(
                product.getTauxTva(),
                MAX_TVA, 2, "VAT rate");

        Produit validated = new Produit();

        validated.setReference(reference);
        validated.setDesignation(designation);
        validated.setPrixHt(prixHt);
        validated.setTauxTva(tauxTva);

        return validated;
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


    // Validate decimal values without silent rounding
    private BigDecimal validateDecimal(
            BigDecimal value, BigDecimal maximum,
            int scale, String field) {

        if (value == null) {

            throw new BusinessException(
                    field + " is required.");
        }

        if (value.signum() < 0
                || value.compareTo(maximum) > 0) {

            throw new BusinessException(
                    field + " is outside the allowed range.");
        }

        try {

            return value.setScale(
                    scale, RoundingMode.UNNECESSARY);

        } catch (ArithmeticException e) {

            throw new BusinessException(
                    field + " has too many decimal places.");
        }
    }


    // Detect SQL Server unique constraint violations
    private boolean isDuplicateKey(SQLException e) {

        return e.getErrorCode() == 2601
                || e.getErrorCode() == 2627;
    }


    // Verify that a product exists
    private Produit requireProduct(
            Connection c, int productId)
            throws SQLException {

        if (productId <= 0) {

            throw new BusinessException(
                    "Invalid product ID.");
        }

        Produit product = produitDAO.findById(
                c, productId);

        if (product == null) {

            throw new BusinessException(
                    "Product not found.");
        }

        return product;
    }


    // Verify warehouse manager permissions
    private void requireMagasinier(
            Connection c, int actorId)
            throws SQLException {

        Utilisateur actor =
                utilisateurDAO.findById(c, actorId);

        if (actor == null
                || !actor.isActif()
                || actor.getRole() != Role.MAGASINIER) {

            throw new BusinessException(
                    "Access denied. Warehouse manager required.");
        }
    }


    // Shared database operation
    @FunctionalInterface
    private interface ProductAction<T> {

        T execute(Connection c) throws SQLException;
    }


    // Execute a read operation
    private <T> T withConnection(
            ProductAction<T> action) {

        try (Connection c =
                DatabaseConnection.getConnection()) {

            return action.execute(c);

        } catch (SQLException e) {

            throw new DataAccessException(
                    "Product retrieval failed.", e);
        }
    }


    // Execute an authorized write operation
    private <T> T withMagasinier(
            int actorId, ProductAction<T> action) {

        try (Connection c =
                DatabaseConnection.getConnection()) {

            c.setTransactionIsolation(
                    Connection.TRANSACTION_SERIALIZABLE);

            c.setAutoCommit(false);

            try {

                requireMagasinier(c, actorId);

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
                    "Product management operation failed.", e);
        }
    }
}

