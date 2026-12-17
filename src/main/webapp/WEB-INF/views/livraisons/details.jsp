<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="tn.isg.gestioncommerciale.model.BonLivraison,tn.isg.gestioncommerciale.model.LigneBL,tn.isg.gestioncommerciale.model.LigneCommande,tn.isg.gestioncommerciale.model.Role,tn.isg.gestioncommerciale.model.SessionUser,tn.isg.gestioncommerciale.model.StatutBL,tn.isg.gestioncommerciale.util.WebUtils" %>
<%!
    private String blStatusClass(StatutBL status) {
        if (status == null) return "badge-neutral";
        switch (status) {
            case BROUILLON: return "badge-neutral";
            case VALIDEE: return "badge-success";
            case ANNULEE: return "badge-danger";
            default: return "badge-neutral";
        }
    }
    private String blStatusLabel(StatutBL status) {
        if (status == null) return "—";
        switch (status) {
            case BROUILLON: return "Brouillon";
            case VALIDEE: return "Validée";
            case ANNULEE: return "Annulée";
            default: return "—";
        }
    }
%>
<%
    BonLivraison bdBl = (BonLivraison) request.getAttribute("bonLivraison");
    SessionUser bdActor = WebUtils.getCurrentUser(request);
    boolean bdMagasinier = bdActor != null && bdActor.getRole() == Role.MAGASINIER;
    boolean bdComptable = bdActor != null && bdActor.getRole() == Role.COMPTABLE;
    boolean bdDraft = bdBl != null && bdBl.getStatut() == StatutBL.BROUILLON;
    boolean bdValidated = bdBl != null && bdBl.getStatut() == StatutBL.VALIDEE;
%>
<!DOCTYPE html>
<html lang="fr">
<head>
    <%@ include file="/WEB-INF/views/common/head.jspf" %>
    <title>Détails bon de livraison | Gestion Commerciale</title>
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
                    <h1>Détails du bon de livraison</h1>
                    <p>Consultez les produits livrés et le statut du document.</p>
                </div>
                <a class="btn btn-secondary" href="${pageContext.request.contextPath}/livraisons">Retour à la liste</a>
            </div>

            <% if (bdBl == null) { %>
                <div class="alert alert-danger" role="alert">Bon de livraison introuvable.</div>
            <% } else { %>
            <section class="card" aria-labelledby="bl-detail-title">
                <div class="toolbar">
                    <h2 id="bl-detail-title"><%= WebUtils.escapeHtml(bdBl.getNumero()) %></h2>
                    <span class="badge <%= blStatusClass(bdBl.getStatut()) %>"><%= blStatusLabel(bdBl.getStatut()) %></span>
                </div>
                <dl class="detail-grid">
                    <div class="detail-item"><dt>Identifiant BL</dt><dd><%= bdBl.getIdBl() %></dd></div>
                    <div class="detail-item"><dt>Date de livraison</dt><dd><%= bdBl.getDateBl() %></dd></div>
                    <div class="detail-item"><dt>Commande associée</dt><dd><% if (bdBl.getCommande() != null) { %><a href="${pageContext.request.contextPath}/commandes?action=details&amp;id=<%= bdBl.getCommande().getIdCommande() %>"><%= WebUtils.escapeHtml(bdBl.getCommande().getNumero()) %></a><% } else { %>—<% } %></dd></div>
                    <div class="detail-item"><dt>Client</dt><dd><% if (bdBl.getCommande() != null && bdBl.getCommande().getClient() != null) { %><a href="${pageContext.request.contextPath}/clients?action=details&amp;id=<%= bdBl.getCommande().getClient().getIdClient() %>"><%= WebUtils.escapeHtml(bdBl.getCommande().getClient().getRaisonSociale()) %></a><% } else { %>—<% } %></dd></div>
                    <div class="detail-item"><dt>Facturation</dt><dd><% if (bdBl.isFacturee()) { %><span class="badge badge-success">Facturée</span><% } else if (bdValidated) { %><span class="badge badge-warning">En attente de facturation</span><% } else { %><span class="badge badge-neutral">Non facturable</span><% } %></dd></div>
                </dl>
            </section>

            <section class="card" aria-labelledby="bl-lines-detail-title">
                <h2 id="bl-lines-detail-title">Produits livrés</h2>
                <% if (!bdBl.hasLines()) { %>
                    <p class="empty-state">Aucune ligne dans ce bon de livraison.</p>
                <% } else { %>
                <div class="table-wrap">
                    <table class="data-table">
                        <thead>
                            <tr>
                                <th scope="col">Produit</th>
                                <th scope="col" class="number">Quantité livrée</th>
                                <th scope="col" class="number">PU HT (DT)</th>
                                <th scope="col" class="number">TVA (%)</th>
                                <th scope="col" class="number">Total HT</th>
                                <th scope="col" class="number">Total TVA</th>
                                <th scope="col" class="number">Total TTC</th>
                            </tr>
                        </thead>
                        <tbody>
                        <% for (LigneBL line : bdBl.getLignes()) {
                            LigneCommande lc = line.getLigneCommande();
                        %>
                            <tr>
                                <td><a href="${pageContext.request.contextPath}/produits?action=details&amp;id=<%= lc.getProduit().getIdProduit() %>"><%= WebUtils.escapeHtml(lc.getProduit().getReference()) %> — <%= WebUtils.escapeHtml(lc.getProduit().getDesignation()) %></a></td>
                                <td class="number"><strong><%= line.getQuantiteLivree() %></strong></td>
                                <td class="number"><%= lc.getPrixUnitaireHt().toPlainString() %></td>
                                <td class="number"><%= lc.getTauxTva().toPlainString() %></td>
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
                    <div class="total-row"><span>Total HT livré</span><strong><%= bdBl.calculateTotalHt().toPlainString() %> DT</strong></div>
                    <div class="total-row"><span>Total TVA livrée</span><strong><%= bdBl.calculateTotalTva().toPlainString() %> DT</strong></div>
                    <div class="total-row grand-total"><span>Total TTC livré</span><strong><%= bdBl.calculateTotalTtc().toPlainString() %> DT</strong></div>
                </div>
            </section>

            <% if (bdMagasinier && bdDraft) { %>
            <section class="card" aria-labelledby="bl-actions-title">
                <h2 id="bl-actions-title">Actions sur le bon de livraison</h2>
                <p class="text-muted">La validation décrémente définitivement le stock des produits livrés et met à jour le statut de la commande. Un BL validé ne peut plus être annulé.</p>
                <div class="actions">
                    <form method="post" action="${pageContext.request.contextPath}/livraisons">
                        <input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}">
                        <input type="hidden" name="action" value="validate">
                        <input type="hidden" name="id" value="<%= bdBl.getIdBl() %>">
                        <button class="btn btn-success" type="submit">Valider le bon de livraison</button>
                    </form>
                    <form method="post" action="${pageContext.request.contextPath}/livraisons">
                        <input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}">
                        <input type="hidden" name="action" value="cancel">
                        <input type="hidden" name="id" value="<%= bdBl.getIdBl() %>">
                        <button class="btn btn-danger" type="submit">Annuler le brouillon</button>
                    </form>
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