package tn.isg.gestioncommerciale.dao;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import tn.isg.gestioncommerciale.model.BonLivraison;
import tn.isg.gestioncommerciale.model.Client;
import tn.isg.gestioncommerciale.model.Commande;
import tn.isg.gestioncommerciale.model.Facture;
import tn.isg.gestioncommerciale.model.LigneBL;
import tn.isg.gestioncommerciale.model.LigneCommande;
import tn.isg.gestioncommerciale.model.LigneFacture;
import tn.isg.gestioncommerciale.model.Produit;
import tn.isg.gestioncommerciale.model.StatutBL;
import tn.isg.gestioncommerciale.model.StatutCommande;
import tn.isg.gestioncommerciale.model.StatutFacture;

public class FactureDAO {

    private static final String SELECT_INVOICES = """
        SELECT f.id_facture, f.numero AS fac_numero, f.date_facture,
               f.montant_ht, f.montant_tva, f.montant_ttc, f.statut AS fac_statut,
               COALESCE((
                   SELECT SUM(r.montant)
                   FROM dbo.REGLEMENT r
                   WHERE r.id_facture = f.id_facture
               ), 0.000) AS montant_regle,
               doc.id_bl, doc.bl_numero, doc.date_bl, doc.bl_statut,
               doc.id_commande, doc.cmd_numero, doc.date_commande, doc.cmd_statut,
               doc.id_client, doc.raison_sociale, doc.adresse, doc.telephone,
               doc.client_email, doc.identifiant_fiscal, doc.client_actif
        FROM dbo.FACTURE f
        OUTER APPLY (
            SELECT TOP (1)
                   bl.id_bl, bl.numero AS bl_numero, bl.date_bl, bl.statut AS bl_statut,
                   o.id_commande, o.numero AS cmd_numero, o.date_commande, o.statut AS cmd_statut,
                   cl.id_client, cl.raison_sociale, cl.adresse, cl.telephone,
                   cl.email AS client_email, cl.identifiant_fiscal, cl.actif AS client_actif
            FROM dbo.LIGNE_FACTURE lf
            INNER JOIN dbo.LIGNE_BL lb ON lf.id_ligne_bl = lb.id_ligne_bl
            INNER JOIN dbo.BON_LIVRAISON bl ON lb.id_bl = bl.id_bl
            INNER JOIN dbo.COMMANDE o ON bl.id_commande = o.id_commande
            INNER JOIN dbo.CLIENT cl ON o.id_client = cl.id_client
            WHERE lf.id_facture = f.id_facture
            ORDER BY lf.id_ligne_facture
        ) doc
        """;

    private Facture mapRow(ResultSet rs) throws SQLException {
        Facture facture = new Facture();
        facture.setIdFacture(rs.getInt("id_facture"));
        facture.setNumero(rs.getString("fac_numero"));
        facture.setDateFacture(rs.getDate("date_facture").toLocalDate());
        facture.setMontantHt(rs.getBigDecimal("montant_ht"));
        facture.setMontantTva(rs.getBigDecimal("montant_tva"));
        facture.setMontantTtc(rs.getBigDecimal("montant_ttc"));
        facture.setStatut(StatutFacture.valueOf(rs.getString("fac_statut")));
        facture.setMontantRegle(rs.getBigDecimal("montant_regle"));

        int blId = rs.getInt("id_bl");
        if (!rs.wasNull()) {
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
            bl.setIdBl(blId);
            bl.setNumero(rs.getString("bl_numero"));
            bl.setDateBl(rs.getDate("date_bl").toLocalDate());
            bl.setStatut(StatutBL.valueOf(rs.getString("bl_statut")));
            bl.setCommande(commande);
            bl.setFacturee(true);

            facture.setBonLivraison(bl);
        }

        return facture;
    }

    private List<Facture> readInvoices(
            Connection c, String condition, List<Object> parameters)
            throws SQLException {

        List<Facture> list = new ArrayList<>();
        String sql = SELECT_INVOICES + condition + " ORDER BY f.id_facture DESC";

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

        for (Facture facture : list) {
            facture.setLignes(findLinesByInvoiceId(c, facture.getIdFacture()));
        }

        return list;
    }

    public Facture findById(Connection c, int factureId) throws SQLException {
        List<Facture> list = readInvoices(
                c, " WHERE f.id_facture = ?", List.of(factureId));
        return list.isEmpty() ? null : list.get(0);
    }

    public List<Facture> findAll(Connection c) throws SQLException {
        return readInvoices(c, "", List.of());
    }

    public List<Facture> findPayableInvoices(Connection c) throws SQLException {
        return readInvoices(
                c,
                " WHERE f.statut IN ('NON_REGLEE', 'PARTIELLEMENT_REGLEE')",
                List.of());
    }

    public List<Facture> search(
            Connection c, String numero, Integer clientId, StatutFacture status)
            throws SQLException {

        StringBuilder condition = new StringBuilder(" WHERE 1 = 1");
        List<Object> parameters = new ArrayList<>();

        if (numero != null && !numero.isBlank()) {
            String escaped = numero.strip()
                    .replace("~", "~~")
                    .replace("%", "~%")
                    .replace("_", "~_")
                    .replace("[", "~[");
            condition.append(" AND f.numero LIKE ? ESCAPE '~'");
            parameters.add("%" + escaped + "%");
        }

        if (clientId != null) {
            condition.append(" AND doc.id_client = ?");
            parameters.add(clientId);
        }

        if (status != null) {
            condition.append(" AND f.statut = ?");
            parameters.add(status.name());
        }

        return readInvoices(c, condition.toString(), parameters);
    }

