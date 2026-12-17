package tn.isg.gestioncommerciale.model;

import java.math.BigDecimal;
import tn.isg.gestioncommerciale.util.MoneyUtils;

public class LigneFacture {

    private int idLigneFacture;
    private LigneBL ligneBl;
    private int quantiteFacturee;
    private BigDecimal prixUnitaireHt;
    private BigDecimal tauxTva;

    public LigneFacture() {
    }

    public int getIdLigneFacture() {
        return idLigneFacture;
    }

    public void setIdLigneFacture(int idLigneFacture) {
        this.idLigneFacture = idLigneFacture;
    }

    public LigneBL getLigneBl() {
        return ligneBl;
    }

    public void setLigneBl(LigneBL ligneBl) {
        this.ligneBl = ligneBl;
    }

    public int getQuantiteFacturee() {
        return quantiteFacturee;
    }

    public void setQuantiteFacturee(int quantiteFacturee) {
        this.quantiteFacturee = quantiteFacturee;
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

    public BigDecimal calculateTotalHt() {
        if (prixUnitaireHt == null) {
            return BigDecimal.ZERO.setScale(3);
        }
        return MoneyUtils.calculateHt(quantiteFacturee, prixUnitaireHt);
    }

    public BigDecimal calculateTotalTva() {
        if (tauxTva == null) {
            return BigDecimal.ZERO.setScale(3);
        }
        return MoneyUtils.calculateTva(calculateTotalHt(), tauxTva);
    }

    public BigDecimal calculateTotalTtc() {
        return MoneyUtils.calculateTtc(calculateTotalHt(), calculateTotalTva());
    }
}