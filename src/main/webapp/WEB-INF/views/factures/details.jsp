<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="tn.isg.gestioncommerciale.model.Facture,tn.isg.gestioncommerciale.model.LigneFacture,tn.isg.gestioncommerciale.model.LigneCommande,tn.isg.gestioncommerciale.model.Role,tn.isg.gestioncommerciale.model.SessionUser,tn.isg.gestioncommerciale.model.StatutFacture,tn.isg.gestioncommerciale.util.WebUtils" %>
<%!
    private String facStatusClass(StatutFacture status) {
        if (status == null) return "badge-neutral";
        switch (status) {
            case NON_REGLEE: return "badge-danger";
            case PARTIELLEMENT_REGLEE: return "badge-warning";
            case REGLEE: return "badge-success";
            default: return "badge-neutral";
        }
    }
    private String facStatusLabel(StatutFacture status) {
        if (status == null) return "—";
        switch (status) {
            case NON_REGLEE: return "Non réglée";
            case PARTIELLEMENT_REGLEE: return "Partiellement réglée";
            case REGLEE: return "Réglée";
            default: return "—";
        }
    }
%>
<%
    Facture fdFacture = (Facture) request.getAttribute("facture");
    SessionUser fdActor = WebUtils.getCurrentUser(request);
    boolean fdComptable = fdActor != null && fdActor.getRole() == Role.COMPTABLE;
    boolean fdPayable = fdFacture != null && fdFacture.getStatut() != StatutFacture.REGLEE;
%>
<!DOCTYPE html>
<html lang="fr">
<head>
    <%@ include file="/WEB-INF/views/common/head.jspf" %>
    <title>Détails facture | Gestion Commerciale</title>
