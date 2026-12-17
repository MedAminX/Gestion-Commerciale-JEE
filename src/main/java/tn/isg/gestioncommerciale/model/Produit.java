/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */

package tn.isg.gestioncommerciale.model;

import java.math.BigDecimal;
import tn.isg.gestioncommerciale.util.MoneyUtils;

public class Produit {

    // Private attributes
    private int idProduit;
    private String reference;
    private String designation;
    private BigDecimal prixHt;
    private BigDecimal tauxTva;
    private int quantiteStock = 0;
    private boolean actif = true;

    // No-argument constructor
    public Produit() {
    }

    // Getters and setters
    public int getIdProduit() {
        return idProduit;
    }

    public void setIdProduit(int idProduit) {
        this.idProduit = idProduit;
    }

    public String getReference() {
        return reference;
    }

    public void setReference(String reference) {
        this.reference = reference;
    }

    public String getDesignation() {
        return designation;
    }

    public void setDesignation(String designation) {
        this.designation = designation;
    }

    public BigDecimal getPrixHt() {
        return prixHt;
    }

    public void setPrixHt(BigDecimal prixHt) {
        this.prixHt = prixHt;
    }

    public BigDecimal getTauxTva() {
        return tauxTva;
    }

    public void setTauxTva(BigDecimal tauxTva) {
        this.tauxTva = tauxTva;
    }

    public int getQuantiteStock() {
        return quantiteStock;
    }

    public void setQuantiteStock(int quantiteStock) {
        this.quantiteStock = quantiteStock;
    }

    public boolean isActif() {
        return actif;
    }

    public void setActif(boolean actif) {
        this.actif = actif;
    }

    // Check product availability
    public boolean isAvailable() {
        return actif && quantiteStock > 0;
    }

    // Calculate the unit price including tax
    public BigDecimal calculatePriceTtc() {

        BigDecimal amountHt =
                MoneyUtils.calculateHt(1, prixHt);

        BigDecimal amountTva =
                MoneyUtils.calculateTva(amountHt, tauxTva);

        return MoneyUtils.calculateTtc(amountHt, amountTva);
    }
}
