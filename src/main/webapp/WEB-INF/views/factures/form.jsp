<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="java.util.List,java.time.LocalDate,tn.isg.gestioncommerciale.model.BonLivraison,tn.isg.gestioncommerciale.model.LigneBL,tn.isg.gestioncommerciale.model.LigneCommande,tn.isg.gestioncommerciale.model.Role,tn.isg.gestioncommerciale.model.SessionUser,tn.isg.gestioncommerciale.util.WebUtils" %>
<%
    @SuppressWarnings("unchecked")
    List<BonLivraison> ffBillable = (List<BonLivraison>) request.getAttribute("billableDeliveries");
    BonLivraison ffSelectedBl = (BonLivraison) request.getAttribute("selectedBl");
    SessionUser ffActor = WebUtils.getCurrentUser(request);
    boolean ffComptable = ffActor != null && ffActor.getRole() == Role.COMPTABLE;
    String ffDateParam = request.getParameter("dateFacture");
    String ffDateValue = (ffDateParam != null && !ffDateParam.isBlank()) ? ffDateParam : LocalDate.now().toString();
%>
<!DOCTYPE html>
<html lang="fr">
<head>
    <%@ include file="/WEB-INF/views/common/head.jspf" %>
    <title>Nouvelle facture | Gestion Commerciale</title>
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
                    <h1>Nouvelle facture</h1>
                    <p>Générez une facture complète à partir d'un bon de livraison validé non encore facturé.</p>
                </div>
                <a class="btn btn-secondary" href="${pageContext.request.contextPath}/factures">Retour à la liste</a>
            </div>

            <% if (!ffComptable) { %>
                <div class="alert alert-danger" role="alert">Action non autorisée.</div>
            <% } else if (ffBillable == null || ffBillable.isEmpty()) { %>
                <div class="card">
                    <p class="empty-state">Aucun bon de livraison validé disponible pour la facturation.</p>
                    <div class="form-actions">
                        <a class="btn btn-secondary" href="${pageContext.request.contextPath}/factures">Retour aux factures</a>
                    </div>
                </div>
            <% } else { %>
                <section class="card" aria-labelledby="select-bl-title">
                    <h2 id="select-bl-title">1. Sélectionner le bon de livraison</h2>
                    <form method="get" action="${pageContext.request.contextPath}/factures">
                        <input type="hidden" name="action" value="new">
                        <div class="form-grid">
                            <div class="form-group">
                                <label for="selectBlId">Bon de livraison validé *</label>
                                <select class="form-control" id="selectBlId" name="blId" required>
                                    <option value="">-- Choisir un bon de livraison --</option>
                                    <% for (BonLivraison bl : ffBillable) {
                                        boolean isSelected = ffSelectedBl != null && ffSelectedBl.getIdBl() == bl.getIdBl();
                                        String clientName = (bl.getCommande() != null && bl.getCommande().getClient() != null)
                                                ? bl.getCommande().getClient().getRaisonSociale() : "";
                                    %>
                                    <option value="<%= bl.getIdBl() %>" <%= isSelected ? "selected" : "" %>>
                                        <%= WebUtils.escapeHtml(bl.getNumero()) %> — <%= WebUtils.escapeHtml(clientName) %> (TTC : <%= bl.calculateTotalTtc().toPlainString() %> DT)
                                    </option>
                                    <% } %>
                                </select>
                            </div>
                        </div>
                        <div class="form-actions">
                            <button class="btn btn-secondary" type="submit">Charger les lignes du BL</button>
                        </div>
                    </form>
                </section>

                <% if (ffSelectedBl != null) { %>
                <form method="post" action="${pageContext.request.contextPath}/factures">
                    <input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}">
                    <input type="hidden" name="action" value="create">
                    <input type="hidden" name="blId" value="<%= ffSelectedBl.getIdBl() %>">

                    <section class="card" aria-labelledby="invoice-meta-title">
                        <h2 id="invoice-meta-title">2. Informations et lignes à facturer</h2>
                        <dl class="detail-grid" style="margin-bottom: 18px;">
                            <div class="detail-item"><dt>Bon de livraison</dt><dd><%= WebUtils.escapeHtml(ffSelectedBl.getNumero()) %> (du <%= ffSelectedBl.getDateBl() %>)</dd></div>
                            <div class="detail-item"><dt>Commande</dt><dd><%= ffSelectedBl.getCommande() == null ? "—" : WebUtils.escapeHtml(ffSelectedBl.getCommande().getNumero()) %></dd></div>
                            <div class="detail-item"><dt>Client</dt><dd><%= (ffSelectedBl.getCommande() == null || ffSelectedBl.getCommande().getClient() == null) ? "—" : WebUtils.escapeHtml(ffSelectedBl.getCommande().getClient().getRaisonSociale()) %></dd></div>
                            <div class="detail-item"><dt>Règle de facturation</dt><dd>Facturation intégrale du BL (prix historiques conservés)</dd></div>
                        </dl>

                        <div class="form-grid" style="margin-bottom: 18px;">
                            <div class="form-group">
                                <label for="dateFacture">Date de la facture *</label>
                                <input class="form-control" type="date" id="dateFacture" name="dateFacture" value="<%= WebUtils.escapeHtml(ffDateValue) %>" required>
                            </div>
                        </div>

                        <div class="table-wrap">
                            <table class="data-table">
                                <thead>
                                    <tr>
                                        <th scope="col">Produit</th>
                                        <th scope="col" class="number">Qté livrée / facturée</th>
                                        <th scope="col" class="number">PU HT historique (DT)</th>
                                        <th scope="col" class="number">TVA (%)</th>
                                        <th scope="col" class="number">Total HT</th>
                                        <th scope="col" class="number">Total TVA</th>
                                        <th scope="col" class="number">Total TTC</th>
                                    </tr>
                                </thead>
                                <tbody>
                                <% for (LigneBL blLine : ffSelectedBl.getLignes()) {
                                    LigneCommande lc = blLine.getLigneCommande();
                                %>
                                    <tr>
                                        <td><strong><%= WebUtils.escapeHtml(lc.getProduit().getReference()) %> — <%= WebUtils.escapeHtml(lc.getProduit().getDesignation()) %></strong></td>
                                        <td class="number"><%= blLine.getQuantiteLivree() %></td>
                                        <td class="number"><%= lc.getPrixUnitaireHt().toPlainString() %></td>
                                        <td class="number"><%= lc.getTauxTva().toPlainString() %></td>
                                        <td class="number"><%= blLine.calculateTotalHt().toPlainString() %></td>
                                        <td class="number"><%= blLine.calculateTotalTva().toPlainString() %></td>
                                        <td class="number"><%= blLine.calculateTotalTtc().toPlainString() %></td>
                                    </tr>
                                <% } %>
                                </tbody>
                            </table>
                        </div>

                        <div class="totals">
                            <div class="total-row"><span>Total HT</span><strong><%= ffSelectedBl.calculateTotalHt().toPlainString() %> DT</strong></div>
                            <div class="total-row"><span>Total TVA</span><strong><%= ffSelectedBl.calculateTotalTva().toPlainString() %> DT</strong></div>
                            <div class="total-row grand-total"><span>Total TTC à facturer</span><strong><%= ffSelectedBl.calculateTotalTtc().toPlainString() %> DT</strong></div>
                        </div>

                        <div class="form-actions">
                            <button class="btn btn-primary" type="submit">Émettre la facture</button>
                            <a class="btn btn-secondary" href="${pageContext.request.contextPath}/factures">Annuler</a>
                        </div>
                    </section>
                </form>
                <% } %>
            <% } %>
        </main>
        <%@ include file="/WEB-INF/views/common/footer.jspf" %>
    </div>
</div>
</body>
</html>