</head>
<body>
<div class="app-layout">
    <%@ include file="/WEB-INF/views/common/sidebar.jspf" %>
    <div class="app-main">
        <%@ include file="/WEB-INF/views/common/header.jspf" %>
        <main class="main-content">
            <%@ include file="/WEB-INF/views/common/messages.jspf" %>
            <div class="page-header">
                <div>
                    <h1>Détails de la facture</h1>
                    <p>Consultez les montants facturés, les lignes et le suivi des règlements.</p>
                </div>
                <a class="btn btn-secondary" href="${pageContext.request.contextPath}/factures">Retour à la liste</a>
            </div>

            <% if (fdFacture == null) { %>
                <div class="alert alert-danger" role="alert">Facture introuvable.</div>
            <% } else { %>
            <section class="card" aria-labelledby="invoice-detail-title">
                <div class="toolbar">
                    <h2 id="invoice-detail-title"><%= WebUtils.escapeHtml(fdFacture.getNumero()) %></h2>
                    <span class="badge <%= facStatusClass(fdFacture.getStatut()) %>"><%= facStatusLabel(fdFacture.getStatut()) %></span>
                </div>
                <dl class="detail-grid">
                    <div class="detail-item"><dt>Identifiant facture</dt><dd><%= fdFacture.getIdFacture() %></dd></div>
                    <div class="detail-item"><dt>Date de facture</dt><dd><%= fdFacture.getDateFacture() %></dd></div>
                    <div class="detail-item"><dt>Bon de livraison</dt><dd><% if (fdFacture.getBonLivraison() != null) { %><a href="${pageContext.request.contextPath}/livraisons?action=details&amp;id=<%= fdFacture.getBonLivraison().getIdBl() %>"><%= WebUtils.escapeHtml(fdFacture.getBonLivraison().getNumero()) %></a><% } else { %>—<% } %></dd></div>
                    <div class="detail-item"><dt>Commande d'origine</dt><dd><% if (fdFacture.getBonLivraison() != null && fdFacture.getBonLivraison().getCommande() != null) { %><a href="${pageContext.request.contextPath}/commandes?action=details&amp;id=<%= fdFacture.getBonLivraison().getCommande().getIdCommande() %>"><%= WebUtils.escapeHtml(fdFacture.getBonLivraison().getCommande().getNumero()) %></a><% } else { %>—<% } %></dd></div>
                    <div class="detail-item"><dt>Client</dt><dd><% if (fdFacture.getBonLivraison() != null && fdFacture.getBonLivraison().getCommande() != null && fdFacture.getBonLivraison().getCommande().getClient() != null) { %><a href="${pageContext.request.contextPath}/clients?action=details&amp;id=<%= fdFacture.getBonLivraison().getCommande().getClient().getIdClient() %>"><%= WebUtils.escapeHtml(fdFacture.getBonLivraison().getCommande().getClient().getRaisonSociale()) %></a><% } else { %>—<% } %></dd></div>
                </dl>
            </section>

            <section class="card" aria-labelledby="invoice-lines-title">
                <h2 id="invoice-lines-title">Lignes facturées</h2>
                <% if (!fdFacture.hasLines()) { %>
                    <p class="empty-state">Aucune ligne dans cette facture.</p>
                <% } else { %>
                <div class="table-wrap">
                    <table class="data-table">
                        <thead>
                            <tr>
                                <th scope="col">Produit</th>
                                <th scope="col" class="number">Quantité facturée</th>
                                <th scope="col" class="number">PU HT (DT)</th>
                                <th scope="col" class="number">TVA (%)</th>
                                <th scope="col" class="number">Total HT</th>
                                <th scope="col" class="number">Total TVA</th>
                                <th scope="col" class="number">Total TTC</th>
                            </tr>
                        </thead>
                        <tbody>
                        <% for (LigneFacture line : fdFacture.getLignes()) {
                            LigneCommande lc = line.getLigneBl().getLigneCommande();
                        %>
                            <tr>
                                <td><a href="${pageContext.request.contextPath}/produits?action=details&amp;id=<%= lc.getProduit().getIdProduit() %>"><%= WebUtils.escapeHtml(lc.getProduit().getReference()) %> — <%= WebUtils.escapeHtml(lc.getProduit().getDesignation()) %></a></td>
                                <td class="number"><strong><%= line.getQuantiteFacturee() %></strong></td>
                                <td class="number"><%= line.getPrixUnitaireHt().toPlainString() %></td>
                                <td class="number"><%= line.getTauxTva().toPlainString() %></td>
                                <td class="number"><%= line.calculateTotalHt().toPlainString() %></td>
                                <td class="number"><%= line.calculateTotalTva().toPlainString() %></td>
                                <td class="number"><%= line.calculateTotalTtc().toPlainString() %></td>
                            </tr>
                        <% } %>
                        </tbody>
                    </table>
                </div>
                <% } %>

                <div class="totals">
                    <div class="total-row"><span>Montant HT</span><strong><%= fdFacture.getMontantHt().toPlainString() %> DT</strong></div>
                    <div class="total-row"><span>Montant TVA</span><strong><%= fdFacture.getMontantTva().toPlainString() %> DT</strong></div>
                    <div class="total-row grand-total"><span>Montant TTC</span><strong><%= fdFacture.getMontantTtc().toPlainString() %> DT</strong></div>
                    <div class="total-row"><span>Déjà réglé</span><strong><%= fdFacture.getMontantRegle().toPlainString() %> DT</strong></div>
                    <div class="total-row"><span>Reste à payer</span><strong><%= fdFacture.calculateResteAPayer().toPlainString() %> DT</strong></div>
                </div>
            </section>

            <% if (fdComptable && fdPayable) { %>
            <section class="card" aria-labelledby="invoice-payment-action">
                <h2 id="invoice-payment-action">Règlement</h2>
                <p class="text-muted">Cette facture présente un solde restant à payer de <strong><%= fdFacture.calculateResteAPayer().toPlainString() %> DT</strong>.</p>
                <div class="actions">
                    <a class="btn btn-success" href="${pageContext.request.contextPath}/reglements?action=new&amp;factureId=<%= fdFacture.getIdFacture() %>">+ Enregistrer un règlement</a>
                </div>
            </section>
            <% } %>
            <% } %>
        </main>
        <%@ include file="/WEB-INF/views/common/footer.jspf" %>
    </div>
</div>
</body>
</html>