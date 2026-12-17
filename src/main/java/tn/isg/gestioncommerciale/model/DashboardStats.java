package tn.isg.gestioncommerciale.model;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class DashboardStats {

    // --- Mandatory indicators (PDF section 4.7) ---
    private int nombreCommandes;
    private BigDecimal montantVentesTtc = BigDecimal.ZERO.setScale(3);
    private int facturesNonReglees;
    private int reglementsEnregistres;

    // --- Complementary operational & financial indicators ---
    private int nombreClientsActifs;
    private int nombreProduitsActifs;
    private int produitsStockFaible;

    private int commandesBrouillon;
    private int commandesValidees;
    private int commandesPartiellementLivrees;
    private int commandesLivrees;
    private int commandesAnnulees;

    private int bonsLivraisonBrouillon;
    private int bonsLivraisonValides;
    private int bonsLivraisonAnnules;

    private int totalFactures;
    private int facturesStrictementNonReglees;
    private int facturesPartiellementReglees;
    private int facturesReglees;

    private BigDecimal montantCommandesValideesTtc = BigDecimal.ZERO.setScale(3);
    private BigDecimal montantTotalFactureHt = BigDecimal.ZERO.setScale(3);
    private BigDecimal montantTotalFactureTva = BigDecimal.ZERO.setScale(3);
    private BigDecimal montantTotalFactureTtc = BigDecimal.ZERO.setScale(3);
    private BigDecimal montantTotalEncaisse = BigDecimal.ZERO.setScale(3);
    private BigDecimal montantResteAEncaisser = BigDecimal.ZERO.setScale(3);

    // --- Payment breakdown by mode ---
    private BigDecimal montantEncaisseEspeces = BigDecimal.ZERO.setScale(3);
    private BigDecimal montantEncaisseCheque = BigDecimal.ZERO.setScale(3);
    private BigDecimal montantEncaisseVirement = BigDecimal.ZERO.setScale(3);
    private BigDecimal montantEncaisseAutre = BigDecimal.ZERO.setScale(3);

    public DashboardStats() {
    }

    public int getNombreCommandes() {
        return nombreCommandes;
    }

    public void setNombreCommandes(int nombreCommandes) {
        this.nombreCommandes = nombreCommandes;
    }

    public BigDecimal getMontantVentesTtc() {
        return montantVentesTtc;
    }

    public void setMontantVentesTtc(BigDecimal montantVentesTtc) {
        this.montantVentesTtc = normalize(montantVentesTtc);
    }

    public int getFacturesNonReglees() {
        return facturesNonReglees;
    }

    public void setFacturesNonReglees(int facturesNonReglees) {
        this.facturesNonReglees = facturesNonReglees;
    }

    public int getReglementsEnregistres() {
        return reglementsEnregistres;
    }

    public void setReglementsEnregistres(int reglementsEnregistres) {
        this.reglementsEnregistres = reglementsEnregistres;
    }

    public int getNombreClientsActifs() {
        return nombreClientsActifs;
    }

    public void setNombreClientsActifs(int nombreClientsActifs) {
        this.nombreClientsActifs = nombreClientsActifs;
    }

    public int getNombreProduitsActifs() {
        return nombreProduitsActifs;
    }

    public void setNombreProduitsActifs(int nombreProduitsActifs) {
        this.nombreProduitsActifs = nombreProduitsActifs;
    }

    public int getProduitsStockFaible() {
        return produitsStockFaible;
    }

    public void setProduitsStockFaible(int produitsStockFaible) {
        this.produitsStockFaible = produitsStockFaible;
    }

    public int getCommandesBrouillon() {
        return commandesBrouillon;
    }

    public void setCommandesBrouillon(int commandesBrouillon) {
        this.commandesBrouillon = commandesBrouillon;
    }

    public int getCommandesValidees() {
        return commandesValidees;
    }

    public void setCommandesValidees(int commandesValidees) {
        this.commandesValidees = commandesValidees;
    }

    public int getCommandesPartiellementLivrees() {
        return commandesPartiellementLivrees;
    }

    public void setCommandesPartiellementLivrees(int commandesPartiellementLivrees) {
        this.commandesPartiellementLivrees = commandesPartiellementLivrees;
    }

    public int getCommandesLivrees() {
        return commandesLivrees;
    }

    public void setCommandesLivrees(int commandesLivrees) {
        this.commandesLivrees = commandesLivrees;
    }

    public int getCommandesAnnulees() {
        return commandesAnnulees;
    }

    public void setCommandesAnnulees(int commandesAnnulees) {
        this.commandesAnnulees = commandesAnnulees;
    }

    public int getBonsLivraisonBrouillon() {
        return bonsLivraisonBrouillon;
    }

    public void setBonsLivraisonBrouillon(int bonsLivraisonBrouillon) {
        this.bonsLivraisonBrouillon = bonsLivraisonBrouillon;
    }

    public int getBonsLivraisonValides() {
        return bonsLivraisonValides;
    }

    public void setBonsLivraisonValides(int bonsLivraisonValides) {
        this.bonsLivraisonValides = bonsLivraisonValides;
    }

    public int getBonsLivraisonAnnules() {
        return bonsLivraisonAnnules;
    }

    public void setBonsLivraisonAnnules(int bonsLivraisonAnnules) {
        this.bonsLivraisonAnnules = bonsLivraisonAnnules;
    }

    public int getTotalFactures() {
        return totalFactures;
    }

    public void setTotalFactures(int totalFactures) {
        this.totalFactures = totalFactures;
    }

    public int getFacturesStrictementNonReglees() {
        return facturesStrictementNonReglees;
    }

    public void setFacturesStrictementNonReglees(int facturesStrictementNonReglees) {
        this.facturesStrictementNonReglees = facturesStrictementNonReglees;
    }

    public int getFacturesPartiellementReglees() {
        return facturesPartiellementReglees;
    }

    public void setFacturesPartiellementReglees(int facturesPartiellementReglees) {
        this.facturesPartiellementReglees = facturesPartiellementReglees;
    }

    public int getFacturesReglees() {
        return facturesReglees;
    }

    public void setFacturesReglees(int facturesReglees) {
        this.facturesReglees = facturesReglees;
    }

    public BigDecimal getMontantCommandesValideesTtc() {
        return montantCommandesValideesTtc;
    }

    public void setMontantCommandesValideesTtc(BigDecimal montantCommandesValideesTtc) {
        this.montantCommandesValideesTtc = normalize(montantCommandesValideesTtc);
    }

    public BigDecimal getMontantTotalFactureHt() {
        return montantTotalFactureHt;
    }

    public void setMontantTotalFactureHt(BigDecimal montantTotalFactureHt) {
        this.montantTotalFactureHt = normalize(montantTotalFactureHt);
    }

    public BigDecimal getMontantTotalFactureTva() {
        return montantTotalFactureTva;
    }

    public void setMontantTotalFactureTva(BigDecimal montantTotalFactureTva) {
        this.montantTotalFactureTva = normalize(montantTotalFactureTva);
    }

    public BigDecimal getMontantTotalFactureTtc() {
        return montantTotalFactureTtc;
    }

    public void setMontantTotalFactureTtc(BigDecimal montantTotalFactureTtc) {
        this.montantTotalFactureTtc = normalize(montantTotalFactureTtc);
    }

    public BigDecimal getMontantTotalEncaisse() {
        return montantTotalEncaisse;
    }

    public void setMontantTotalEncaisse(BigDecimal montantTotalEncaisse) {
        this.montantTotalEncaisse = normalize(montantTotalEncaisse);
    }

    public BigDecimal getMontantResteAEncaisser() {
        return montantResteAEncaisser;
    }

    public void setMontantResteAEncaisser(BigDecimal montantResteAEncaisser) {
        this.montantResteAEncaisser = normalize(montantResteAEncaisser);
    }

    public BigDecimal getMontantEncaisseEspeces() {
        return montantEncaisseEspeces;
    }

    public void setMontantEncaisseEspeces(BigDecimal montantEncaisseEspeces) {
        this.montantEncaisseEspeces = normalize(montantEncaisseEspeces);
    }

    public BigDecimal getMontantEncaisseCheque() {
        return montantEncaisseCheque;
    }

    public void setMontantEncaisseCheque(BigDecimal montantEncaisseCheque) {
        this.montantEncaisseCheque = normalize(montantEncaisseCheque);
    }

    public BigDecimal getMontantEncaisseVirement() {
        return montantEncaisseVirement;
    }

    public void setMontantEncaisseVirement(BigDecimal montantEncaisseVirement) {
        this.montantEncaisseVirement = normalize(montantEncaisseVirement);
    }

    public BigDecimal getMontantEncaisseAutre() {
        return montantEncaisseAutre;
    }

    public void setMontantEncaisseAutre(BigDecimal montantEncaisseAutre) {
        this.montantEncaisseAutre = normalize(montantEncaisseAutre);
    }

    public double calculateTauxRecouvrement() {
        if (montantTotalFactureTtc == null
                || montantTotalFactureTtc.compareTo(BigDecimal.ZERO) <= 0) {
            return 0.0;
        }
        return montantTotalEncaisse
                .multiply(BigDecimal.valueOf(100))
                .divide(montantTotalFactureTtc, 1, RoundingMode.HALF_UP)
                .doubleValue();
    }

    private BigDecimal normalize(BigDecimal value) {
        if (value == null) {
            return BigDecimal.ZERO.setScale(3);
        }
        return value.setScale(3, RoundingMode.HALF_UP);
    }
}