    public List<LigneFacture> findLinesByInvoiceId(Connection c, int factureId)
            throws SQLException {

        List<LigneFacture> lines = new ArrayList<>();
        String sql = """
            SELECT lf.id_ligne_facture, lf.quantite_facturee,
                   lf.prix_unitaire_ht, lf.taux_tva,
                   lb.id_ligne_bl, lb.quantite_livree,
                   lc.id_ligne, lc.quantite AS cmd_quantite,
                   p.id_produit, p.reference, p.designation,
                   p.prix_ht, p.taux_tva AS product_tva,
                   p.quantite_stock, p.actif
            FROM dbo.LIGNE_FACTURE lf
            INNER JOIN dbo.LIGNE_BL lb ON lf.id_ligne_bl = lb.id_ligne_bl
            INNER JOIN dbo.LIGNE_COMMANDE lc ON lb.id_ligne_commande = lc.id_ligne
            INNER JOIN dbo.PRODUIT p ON lc.id_produit = p.id_produit
            WHERE lf.id_facture = ?
            ORDER BY lf.id_ligne_facture
            """;

        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, factureId);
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
                    orderLine.setTauxTva(rs.getBigDecimal("taux_tva"));

                    LigneBL blLine = new LigneBL();
                    blLine.setIdLigneBl(rs.getInt("id_ligne_bl"));
                    blLine.setLigneCommande(orderLine);
                    blLine.setQuantiteLivree(rs.getInt("quantite_livree"));

                    LigneFacture invLine = new LigneFacture();
                    invLine.setIdLigneFacture(rs.getInt("id_ligne_facture"));
                    invLine.setLigneBl(blLine);
                    invLine.setQuantiteFacturee(rs.getInt("quantite_facturee"));
                    invLine.setPrixUnitaireHt(rs.getBigDecimal("prix_unitaire_ht"));
                    invLine.setTauxTva(rs.getBigDecimal("taux_tva"));

                    lines.add(invLine);
                }
            }
        }

        return lines;
    }

    public boolean lockDeliveryForInvoicing(Connection c, int blId)
            throws SQLException {
        String sql = """
            SELECT id_bl
            FROM dbo.BON_LIVRAISON WITH (UPDLOCK, HOLDLOCK)
            WHERE id_bl = ?
            """;
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, blId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public boolean isDeliveryAlreadyInvoiced(Connection c, int blId)
            throws SQLException {
        String sql = """
            SELECT TOP (1) lf.id_ligne_facture
            FROM dbo.LIGNE_FACTURE lf
            INNER JOIN dbo.LIGNE_BL lb ON lf.id_ligne_bl = lb.id_ligne_bl
            WHERE lb.id_bl = ?
            """;
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, blId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public long nextInvoiceSequence(Connection c) throws SQLException {
        String sql = "SELECT NEXT VALUE FOR dbo.SEQ_FACTURE";
        try (PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                return rs.getLong(1);
            }
            throw new SQLException("Invoice sequence unavailable.");
        }
    }

    public int insert(Connection c, Facture facture) throws SQLException {
        String sql = """
            INSERT INTO dbo.FACTURE
                (numero, date_facture, montant_ht, montant_tva, montant_ttc, statut)
            VALUES (?, ?, ?, ?, ?, ?)
            """;

        try (PreparedStatement ps = c.prepareStatement(
                sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, facture.getNumero());
            ps.setDate(2, Date.valueOf(facture.getDateFacture()));
            ps.setBigDecimal(3, facture.getMontantHt());
            ps.setBigDecimal(4, facture.getMontantTva());
            ps.setBigDecimal(5, facture.getMontantTtc());
            ps.setString(6, facture.getStatut().name());

            if (ps.executeUpdate() != 1) {
                throw new SQLException("Invoice insertion failed.");
            }
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
            throw new SQLException("Generated invoice ID not found.");
        }
    }

    public int insertLine(Connection c, int factureId, LigneFacture line)
            throws SQLException {
        String sql = """
            INSERT INTO dbo.LIGNE_FACTURE
                (id_facture, id_ligne_bl, quantite_facturee, prix_unitaire_ht, taux_tva)
            VALUES (?, ?, ?, ?, ?)
            """;

        try (PreparedStatement ps = c.prepareStatement(
                sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, factureId);
            ps.setInt(2, line.getLigneBl().getIdLigneBl());
            ps.setInt(3, line.getQuantiteFacturee());
            ps.setBigDecimal(4, line.getPrixUnitaireHt());
            ps.setBigDecimal(5, line.getTauxTva());

            if (ps.executeUpdate() != 1) {
                throw new SQLException("Invoice line insertion failed.");
            }
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
            throw new SQLException("Generated invoice line ID not found.");
        }
    }

    public int updateStatus(
            Connection c, int factureId, StatutFacture newStatus)
            throws SQLException {
        if (newStatus == null) {
            return 0;
        }
        String sql = """
            UPDATE dbo.FACTURE
            SET statut = ?
            WHERE id_facture = ?
            """;
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, newStatus.name());
            ps.setInt(2, factureId);
            return ps.executeUpdate();
        }
    }
}