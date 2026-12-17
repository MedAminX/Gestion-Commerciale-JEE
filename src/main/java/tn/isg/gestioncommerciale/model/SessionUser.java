/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */

package tn.isg.gestioncommerciale.model;

public final class SessionUser {

    // Private immutable attributes
    private final int idUtilisateur;
    private final String nom;
    private final String prenom;
    private final String email;
    private final Role role;

    // Constructor
    public SessionUser(
            int idUtilisateur,
            String nom,
            String prenom,
            String email,
            Role role) {

        this.idUtilisateur = idUtilisateur;
        this.nom = nom;
        this.prenom = prenom;
        this.email = email;
        this.role = role;
    }

    // Getters
    public int getIdUtilisateur() {
        return idUtilisateur;
    }

    public String getNom() {
        return nom;
    }

    public String getPrenom() {
        return prenom;
    }

    public String getEmail() {
        return email;
    }

    public Role getRole() {
        return role;
    }
}

