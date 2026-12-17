package tn.isg.gestioncommerciale.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class Facture {

    private int idFacture;
    private String numero;
    private LocalDate dateFacture;
    private BigDecimal montantHt = BigDecimal.ZERO.setScale(3);
    private BigDecimal montantTva = BigDecimal.ZERO.setScale(3);
    private BigDecimal montantTtc = BigDecimal.ZERO.setScale(3);
    private StatutFacture statut = StatutFacture.NON_REGLEE;
    private BonLivraison bonLivraison;
    private List<LigneFacture> lignes = new ArrayList<>();
    private BigDecimal montantRegle = BigDecimal.ZERO.setScale(3);

    public Facture() {
    }

    public int getIdFacture() {
        return idFacture;
    }

    public void setIdFacture(int idFacture) {
        this.idFacture = idFacture;
    }

    public String getNumero() {
        return numero;
    }

    public void setNumero(String numero) {
        this.numero = numero;
    }

    public LocalDate getDateFacture() {
        return dateFacture;
    }

    public void setDateFacture(LocalDate dateFacture) {
        this.dateFacture = dateFacture;
    }

    public BigDecimal getMontantHt() {
        return montantHt;
    }

    public void setMontantHt(BigDecimal montantHt) {
        this.montantHt = montantHt;
    }

    public BigDecimal getMontantTva() {
        return montantTva;
    }

    public void setMontantTva(BigDecimal montantTva) {
        this.montantTva = montantTva;
    }

    public BigDecimal getMontantTtc() {
        return montantTtc;
    }

    public void setMontantTtc(BigDecimal montantTtc) {
        this.montantTtc = montantTtc;
    }

    public StatutFacture getStatut() {
        return statut;
    }

    public void setStatut(StatutFacture statut) {
        this.statut = statut;
    }

    public BonLivraison getBonLivraison() {
        return bonLivraison;
    }

    public void setBonLivraison(BonLivraison bonLivraison) {
        this.bonLivraison = bonLivraison;
    }

    public List<LigneFacture> getLignes() {
        return lignes;
    }

    public void setLignes(List<LigneFacture> lignes) {
        this.lignes = new ArrayList<>(List.copyOf(lignes));
    }

    public BigDecimal getMontantRegle() {
        return montantRegle;
    }

    public void setMontantRegle(BigDecimal montantRegle) {
        this.montantRegle = montantRegle;
    }

    public void addLine(LigneFacture ligne) {
        lignes.add(Objects.requireNonNull(ligne));
    }

    public boolean hasLines() {
        return !lignes.isEmpty();
    }

    public BigDecimal calculateResteAPayer() {
        BigDecimal ttc = montantTtc == null ? BigDecimal.ZERO.setScale(3) : montantTtc;
        BigDecimal paid = montantRegle == null ? BigDecimal.ZERO.setScale(3) : montantRegle;
        BigDecimal remaining = ttc.subtract(paid);
        return remaining.compareTo(BigDecimal.ZERO) < 0
                ? BigDecimal.ZERO.setScale(3)
                : remaining.setScale(3);
    }
}