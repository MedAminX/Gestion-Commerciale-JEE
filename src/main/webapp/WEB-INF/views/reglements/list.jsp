<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="java.util.List,tn.isg.gestioncommerciale.model.Facture,tn.isg.gestioncommerciale.model.Reglement,tn.isg.gestioncommerciale.model.ModeReglement,tn.isg.gestioncommerciale.model.Role,tn.isg.gestioncommerciale.model.SessionUser,tn.isg.gestioncommerciale.model.StatutFacture,tn.isg.gestioncommerciale.util.WebUtils" %>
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
    private String modeLabel(ModeReglement mode) {
        if (mode == null) return "—";
        switch (mode) {
            case ESPECES: return "Espèces";
            case CHEQUE: return "Chèque";
            case VIREMENT: return "Virement";
            case AUTRE: return "Autre";
            default: return mode.name();
        }
    }
%>
<%
    @SuppressWarnings("unchecked")
    List<Facture> rlPayable = (List<Facture>) request.getAttribute("payableInvoices");
    @SuppressWarnings("unchecked")
    List<Reglement> rlPayments = (List<Reglement>) request.getAttribute("reglements");
    SessionUser rlActor = WebUtils.getCurrentUser(request);
    boolean rlComptable = rlActor != null && rlActor.getRole() == Role.COMPTABLE;
%>
<!DOCTYPE html>
<html lang="fr">
<head>
    <%@ include file="/WEB-INF/views/common/head.jspf" %>
    <title>Gestion des règlements | Gestion Commerciale</title>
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
                    <h1>Gestion des règlements</h1>
                    <p>Enregistrez les paiements clients et suivez l'encaissement des factures.</p>
                </div>
                <% if (rlComptable) { %>
                <a class="btn btn-primary" href="${pageContext.request.contextPath}/reglements?action=new">+ Nouveau règlement</a>
                <% } %>
            </div>

            <section class="card" aria-labelledby="payable-invoices-title">
                <div class="toolbar">
                    <h2 id="payable-invoices-title">Factures en attente de règlement</h2>
                    <% if (rlPayable != null) { %><span class="text-muted">À encaisser : <%= rlPayable.size() %></span><% } %>
                </div>
                <% if (rlPayable == null || rlPayable.isEmpty()) { %>
                    <p class="empty-state">Toutes les factures sont intégralement réglées.</p>
                <% } else { %>
                <div class="table-wrap">
                    <table class="data-table">
                        <thead>
                            <tr>
                                <th scope="col">N° Facture</th>
                                <th scope="col">Date</th>
                                <th scope="col">Client</th>
                                <th scope="col" class="number">Total TTC (DT)</th>
                                <th scope="col" class="number">Déjà réglé (DT)</th>
                                <th scope="col" class="number">Reste à payer (DT)</th>
                                <th scope="col">Statut</th>
                                <th scope="col">Actions</th>
                            </tr>
                        </thead>
                        <tbody>
                        <% for (Facture f : rlPayable) { %>
                            <tr>
                                <td><strong><%= WebUtils.escapeHtml(f.getNumero()) %></strong></td>
                                <td><%= f.getDateFacture() %></td>
                                <td><%= (f.getBonLivraison() == null || f.getBonLivraison().getCommande() == null || f.getBonLivraison().getCommande().getClient() == null) ? "—" : WebUtils.escapeHtml(f.getBonLivraison().getCommande().getClient().getRaisonSociale()) %></td>
                                <td class="number"><%= f.getMontantTtc().toPlainString() %></td>
                                <td class="number"><%= f.getMontantRegle().toPlainString() %></td>
                                <td class="number"><strong><%= f.calculateResteAPayer().toPlainString() %></strong></td>
                                <td><span class="badge <%= facStatusClass(f.getStatut()) %>"><%= facStatusLabel(f.getStatut()) %></span></td>
                                <td>
                                    <div class="actions">
                                        <a class="btn btn-secondary btn-sm" href="${pageContext.request.contextPath}/factures?action=details&amp;id=<%= f.getIdFacture() %>">Détails facture</a>
                                        <% if (rlComptable) { %>
                                        <a class="btn btn-success btn-sm" href="${pageContext.request.contextPath}/reglements?action=new&amp;factureId=<%= f.getIdFacture() %>">+ Régler</a>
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

            <section class="card" aria-labelledby="payments-history-title">
                <div class="toolbar">
                    <h2 id="payments-history-title">Historique des règlements enregistrés</h2>
                    <% if (rlPayments != null) { %><span class="text-muted">Total règlements : <%= rlPayments.size() %></span><% } %>
                </div>
                <% if (rlPayments == null || rlPayments.isEmpty()) { %>
                    <p class="empty-state">Aucun règlement enregistré pour le moment.</p>
                <% } else { %>
                <div class="table-wrap">
                    <table class="data-table">
                        <thead>
                            <tr>
                                <th scope="col">Réf. interne</th>
                                <th scope="col">Date</th>
                                <th scope="col">Facture</th>
                                <th scope="col">Client</th>
                                <th scope="col">Mode</th>
                                <th scope="col">Référence pièce</th>
                                <th scope="col" class="number">Montant réglé (DT)</th>
                            </tr>
                        </thead>
                        <tbody>
                        <% for (Reglement r : rlPayments) { %>
                            <tr>
                                <td><strong>#<%= r.getIdReglement() %></strong></td>
                                <td><%= r.getDateReglement() %></td>
                                <td>
                                    <% if (r.getFacture() != null) { %>
                                    <a href="${pageContext.request.contextPath}/factures?action=details&amp;id=<%= r.getFacture().getIdFacture() %>"><%= WebUtils.escapeHtml(r.getFacture().getNumero()) %></a>
                                    <% } else { %>—<% } %>
                                </td>
                                <td><%= (r.getFacture() == null || r.getFacture().getBonLivraison() == null || r.getFacture().getBonLivraison().getCommande() == null || r.getFacture().getBonLivraison().getCommande().getClient() == null) ? "—" : WebUtils.escapeHtml(r.getFacture().getBonLivraison().getCommande().getClient().getRaisonSociale()) %></td>
                                <td><span class="badge badge-info"><%= modeLabel(r.getModeReglement()) %></span></td>
                                <td><%= (r.getReference() == null || r.getReference().isBlank()) ? "—" : WebUtils.escapeHtml(r.getReference()) %></td>
                                <td class="number"><strong><%= r.getMontant().toPlainString() %></strong></td>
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