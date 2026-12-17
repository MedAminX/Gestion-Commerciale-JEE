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
    List<Commande> olOrders = (List<Commande>) request.getAttribute("commandes");
    SessionUser olActor = WebUtils.getCurrentUser(request);
    boolean olCommercial = olActor != null && olActor.getRole() == Role.COMMERCIAL;
    String olClient = request.getParameter("idClient");
    String olStart = request.getParameter("startDate");
    String olEnd = request.getParameter("endDate");
    String olStatus = request.getParameter("statut");
%>
<!DOCTYPE html>
<html lang="fr">
<head>
    <%@ include file="/WEB-INF/views/common/head.jspf" %>
    <title>Gestion des commandes | Gestion Commerciale</title>

</head>
<body>
<div class="app-layout">
    <%@ include file="/WEB-INF/views/common/sidebar.jspf" %>
    <div class="app-main">
        <%@ include file="/WEB-INF/views/common/header.jspf" %>
        <main class="main-content">
            <%@ include file="/WEB-INF/views/common/messages.jspf" %>
            <div class="page-header">
                <div><h1>Gestion des commandes</h1><p>Consultez et suivez les commandes clients.</p></div>
                <% if (olCommercial) { %>
                <a class="btn btn-primary" href="${pageContext.request.contextPath}/commandes?action=new">+ Nouvelle commande</a>
                <% } %>
            </div>
            <section class="card" aria-labelledby="order-search-title">
                <h2 id="order-search-title">Recherche des commandes</h2>
                <form method="get" action="${pageContext.request.contextPath}/commandes">
                    <input type="hidden" name="action" value="search">
                    <div class="form-grid">
                        <div class="form-group"><label for="idClient">ID client</label><input class="form-control" type="number" min="1" max="2147483647" step="1" id="idClient" name="idClient" value="<%= olClient == null ? "" : WebUtils.escapeHtml(olClient) %>" placeholder="Tous les clients"></div>
                        <div class="form-group"><label for="statut">Statut</label><select class="form-control" id="statut" name="statut"><option value="">Tous les statuts</option>
                            <% for (StatutCommande s : StatutCommande.values()) { %>
                            <option value="<%= s.name() %>" <%= s.name().equals(olStatus) ? "selected" : "" %>><%= cmdStatusLabel(s) %></option>
                            <% } %>
                        </select></div>
                        <div class="form-group"><label for="startDate">Date début</label><input class="form-control" type="date" id="startDate" name="startDate" value="<%= olStart == null ? "" : WebUtils.escapeHtml(olStart) %>"></div>
                        <div class="form-group"><label for="endDate">Date fin</label><input class="form-control" type="date" id="endDate" name="endDate" value="<%= olEnd == null ? "" : WebUtils.escapeHtml(olEnd) %>"></div>
                    </div>
                    <div class="form-actions"><button type="submit" class="btn btn-primary">Rechercher</button><a class="btn btn-secondary" href="${pageContext.request.contextPath}/commandes">Réinitialiser</a></div>
                </form>
            </section>
            <section class="card" aria-labelledby="order-list-title">
                <div class="toolbar"><h2 id="order-list-title">Liste des commandes</h2><% if (olOrders != null) { %><span class="text-muted">Nombre de commandes : <%= olOrders.size() %></span><% } %></div>
                <% if (olOrders == null) { %><div class="alert alert-danger" role="alert">La liste des commandes est indisponible.</div>
                <% } else if (olOrders.isEmpty()) { %><p class="empty-state">Aucune commande trouvée.</p>
                <% } else { %>
                <div class="table-wrap"><table class="data-table">
                    <thead><tr><th scope="col">Numéro</th><th scope="col">Date</th><th scope="col">Client</th><th scope="col" class="number">HT (DT)</th><th scope="col" class="number">TVA (DT)</th><th scope="col" class="number">TTC (DT)</th><th scope="col">Statut</th><th scope="col">Actions</th></tr></thead>
                    <tbody>
                    <% for (Commande o : olOrders) { %>
                    <tr>
                        <td><strong><%= WebUtils.escapeHtml(o.getNumero()) %></strong></td>
                        <td><%= o.getDateCommande() %></td>
                        <td><%= o.getClient() == null ? "—" : WebUtils.escapeHtml(o.getClient().getRaisonSociale()) %></td>
                        <td class="number"><%= o.calculateTotalHt().toPlainString() %></td>
                        <td class="number"><%= o.calculateTotalTva().toPlainString() %></td>
                        <td class="number"><strong><%= o.calculateTotalTtc().toPlainString() %></strong></td>
                        <td><span class="badge <%= cmdStatusClass(o.getStatut()) %>"><%= cmdStatusLabel(o.getStatut()) %></span></td>
                        <td><div class="actions"><a class="btn btn-secondary btn-sm" href="${pageContext.request.contextPath}/commandes?action=details&amp;id=<%= o.getIdCommande() %>">Détails</a>
                        <% if (olCommercial && o.getStatut() == StatutCommande.BROUILLON) { %><a class="btn btn-secondary btn-sm" href="${pageContext.request.contextPath}/commandes?action=edit&amp;id=<%= o.getIdCommande() %>">Modifier</a><% } %></div></td>
                    </tr>
                    <% } %>
                    </tbody>
                </table></div>
                <% } %>
            </section>
        </main>
        <%@ include file="/WEB-INF/views/common/footer.jspf" %>
    </div>
</div>
</body>
</html>
