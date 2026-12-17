<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="java.util.List,tn.isg.gestioncommerciale.model.Commande,tn.isg.gestioncommerciale.model.LigneCommande,tn.isg.gestioncommerciale.model.Client,tn.isg.gestioncommerciale.model.Produit,tn.isg.gestioncommerciale.model.Role,tn.isg.gestioncommerciale.model.SessionUser,tn.isg.gestioncommerciale.model.StatutCommande,tn.isg.gestioncommerciale.util.WebUtils" %>
<%@ page import="java.time.LocalDate" %>
<%
    Commande ofOrder = (Commande) request.getAttribute("commande");
    List<Client> ofClients = (List<Client>) request.getAttribute("clients");
    List<Produit> ofProducts = (List<Produit>) request.getAttribute("produits");
    boolean ofEdit = Boolean.TRUE.equals(request.getAttribute("editMode"));
    SessionUser ofActor = WebUtils.getCurrentUser(request);
    boolean ofCommercial = ofActor != null && ofActor.getRole() == Role.COMMERCIAL;
    int ofClientId = ofOrder == null || ofOrder.getClient() == null ? 0 : ofOrder.getClient().getIdClient();
    LocalDate ofDate = ofOrder == null || ofOrder.getDateCommande() == null ? LocalDate.now() : ofOrder.getDateCommande();
    List<LigneCommande> ofLines = ofOrder == null || ofOrder.getLignes() == null ? java.util.Collections.emptyList() : ofOrder.getLignes();
    Object ofLimit = request.getAttribute("maxLines");
    int ofMax = ofLimit instanceof Number ? Math.min(200, Math.max(1, ((Number) ofLimit).intValue())) : 200;
%>
<!DOCTYPE html>
<html lang="fr">
<head>
    <%@ include file="/WEB-INF/views/common/head.jspf" %>
    <title>Formulaire commande | Gestion Commerciale</title>
    <script src="${pageContext.request.contextPath}/js/commande-form.js" defer></script>
