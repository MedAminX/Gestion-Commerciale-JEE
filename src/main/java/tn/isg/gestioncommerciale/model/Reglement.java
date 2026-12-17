package tn.isg.gestioncommerciale.model;

import java.math.BigDecimal;
import java.time.LocalDate;

public class Reglement {

    private int idReglement;
    private LocalDate dateReglement;
    private BigDecimal montant = BigDecimal.ZERO.setScale(3);
    private ModeReglement modeReglement;
    private String reference;
    private Facture facture;

    public Reglement() {
    }

    public int getIdReglement() {
        return idReglement;
    }

    public void setIdReglement(int idReglement) {
        this.idReglement = idReglement;
    }

    public LocalDate getDateReglement() {
        return dateReglement;
    }

    public void setDateReglement(LocalDate dateReglement) {
        this.dateReglement = dateReglement;
    }

    public BigDecimal getMontant() {
        return montant;
    }

    public void setMontant(BigDecimal montant) {
        this.montant = montant;
    }

    public ModeReglement getModeReglement() {
        return modeReglement;
    }

    public void setModeReglement(ModeReglement modeReglement) {
        this.modeReglement = modeReglement;
    }

    public String getReference() {
        return reference;
    }

    public void setReference(String reference) {
        this.reference = reference;
    }

    public Facture getFacture() {
        return facture;
    }

    public void setFacture(Facture facture) {
        this.facture = facture;
    }
}