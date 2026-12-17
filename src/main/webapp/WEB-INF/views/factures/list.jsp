<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="java.util.List,tn.isg.gestioncommerciale.model.Facture,tn.isg.gestioncommerciale.model.BonLivraison,tn.isg.gestioncommerciale.model.Role,tn.isg.gestioncommerciale.model.SessionUser,tn.isg.gestioncommerciale.model.StatutFacture,tn.isg.gestioncommerciale.util.WebUtils" %>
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
    @SuppressWarnings("unchecked")
    List<Facture> flInvoices = (List<Facture>) request.getAttribute("factures");
    @SuppressWarnings("unchecked")
    List<BonLivraison> flBillable = (List<BonLivraison>) request.getAttribute("billableDeliveries");
    SessionUser flActor = WebUtils.getCurrentUser(request);
    boolean flComptable = flActor != null && flActor.getRole() == Role.COMPTABLE;
    String flNumero = request.getParameter("numero");
    String flClient = request.getParameter("idClient");
    String flStatus = request.getParameter("statut");
%>
<!DOCTYPE html>
<html lang="fr">
<head>
    <%@ include file="/WEB-INF/views/common/head.jspf" %>
    <title>Gestion des factures | Gestion Commerciale</title>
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
                    <h1>Gestion des factures</h1>
                    <p>Établissez et suivez les factures clients à partir des bons de livraison validés.</p>
                </div>
                <% if (flComptable) { %>
                <a class="btn btn-primary" href="${pageContext.request.contextPath}/factures?action=new">+ Nouvelle facture</a>
                <% } %>
            </div>

            <% if (flComptable && flBillable != null && !flBillable.isEmpty()) { %>
            <section class="card" aria-labelledby="billable-bl-title">
                <div class="toolbar">
                    <h2 id="billable-bl-title">Bons de livraison validés en attente de facturation</h2>
                    <span class="text-muted">À facturer : <%= flBillable.size() %></span>
                </div>
                <div class="table-wrap">
                    <table class="data-table">
                        <thead>
                            <tr>
                                <th scope="col">N° BL</th>
                                <th scope="col">Date BL</th>
                                <th scope="col">Commande</th>
                                <th scope="col">Client</th>
                                <th scope="col" class="number">Montant TTC (DT)</th>
                                <th scope="col">Action</th>
                            </tr>
                        </thead>
                        <tbody>
                        <% for (BonLivraison bl : flBillable) { %>
                            <tr>
                                <td><strong><%= WebUtils.escapeHtml(bl.getNumero()) %></strong></td>
                                <td><%= bl.getDateBl() %></td>
                                <td><%= bl.getCommande() == null ? "—" : WebUtils.escapeHtml(bl.getCommande().getNumero()) %></td>
                                <td><%= (bl.getCommande() == null || bl.getCommande().getClient() == null) ? "—" : WebUtils.escapeHtml(bl.getCommande().getClient().getRaisonSociale()) %></td>
                                <td class="number"><strong><%= bl.calculateTotalTtc().toPlainString() %></strong></td>
                                <td>
                                    <a class="btn btn-primary btn-sm" href="${pageContext.request.contextPath}/factures?action=new&amp;blId=<%= bl.getIdBl() %>">Facturer ce BL</a>
                                </td>
                            </tr>
                        <% } %>
                        </tbody>
                    </table>
                </div>
            </section>
            <% } %>

            <section class="card" aria-labelledby="invoice-search-title">
                <h2 id="invoice-search-title">Recherche des factures</h2>
                <form method="get" action="${pageContext.request.contextPath}/factures">
                    <input type="hidden" name="action" value="search">
                    <div class="form-grid">
                        <div class="form-group">
                            <label for="numero">Numéro de facture</label>
                            <input class="form-control" type="text" id="numero" name="numero" value="<%= flNumero == null ? "" : WebUtils.escapeHtml(flNumero) %>" placeholder="Ex : FAC0000000001">
                        </div>
                        <div class="form-group">
                            <label for="idClient">ID client</label>
                            <input class="form-control" type="number" min="1" max="2147483647" step="1" id="idClient" name="idClient" value="<%= flClient == null ? "" : WebUtils.escapeHtml(flClient) %>" placeholder="Tous les clients">
                        </div>
                        <div class="form-group">
                            <label for="statut">Statut de règlement</label>
                            <select class="form-control" id="statut" name="statut">
                                <option value="">Tous les statuts</option>
                                <% for (StatutFacture s : StatutFacture.values()) { %>
                                <option value="<%= s.name() %>" <%= s.name().equals(flStatus) ? "selected" : "" %>><%= facStatusLabel(s) %></option>
                                <% } %>
                            </select>
                        </div>
                    </div>
                    <div class="form-actions">
                        <button type="submit" class="btn btn-primary">Rechercher</button>
                        <a class="btn btn-secondary" href="${pageContext.request.contextPath}/factures">Réinitialiser</a>
                    </div>
                </form>
            </section>

            <section class="card" aria-labelledby="invoice-list-title">
                <div class="toolbar">
                    <h2 id="invoice-list-title">Liste des factures</h2>
                    <% if (flInvoices != null) { %><span class="text-muted">Nombre de factures : <%= flInvoices.size() %></span><% } %>
                </div>
                <% if (flInvoices == null || flInvoices.isEmpty()) { %>
                    <p class="empty-state">Aucune facture trouvée.</p>
                <% } else { %>
                <div class="table-wrap">
                    <table class="data-table">
                        <thead>
                            <tr>
                                <th scope="col">Numéro</th>
                                <th scope="col">Date</th>
                                <th scope="col">BL d'origine</th>
                                <th scope="col">Client</th>
                                <th scope="col" class="number">HT (DT)</th>
                                <th scope="col" class="number">TVA (DT)</th>
                                <th scope="col" class="number">TTC (DT)</th>
                                <th scope="col" class="number">Reste à payer</th>
                                <th scope="col">Statut</th>
                                <th scope="col">Actions</th>
                            </tr>
                        </thead>
                        <tbody>
                        <% for (Facture f : flInvoices) { %>
                            <tr>
                                <td><strong><%= WebUtils.escapeHtml(f.getNumero()) %></strong></td>
                                <td><%= f.getDateFacture() %></td>
                                <td><%= f.getBonLivraison() == null ? "—" : WebUtils.escapeHtml(f.getBonLivraison().getNumero()) %></td>
                                <td><%= (f.getBonLivraison() == null || f.getBonLivraison().getCommande() == null || f.getBonLivraison().getCommande().getClient() == null) ? "—" : WebUtils.escapeHtml(f.getBonLivraison().getCommande().getClient().getRaisonSociale()) %></td>
                                <td class="number"><%= f.getMontantHt().toPlainString() %></td>
                                <td class="number"><%= f.getMontantTva().toPlainString() %></td>
                                <td class="number"><strong><%= f.getMontantTtc().toPlainString() %></strong></td>
                                <td class="number"><%= f.calculateResteAPayer().toPlainString() %></td>
                                <td><span class="badge <%= facStatusClass(f.getStatut()) %>"><%= facStatusLabel(f.getStatut()) %></span></td>
                                <td>
                                    <div class="actions">
                                        <a class="btn btn-secondary btn-sm" href="${pageContext.request.contextPath}/factures?action=details&amp;id=<%= f.getIdFacture() %>">Détails</a>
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