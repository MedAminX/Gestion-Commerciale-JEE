package tn.isg.gestioncommerciale.model;

import java.math.BigDecimal;
import tn.isg.gestioncommerciale.util.MoneyUtils;

public class LigneBL {

    private int idLigneBl;
    private LigneCommande ligneCommande;
    private int quantiteLivree;

    public LigneBL() {
    }

    public int getIdLigneBl() {
        return idLigneBl;
    }

    public void setIdLigneBl(int idLigneBl) {
        this.idLigneBl = idLigneBl;
    }

    public LigneCommande getLigneCommande() {
        return ligneCommande;
    }

    public void setLigneCommande(LigneCommande ligneCommande) {
        this.ligneCommande = ligneCommande;
    }

    public int getQuantiteLivree() {
        return quantiteLivree;
    }

    public void setQuantiteLivree(int quantiteLivree) {
        this.quantiteLivree = quantiteLivree;
    }

    public BigDecimal calculateTotalHt() {
        if (ligneCommande == null || ligneCommande.getPrixUnitaireHt() == null) {
            return BigDecimal.ZERO.setScale(3);
        }
        return MoneyUtils.calculateHt(
                quantiteLivree, ligneCommande.getPrixUnitaireHt());
    }

    public BigDecimal calculateTotalTva() {
        if (ligneCommande == null || ligneCommande.getTauxTva() == null) {
            return BigDecimal.ZERO.setScale(3);
        }
        return MoneyUtils.calculateTva(
                calculateTotalHt(), ligneCommande.getTauxTva());
    }

    public BigDecimal calculateTotalTtc() {
        return MoneyUtils.calculateTtc(
                calculateTotalHt(), calculateTotalTva());
    }
}