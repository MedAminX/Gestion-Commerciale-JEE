package tn.isg.gestioncommerciale.dao;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

import tn.isg.gestioncommerciale.model.BonLivraison;
import tn.isg.gestioncommerciale.model.Client;
import tn.isg.gestioncommerciale.model.Commande;
import tn.isg.gestioncommerciale.model.Facture;
import tn.isg.gestioncommerciale.model.ModeReglement;
import tn.isg.gestioncommerciale.model.Reglement;
import tn.isg.gestioncommerciale.model.StatutFacture;

public class ReglementDAO {

    private static final String SELECT_PAYMENTS = """
        SELECT r.id_reglement, r.date_reglement, r.montant,
               r.mode_reglement, r.reference,
               f.id_facture, f.numero AS fac_numero, f.date_facture,
               f.montant_ht, f.montant_tva, f.montant_ttc, f.statut AS fac_statut,
               doc.id_client, doc.raison_sociale
        FROM dbo.REGLEMENT r
        INNER JOIN dbo.FACTURE f ON r.id_facture = f.id_facture
        OUTER APPLY (
            SELECT TOP (1) cl.id_client, cl.raison_sociale
            FROM dbo.LIGNE_FACTURE lf
            INNER JOIN dbo.LIGNE_BL lb ON lf.id_ligne_bl = lb.id_ligne_bl
            INNER JOIN dbo.BON_LIVRAISON bl ON lb.id_bl = bl.id_bl
            INNER JOIN dbo.COMMANDE o ON bl.id_commande = o.id_commande
            INNER JOIN dbo.CLIENT cl ON o.id_client = cl.id_client
            WHERE lf.id_facture = f.id_facture
            ORDER BY lf.id_ligne_facture
        ) doc
        """;

    private Reglement mapRow(ResultSet rs) throws SQLException {
        Facture facture = new Facture();
        facture.setIdFacture(rs.getInt("id_facture"));
        facture.setNumero(rs.getString("fac_numero"));
        facture.setDateFacture(rs.getDate("date_facture").toLocalDate());
        facture.setMontantHt(rs.getBigDecimal("montant_ht"));
        facture.setMontantTva(rs.getBigDecimal("montant_tva"));
        facture.setMontantTtc(rs.getBigDecimal("montant_ttc"));
        facture.setStatut(StatutFacture.valueOf(rs.getString("fac_statut")));

        int clientId = rs.getInt("id_client");
        if (!rs.wasNull()) {
            Client client = new Client();
            client.setIdClient(clientId);
            client.setRaisonSociale(rs.getString("raison_sociale"));

            Commande cmd = new Commande();
            cmd.setClient(client);

            BonLivraison bl = new BonLivraison();
            bl.setCommande(cmd);

            facture.setBonLivraison(bl);
        }

        Reglement reglement = new Reglement();
        reglement.setIdReglement(rs.getInt("id_reglement"));
        reglement.setDateReglement(rs.getDate("date_reglement").toLocalDate());
        reglement.setMontant(rs.getBigDecimal("montant"));
        reglement.setModeReglement(
                ModeReglement.valueOf(rs.getString("mode_reglement")));
        reglement.setReference(rs.getString("reference"));
        reglement.setFacture(facture);

        return reglement;
    }

    private List<Reglement> readPayments(
            Connection c, String condition, List<Object> parameters)
            throws SQLException {

        List<Reglement> list = new ArrayList<>();
        String sql = SELECT_PAYMENTS + condition + " ORDER BY r.id_reglement DESC";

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

        return list;
    }

    public List<Reglement> findAll(Connection c) throws SQLException {
        return readPayments(c, "", List.of());
    }

    public List<Reglement> findByInvoiceId(Connection c, int factureId)
            throws SQLException {
        return readPayments(
                c, " WHERE r.id_facture = ?", List.of(factureId));
    }

    public boolean lockInvoiceForPayment(Connection c, int factureId)
            throws SQLException {
        String sql = """
            SELECT id_facture
            FROM dbo.FACTURE WITH (UPDLOCK, HOLDLOCK)
            WHERE id_facture = ?
            """;
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, factureId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public BigDecimal sumPaidByInvoiceId(Connection c, int factureId)
            throws SQLException {
        String sql = """
            SELECT COALESCE(SUM(montant), 0.000) AS total_paid
            FROM dbo.REGLEMENT
            WHERE id_facture = ?
            """;
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, factureId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getBigDecimal("total_paid");
                }
                return BigDecimal.ZERO.setScale(3);
            }
        }
    }

    public int insert(Connection c, Reglement reglement) throws SQLException {
        String sql = """
            INSERT INTO dbo.REGLEMENT
                (date_reglement, montant, mode_reglement, reference, id_facture)
            VALUES (?, ?, ?, ?, ?)
            """;

        try (PreparedStatement ps = c.prepareStatement(
                sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setDate(1, Date.valueOf(reglement.getDateReglement()));
            ps.setBigDecimal(2, reglement.getMontant());
            ps.setString(3, reglement.getModeReglement().name());

            String ref = reglement.getReference();
            if (ref == null || ref.isBlank()) {
                ps.setNull(4, Types.VARCHAR);
            } else {
                ps.setString(4, ref.strip());
            }

            ps.setInt(5, reglement.getFacture().getIdFacture());

            if (ps.executeUpdate() != 1) {
                throw new SQLException("Payment insertion failed.");
            }
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
            throw new SQLException("Generated payment ID not found.");
        }
    }
}