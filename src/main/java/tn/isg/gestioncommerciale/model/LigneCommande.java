/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */

package tn.isg.gestioncommerciale.model;

import java.math.BigDecimal;
import tn.isg.gestioncommerciale.util.MoneyUtils;

public class LigneCommande {

    // Private attributes
    private int idLigne;
    private Produit produit;
    private int quantite;
    private BigDecimal prixUnitaireHt;
    private BigDecimal tauxTva;

    // No-argument constructor
    public LigneCommande() {
    }

    // Getters and setters
    public int getIdLigne() {
        return idLigne;
    }

    public void setIdLigne(int idLigne) {
        this.idLigne = idLigne;
    }

    public Produit getProduit() {
        return produit;
    }

    public void setProduit(Produit produit) {
        this.produit = produit;
    }

    public int getQuantite() {
        return quantite;
    }

    public void setQuantite(int quantite) {
        this.quantite = quantite;
    }

    public BigDecimal getPrixUnitaireHt() {
        return prixUnitaireHt;
    }

    public void setPrixUnitaireHt(BigDecimal prixUnitaireHt) {
        this.prixUnitaireHt = prixUnitaireHt;
    }

    public BigDecimal getTauxTva() {
        return tauxTva;
    }

    public void setTauxTva(BigDecimal tauxTva) {
        this.tauxTva = tauxTva;
    }

    // Calculate the line amount excluding tax
    public BigDecimal calculateTotalHt() {
        return MoneyUtils.calculateHt(
                quantite, prixUnitaireHt);
    }

    // Calculate the line VAT amount
    public BigDecimal calculateTotalTva() {
        return MoneyUtils.calculateTva(
                calculateTotalHt(), tauxTva);
    }

    // Calculate the line amount including tax
    public BigDecimal calculateTotalTtc() {
        return MoneyUtils.calculateTtc(
                calculateTotalHt(),
                calculateTotalTva());
    }
}
