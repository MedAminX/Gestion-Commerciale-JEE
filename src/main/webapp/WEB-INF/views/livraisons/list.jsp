<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="java.util.List,tn.isg.gestioncommerciale.model.Commande,tn.isg.gestioncommerciale.model.BonLivraison,tn.isg.gestioncommerciale.model.Role,tn.isg.gestioncommerciale.model.SessionUser,tn.isg.gestioncommerciale.model.StatutCommande,tn.isg.gestioncommerciale.model.StatutBL,tn.isg.gestioncommerciale.util.WebUtils" %>
<%!
    private String cmdStatusClass(StatutCommande status) {
        if (status == null) return "badge-neutral";
        switch (status) {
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
            case VALIDEE: return "Validée";
            case PARTIELLEMENT_LIVREE: return "Partiellement livrée";
            case LIVREE: return "Livrée";
            case ANNULEE: return "Annulée";
            default: return "Brouillon";
        }
    }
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
    @SuppressWarnings("unchecked")
    List<Commande> dlOrders = (List<Commande>) request.getAttribute("deliverableOrders");
    @SuppressWarnings("unchecked")
    List<BonLivraison> dlDeliveries = (List<BonLivraison>) request.getAttribute("livraisons");
    SessionUser dlActor = WebUtils.getCurrentUser(request);
    boolean dlMagasinier = dlActor != null && dlActor.getRole() == Role.MAGASINIER;
%>
<!DOCTYPE html>
<html lang="fr">
<head>
    <%@ include file="/WEB-INF/views/common/head.jspf" %>
    <title>Gestion des livraisons | Gestion Commerciale</title>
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
                    <h1>Gestion des bons de livraison</h1>
                    <p>Préparez, validez et suivez les livraisons clients.</p>
                </div>
            </div>

            <section class="card" aria-labelledby="deliverable-orders-title">
                <div class="toolbar">
                    <h2 id="deliverable-orders-title">Commandes validées en attente de livraison</h2>
                    <% if (dlOrders != null) { %><span class="text-muted">À livrer : <%= dlOrders.size() %></span><% } %>
                </div>
                <% if (dlOrders == null || dlOrders.isEmpty()) { %>
                    <p class="empty-state">Aucune commande validée en attente de livraison.</p>
                <% } else { %>
                <div class="table-wrap">
                    <table class="data-table">
                        <thead>
                            <tr>
                                <th scope="col">N° Commande</th>
                                <th scope="col">Date</th>
                                <th scope="col">Client</th>
                                <th scope="col" class="number">Total TTC (DT)</th>
                                <th scope="col">Statut</th>
                                <th scope="col">Actions</th>
                            </tr>
                        </thead>
                        <tbody>
                        <% for (Commande cmd : dlOrders) { %>
                            <tr>
                                <td><strong><%= WebUtils.escapeHtml(cmd.getNumero()) %></strong></td>
                                <td><%= cmd.getDateCommande() %></td>
                                <td><%= cmd.getClient() == null ? "—" : WebUtils.escapeHtml(cmd.getClient().getRaisonSociale()) %></td>
                                <td class="number"><strong><%= cmd.calculateTotalTtc().toPlainString() %></strong></td>
                                <td><span class="badge <%= cmdStatusClass(cmd.getStatut()) %>"><%= cmdStatusLabel(cmd.getStatut()) %></span></td>
                                <td>
                                    <div class="actions">
                                        <a class="btn btn-secondary btn-sm" href="${pageContext.request.contextPath}/commandes?action=details&amp;id=<%= cmd.getIdCommande() %>">Détails commande</a>
                                        <% if (dlMagasinier) { %>
                                        <a class="btn btn-primary btn-sm" href="${pageContext.request.contextPath}/livraisons?action=new&amp;commandeId=<%= cmd.getIdCommande() %>">+ Préparer un BL</a>
                                        <% } %>
                                    </div>
                                </td>
                            </tr>
                        <% } %>
                        </tbody>
                    </table>
                </div>
                <% } %>
            </section>

            <section class="card" aria-labelledby="deliveries-list-title">
                <div class="toolbar">
                    <h2 id="deliveries-list-title">Historique des bons de livraison</h2>
                    <% if (dlDeliveries != null) { %><span class="text-muted">Total BL : <%= dlDeliveries.size() %></span><% } %>
                </div>
                <% if (dlDeliveries == null || dlDeliveries.isEmpty()) { %>
                    <p class="empty-state">Aucun bon de livraison enregistré.</p>
                <% } else { %>
                <div class="table-wrap">
                    <table class="data-table">
                        <thead>
                            <tr>
                                <th scope="col">N° BL</th>
                                <th scope="col">Date BL</th>
                                <th scope="col">Commande</th>
                                <th scope="col">Client</th>
                                <th scope="col" class="number">Valeur TTC (DT)</th>
                                <th scope="col">Statut</th>
                                <th scope="col">Actions</th>
                            </tr>
                        </thead>
                        <tbody>
                        <% for (BonLivraison bl : dlDeliveries) { %>
                            <tr>
                                <td><strong><%= WebUtils.escapeHtml(bl.getNumero()) %></strong></td>
                                <td><%= bl.getDateBl() %></td>
                                <td><%= bl.getCommande() == null ? "—" : WebUtils.escapeHtml(bl.getCommande().getNumero()) %></td>
                                <td><%= (bl.getCommande() == null || bl.getCommande().getClient() == null) ? "—" : WebUtils.escapeHtml(bl.getCommande().getClient().getRaisonSociale()) %></td>
                                <td class="number"><%= bl.calculateTotalTtc().toPlainString() %></td>
                                <td><span class="badge <%= blStatusClass(bl.getStatut()) %>"><%= blStatusLabel(bl.getStatut()) %></span></td>
                                <td>
                                    <div class="actions">
                                        <a class="btn btn-secondary btn-sm" href="${pageContext.request.contextPath}/livraisons?action=details&amp;id=<%= bl.getIdBl() %>">Détails</a>
                                    </div>
                                </td>
                            </tr>
                        <% } %>
                        </tbody>
                    </table>
                </div>
                <% } %>
            </section>
        </main>
        <%@ include file="/WEB-INF/views/common/footer.jspf" %>
    </div>
</div>
</body>
</html>