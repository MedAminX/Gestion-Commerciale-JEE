/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */

package tn.isg.gestioncommerciale.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import tn.isg.gestioncommerciale.util.MoneyUtils;

public class Commande {

    // Private attributes
    private int idCommande;
    private String numero;
    private LocalDate dateCommande;
    private StatutCommande statut = StatutCommande.BROUILLON;
    private Client client;
    private Utilisateur utilisateur;
    private List<LigneCommande> lignes = new ArrayList<>();

    // No-argument constructor
    public Commande() {
    }

    // Getters and setters
    public int getIdCommande() {
        return idCommande;
    }

    public void setIdCommande(int idCommande) {
        this.idCommande = idCommande;
    }

    public String getNumero() {
        return numero;
    }

    public void setNumero(String numero) {
        this.numero = numero;
    }

    public LocalDate getDateCommande() {
        return dateCommande;
    }

    public void setDateCommande(LocalDate dateCommande) {
        this.dateCommande = dateCommande;
    }

    public StatutCommande getStatut() {
        return statut;
    }

    public void setStatut(StatutCommande statut) {
        this.statut = statut;
    }

    public Client getClient() {
        return client;
    }

    public void setClient(Client client) {
        this.client = client;
    }

    public Utilisateur getUtilisateur() {
        return utilisateur;
    }

    public void setUtilisateur(Utilisateur utilisateur) {
        this.utilisateur = utilisateur;
    }

    public List<LigneCommande> getLignes() {
        return lignes;
    }

    public void setLignes(List<LigneCommande> lignes) {
        this.lignes = new ArrayList<>(List.copyOf(lignes));
    }

    // Add an order line
    public void addLine(LigneCommande ligne) {
        lignes.add(Objects.requireNonNull(ligne));
    }

    // Remove an order line
    public void removeLine(LigneCommande ligne) {
        lignes.remove(ligne);
    }

    // Check whether the order contains lines
    public boolean hasLines() {
        return !lignes.isEmpty();
    }

    // Calculate the total amount excluding tax
    public BigDecimal calculateTotalHt() {

        BigDecimal total = BigDecimal.ZERO.setScale(3);

        for (LigneCommande ligne : lignes) {
            total = total.add(ligne.calculateTotalHt());
        }

        return total;
    }

    // Calculate the total VAT amount
    public BigDecimal calculateTotalTva() {

        BigDecimal total = BigDecimal.ZERO.setScale(3);

        for (LigneCommande ligne : lignes) {
            total = total.add(ligne.calculateTotalTva());
        }

        return total;
    }

    // Calculate the total amount including tax
    public BigDecimal calculateTotalTtc() {

        return MoneyUtils.calculateTtc(
                calculateTotalHt(),
                calculateTotalTva());
    }
}
