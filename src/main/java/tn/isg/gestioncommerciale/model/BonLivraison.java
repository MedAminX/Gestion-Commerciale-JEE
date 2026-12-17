package tn.isg.gestioncommerciale.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import tn.isg.gestioncommerciale.util.MoneyUtils;

public class BonLivraison {

    private int idBl;
    private String numero;
    private LocalDate dateBl;
    private StatutBL statut = StatutBL.BROUILLON;
    private Commande commande;
    private List<LigneBL> lignes = new ArrayList<>();
    private boolean facturee;

    public BonLivraison() {
    }

    public int getIdBl() {
        return idBl;
    }

    public void setIdBl(int idBl) {
        this.idBl = idBl;
    }

    public String getNumero() {
        return numero;
    }

    public void setNumero(String numero) {
        this.numero = numero;
    }

    public LocalDate getDateBl() {
        return dateBl;
    }

    public void setDateBl(LocalDate dateBl) {
        this.dateBl = dateBl;
    }

    public StatutBL getStatut() {
        return statut;
    }

    public void setStatut(StatutBL statut) {
        this.statut = statut;
    }

    public Commande getCommande() {
        return commande;
    }

    public void setCommande(Commande commande) {
        this.commande = commande;
    }

    public List<LigneBL> getLignes() {
        return lignes;
    }

    public void setLignes(List<LigneBL> lignes) {
        this.lignes = new ArrayList<>(List.copyOf(lignes));
    }

    public boolean isFacturee() {
        return facturee;
    }

    public void setFacturee(boolean facturee) {
        this.facturee = facturee;
    }

    public void addLine(LigneBL ligne) {
        lignes.add(Objects.requireNonNull(ligne));
    }

    public boolean hasLines() {
        return !lignes.isEmpty();
    }

    public BigDecimal calculateTotalHt() {
        BigDecimal total = BigDecimal.ZERO.setScale(3);
        for (LigneBL ligne : lignes) {
            total = total.add(ligne.calculateTotalHt());
        }
        return total;
    }

    public BigDecimal calculateTotalTva() {
        BigDecimal total = BigDecimal.ZERO.setScale(3);
        for (LigneBL ligne : lignes) {
            total = total.add(ligne.calculateTotalTva());
        }
        return total;
    }

    public BigDecimal calculateTotalTtc() {
        return MoneyUtils.calculateTtc(
                calculateTotalHt(), calculateTotalTva());
    }
}