</head>
<body>
<div class="app-layout">
    <%@ include file="/WEB-INF/views/common/sidebar.jspf" %>
    <div class="app-main">
        <%@ include file="/WEB-INF/views/common/header.jspf" %>
        <main class="main-content">
            <%@ include file="/WEB-INF/views/common/messages.jspf" %>
            <div class="page-header"><div><h1><%= ofEdit ? "Modifier la commande" : "Nouvelle commande" %></h1><p>Préparez un brouillon avant validation.</p></div><a class="btn btn-secondary" href="${pageContext.request.contextPath}/commandes">Retour à la liste</a></div>
            <% if (!ofCommercial) { %><div class="alert alert-danger" role="alert">Action non autorisée.</div>
            <% } else if (ofEdit && (ofOrder == null || ofOrder.getStatut() != StatutCommande.BROUILLON)) { %><div class="alert alert-danger" role="alert">Cette commande ne peut pas être modifiée.</div>
            <% } else if (ofClients == null || ofProducts == null) { %><div class="alert alert-danger" role="alert">Le catalogue ou les clients sont indisponibles.</div>
            <% } else { %>
            <form id="order-form" method="post" action="${pageContext.request.contextPath}/commandes" data-max-lines="<%= ofMax %>">
                <input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}">
                <input type="hidden" name="action" value="<%= ofEdit ? "update" : "create" %>">
                <% if (ofEdit) { %><input type="hidden" name="id" value="<%= ofOrder.getIdCommande() %>"><% } %>
                <section class="card" aria-labelledby="order-info-title">
                    <h2 id="order-info-title">Informations de la commande</h2>
                    <div class="form-grid">
                        <div class="form-group"><label for="idClient">Client *</label><select class="form-control" id="idClient" name="idClient" required>
                            <option value="">Sélectionner un client</option>
                            <% for (Client c : ofClients) { if (c.isActif() || c.getIdClient() == ofClientId) { %>
                            <option value="<%= c.getIdClient() %>" <%= c.getIdClient() == ofClientId ? "selected" : "" %>><%= WebUtils.escapeHtml(c.getRaisonSociale()) %><%= c.isActif() ? "" : " (inactif)" %></option>
                            <% } } %>
                        </select></div>
                        <div class="form-group"><label for="dateCommande">Date de commande *</label><input class="form-control" type="date" id="dateCommande" name="dateCommande" value="<%= ofDate %>" required></div>
                    </div>
                </section>
                <section class="card" aria-labelledby="order-lines-title">
                    <div class="toolbar"><h2 id="order-lines-title">Lignes de commande</h2><button class="btn btn-secondary" type="button" id="add-order-line" hidden>+ Ajouter une ligne</button></div>
                    <p class="text-muted">Les prix des nouvelles lignes sont déterminés par le serveur. Les prix historiques des lignes existantes sont conservés.</p>
                    <div class="table-wrap"><table class="data-table">
                        <thead><tr><th scope="col">Produit</th><th scope="col">Quantité</th><th scope="col">Prix HT unitaire (DT)</th><th scope="col">TVA (%)</th><th scope="col">Action</th></tr></thead>
                        <tbody id="order-lines">
                        <% for (LigneCommande l : ofLines) { Produit p = l.getProduit(); %>
                        <tr data-order-line>
                            <td><input type="hidden" name="idLigne" value="<%= l.getIdLigne() %>"><input type="hidden" name="idProduit" value="<%= p.getIdProduit() %>"><strong><%= WebUtils.escapeHtml(p.getReference()) %> — <%= WebUtils.escapeHtml(p.getDesignation()) %></strong><br><small class="text-muted">Produit de la ligne existante<%= p.isActif() ? "" : " (inactif)" %></small></td>
                            <td><input class="form-control" type="number" name="quantite" aria-label="Quantité" min="1" max="2147483647" step="1" value="<%= l.getQuantite() %>" required></td>
                            <td><%= l.getPrixUnitaireHt().toPlainString() %></td><td><%= l.getTauxTva().toPlainString() %></td>
                            <td><button type="button" class="btn btn-danger btn-sm" data-remove-line hidden>Retirer</button></td>
                        </tr>
                        <% } %>
                        </tbody>
                    </table></div>
                    <template id="order-line-template">
                        <tr data-order-line>
                            <td><input type="hidden" name="idLigne" value="0"><select class="form-control" name="idProduit" aria-label="Produit" required><option value="">Sélectionner un produit</option>
                                <% for (Produit p : ofProducts) { if (p.isActif()) { %>
                                <option value="<%= p.getIdProduit() %>"><%= WebUtils.escapeHtml(p.getReference()) %> — <%= WebUtils.escapeHtml(p.getDesignation()) %></option>
                                <% } } %>
                            </select></td>
                            <td><input class="form-control" type="number" name="quantite" aria-label="Quantité" min="1" max="2147483647" step="1" value="1" required></td>
                            <td class="text-muted">Calculé à l'enregistrement</td><td class="text-muted">Catalogue</td>
                            <td><button type="button" class="btn btn-danger btn-sm" data-remove-line>Retirer</button></td>
                        </tr>
                    </template>
                    <p id="order-empty" class="empty-state" <%= ofLines.isEmpty() ? "" : "hidden" %>>Aucune ligne. Un brouillon vide est autorisé.</p>
                    <p id="order-line-count" class="form-help" aria-live="polite"><%= ofLines.size() %> / <%= ofMax %> lignes</p>
                    <noscript><p class="alert alert-warning">Activez JavaScript pour ajouter ou retirer des lignes.</p></noscript>
                </section>
                <section class="card" aria-labelledby="order-save-title">
                    <h2 id="order-save-title">Enregistrement</h2>
                    <p class="text-muted">Les totaux HT, TVA et TTC sont calculés côté Java et affichés dans les détails après enregistrement. La validation est une opération séparée.</p>
                    <div class="form-actions"><button class="btn btn-primary" type="submit"><%= ofEdit ? "Enregistrer les modifications" : "Enregistrer le brouillon" %></button><a class="btn btn-secondary" href="${pageContext.request.contextPath}/commandes<%= ofEdit ? "?action=details&amp;id=" + ofOrder.getIdCommande() : "" %>">Annuler</a></div>
                </section>
            </form>
            <% } %>
        </main>
        <%@ include file="/WEB-INF/views/common/footer.jspf" %>
    </div>
</div>
</body>
</html>
