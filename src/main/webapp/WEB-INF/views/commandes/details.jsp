<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="java.util.List,tn.isg.gestioncommerciale.model.Commande,tn.isg.gestioncommerciale.model.LigneCommande,tn.isg.gestioncommerciale.model.Client,tn.isg.gestioncommerciale.model.Produit,tn.isg.gestioncommerciale.model.Role,tn.isg.gestioncommerciale.model.SessionUser,tn.isg.gestioncommerciale.model.StatutCommande,tn.isg.gestioncommerciale.util.WebUtils" %>
<%!
    private String cmdStatusClass(StatutCommande status) {
        if (status == null) return "badge-neutral";
        switch (status) {
            case BROUILLON: return "badge-neutral";
            case VALIDEE: return "badge-info";
            case PARTIELLEMENT_LIVREE: return "badge-warning";
            case LIVREE: return "badge-success";
            case ANNULEE: return "badge-danger";
            default: return "badge-neutral";
        }
    }
    private String cmdStatusLabel(StatutCommande status) {
        if (status == null) return "—";
        switch (status) {
            case BROUILLON: return "Brouillon";
            case VALIDEE: return "Validée";
            case PARTIELLEMENT_LIVREE: return "Partiellement livrée";
            case LIVREE: return "Livrée";
            case ANNULEE: return "Annulée";
            default: return "—";
        }
    }
%>
<%
    Commande odOrder = (Commande) request.getAttribute("commande");
    SessionUser odActor = WebUtils.getCurrentUser(request);
    boolean odCommercial = odActor != null && odActor.getRole() == Role.COMMERCIAL;
    boolean odDraft = odOrder != null && odOrder.getStatut() == StatutCommande.BROUILLON;
    boolean odCancelable = odOrder != null && (odDraft || odOrder.getStatut() == StatutCommande.VALIDEE);
%>
<!DOCTYPE html>
<html lang="fr">
<head>
    <%@ include file="/WEB-INF/views/common/head.jspf" %>
    <title>Détails commande | Gestion Commerciale</title>

</head>
<body>
<div class="app-layout">
    <%@ include file="/WEB-INF/views/common/sidebar.jspf" %>
    <div class="app-main">
        <%@ include file="/WEB-INF/views/common/header.jspf" %>
        <main class="main-content">
            <%@ include file="/WEB-INF/views/common/messages.jspf" %>
            <div class="page-header"><div><h1>Détails de la commande</h1><p>Consultez les lignes, les montants et le statut.</p></div><a class="btn btn-secondary" href="${pageContext.request.contextPath}/commandes">Retour à la liste</a></div>
            <% if (odOrder == null) { %><div class="alert alert-danger" role="alert">Commande introuvable.</div>
            <% } else { %>
            <section class="card" aria-labelledby="order-detail-title">
                <div class="toolbar"><h2 id="order-detail-title"><%= WebUtils.escapeHtml(odOrder.getNumero()) %></h2><span class="badge <%= cmdStatusClass(odOrder.getStatut()) %>"><%= cmdStatusLabel(odOrder.getStatut()) %></span></div>
                <dl class="detail-grid">
                    <div class="detail-item"><dt>Identifiant</dt><dd><%= odOrder.getIdCommande() %></dd></div>
                    <div class="detail-item"><dt>Date de commande</dt><dd><%= odOrder.getDateCommande() %></dd></div>
                    <div class="detail-item"><dt>Client</dt><dd><% if (odOrder.getClient() != null) { %><a href="${pageContext.request.contextPath}/clients?action=details&amp;id=<%= odOrder.getClient().getIdClient() %>"><%= WebUtils.escapeHtml(odOrder.getClient().getRaisonSociale()) %></a><% } else { %>—<% } %></dd></div>
                    <div class="detail-item"><dt>Créée par</dt><dd><%= odOrder.getUtilisateur() == null ? "—" : WebUtils.escapeHtml(odOrder.getUtilisateur().getPrenom() + " " + odOrder.getUtilisateur().getNom()) %></dd></div>
                </dl>
            </section>
            <section class="card" aria-labelledby="order-detail-lines">
                <h2 id="order-detail-lines">Produits commandés</h2>
                <% if (!odOrder.hasLines()) { %><p class="empty-state">Aucune ligne dans cette commande.</p>
                <% } else { %>
                <div class="table-wrap"><table class="data-table">
                    <thead><tr><th scope="col">Produit</th><th scope="col" class="number">Quantité</th><th scope="col" class="number">PU HT (DT)</th><th scope="col" class="number">TVA (%)</th><th scope="col" class="number">Total HT</th><th scope="col" class="number">Total TVA</th><th scope="col" class="number">Total TTC</th></tr></thead>
                    <tbody><% for (LigneCommande l : odOrder.getLignes()) { %>
                        <tr><td><a href="${pageContext.request.contextPath}/produits?action=details&amp;id=<%= l.getProduit().getIdProduit() %>"><%= WebUtils.escapeHtml(l.getProduit().getReference()) %> — <%= WebUtils.escapeHtml(l.getProduit().getDesignation()) %></a></td>
                        <td class="number"><%= l.getQuantite() %></td><td class="number"><%= l.getPrixUnitaireHt().toPlainString() %></td><td class="number"><%= l.getTauxTva().toPlainString() %></td><td class="number"><%= l.calculateTotalHt().toPlainString() %></td><td class="number"><%= l.calculateTotalTva().toPlainString() %></td><td class="number"><%= l.calculateTotalTtc().toPlainString() %></td></tr>
                    <% } %></tbody>
                </table></div>
                <% } %>
                <div class="totals">
                    <div class="total-row"><span>Total HT</span><strong><%= odOrder.calculateTotalHt().toPlainString() %> DT</strong></div>
                    <div class="total-row"><span>Total TVA</span><strong><%= odOrder.calculateTotalTva().toPlainString() %> DT</strong></div>
                    <div class="total-row grand-total"><span>Total TTC</span><strong><%= odOrder.calculateTotalTtc().toPlainString() %> DT</strong></div>
                </div>
            </section>
            <% if (odCommercial && odCancelable) { %>
            <section class="card" aria-labelledby="order-actions-title">
                <h2 id="order-actions-title">Actions sur la commande</h2>
                <% if (odDraft) { %><p class="text-muted">La validation ne diminue pas le stock. Elle est possible si la commande contient au moins une ligne et respecte les règles métier.</p><% } else { %><p class="text-muted">L'annulation est possible uniquement si aucune livraison n'a été validée. Le service vérifie cette condition.</p><% } %>
                <div class="actions">
                    <% if (odDraft) { %><a class="btn btn-secondary" href="${pageContext.request.contextPath}/commandes?action=edit&amp;id=<%= odOrder.getIdCommande() %>">Modifier la commande</a><% } %>
                    <% if (odDraft && odOrder.hasLines()) { %>
                    <form method="post" action="${pageContext.request.contextPath}/commandes"><input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}"><input type="hidden" name="action" value="validate"><input type="hidden" name="id" value="<%= odOrder.getIdCommande() %>"><button class="btn btn-success" type="submit">Valider la commande</button></form>
                    <% } %>
                    <form method="post" action="${pageContext.request.contextPath}/commandes"><input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}"><input type="hidden" name="action" value="cancel"><input type="hidden" name="id" value="<%= odOrder.getIdCommande() %>"><button class="btn btn-danger" type="submit">Annuler la commande</button></form>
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
