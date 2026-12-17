<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="java.util.List,java.time.LocalDate,tn.isg.gestioncommerciale.model.Facture,tn.isg.gestioncommerciale.model.Reglement,tn.isg.gestioncommerciale.model.ModeReglement,tn.isg.gestioncommerciale.model.Role,tn.isg.gestioncommerciale.model.SessionUser,tn.isg.gestioncommerciale.util.WebUtils" %>
<%!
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
    List<Facture> rfPayable = (List<Facture>) request.getAttribute("payableInvoices");
    Facture rfSelectedFacture = (Facture) request.getAttribute("selectedFacture");
    @SuppressWarnings("unchecked")
    List<Reglement> rfHistory = (List<Reglement>) request.getAttribute("invoicePayments");
    SessionUser rfActor = WebUtils.getCurrentUser(request);
    boolean rfComptable = rfActor != null && rfActor.getRole() == Role.COMPTABLE;

    String rfDateParam = request.getParameter("dateReglement");
    String rfDateValue = (rfDateParam != null && !rfDateParam.isBlank()) ? rfDateParam : LocalDate.now().toString();
    String rfMontantParam = request.getParameter("montant");
    String rfMontantValue = (rfMontantParam != null && !rfMontantParam.isBlank())
            ? rfMontantParam
            : (rfSelectedFacture != null ? rfSelectedFacture.calculateResteAPayer().toPlainString() : "");
    String rfModeParam = request.getParameter("modeReglement");
    String rfRefParam = request.getParameter("reference");
%>
<!DOCTYPE html>
<html lang="fr">
<head>
    <%@ include file="/WEB-INF/views/common/head.jspf" %>
    <title>Nouveau règlement | Gestion Commerciale</title>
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
                    <h1>Nouveau règlement</h1>
                    <p>Enregistrez un paiement total ou partiel sur une facture client.</p>
                </div>
                <a class="btn btn-secondary" href="${pageContext.request.contextPath}/reglements">Retour à la liste</a>
            </div>

            <% if (!rfComptable) { %>
                <div class="alert alert-danger" role="alert">Action non autorisée.</div>
            <% } else if (rfPayable == null || rfPayable.isEmpty()) { %>
                <div class="card">
                    <p class="empty-state">Aucune facture non réglée ou partiellement réglée disponible.</p>
                    <div class="form-actions">
                        <a class="btn btn-secondary" href="${pageContext.request.contextPath}/reglements">Retour aux règlements</a>
                    </div>
                </div>
            <% } else { %>
                <section class="card" aria-labelledby="select-invoice-title">
                    <h2 id="select-invoice-title">1. Sélectionner la facture à régler</h2>
                    <form method="get" action="${pageContext.request.contextPath}/reglements">
                        <input type="hidden" name="action" value="new">
                        <div class="form-grid">
                            <div class="form-group">
                                <label for="selectFactureId">Facture payable *</label>
                                <select class="form-control" id="selectFactureId" name="factureId" required>
                                    <option value="">-- Choisir une facture --</option>
                                    <% for (Facture f : rfPayable) {
                                        boolean isSelected = rfSelectedFacture != null && rfSelectedFacture.getIdFacture() == f.getIdFacture();
                                        String clientName = (f.getBonLivraison() != null && f.getBonLivraison().getCommande() != null && f.getBonLivraison().getCommande().getClient() != null)
                                                ? f.getBonLivraison().getCommande().getClient().getRaisonSociale() : "";
                                    %>
                                    <option value="<%= f.getIdFacture() %>" <%= isSelected ? "selected" : "" %>>
                                        <%= WebUtils.escapeHtml(f.getNumero()) %> — <%= WebUtils.escapeHtml(clientName) %> (Reste : <%= f.calculateResteAPayer().toPlainString() %> DT)
                                    </option>
                                    <% } %>
                                </select>
                            </div>
                        </div>
                        <div class="form-actions">
                            <button class="btn btn-secondary" type="submit">Charger la facture</button>
                        </div>
                    </form>
                </section>

                <% if (rfSelectedFacture != null) { %>
                <section class="card" aria-labelledby="invoice-summary-title">
                    <h2 id="invoice-summary-title">2. Situation financière de la facture <%= WebUtils.escapeHtml(rfSelectedFacture.getNumero()) %></h2>
                    <dl class="detail-grid">
                        <div class="detail-item"><dt>Client</dt><dd><%= (rfSelectedFacture.getBonLivraison() == null || rfSelectedFacture.getBonLivraison().getCommande() == null || rfSelectedFacture.getBonLivraison().getCommande().getClient() == null) ? "—" : WebUtils.escapeHtml(rfSelectedFacture.getBonLivraison().getCommande().getClient().getRaisonSociale()) %></dd></div>
                        <div class="detail-item"><dt>Total TTC facture</dt><dd><strong><%= rfSelectedFacture.getMontantTtc().toPlainString() %> DT</strong></dd></div>
                        <div class="detail-item"><dt>Montant déjà réglé</dt><dd><%= rfSelectedFacture.getMontantRegle().toPlainString() %> DT</dd></div>
                        <div class="detail-item"><dt>Reste à payer</dt><dd><strong><%= rfSelectedFacture.calculateResteAPayer().toPlainString() %> DT</strong></dd></div>
                    </dl>

                    <% if (rfHistory != null && !rfHistory.isEmpty()) { %>
                    <h3 style="margin-top: 18px;">Règlements antérieurs sur cette facture</h3>
                    <div class="table-wrap">
                        <table class="data-table">
                            <thead>
                                <tr>
                                    <th scope="col">ID</th>
                                    <th scope="col">Date</th>
                                    <th scope="col">Mode</th>
                                    <th scope="col">Référence</th>
                                    <th scope="col" class="number">Montant (DT)</th>
                                </tr>
                            </thead>
                            <tbody>
                            <% for (Reglement prev : rfHistory) { %>
                                <tr>
                                    <td>#<%= prev.getIdReglement() %></td>
                                    <td><%= prev.getDateReglement() %></td>
                                    <td><%= modeLabel(prev.getModeReglement()) %></td>
                                    <td><%= (prev.getReference() == null || prev.getReference().isBlank()) ? "—" : WebUtils.escapeHtml(prev.getReference()) %></td>
                                    <td class="number"><%= prev.getMontant().toPlainString() %></td>
                                </tr>
                            <% } %>
                            </tbody>
                        </table>
                    </div>
                    <% } %>
                </section>

                <form method="post" action="${pageContext.request.contextPath}/reglements">
                    <input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}">
                    <input type="hidden" name="action" value="create">
                    <input type="hidden" name="factureId" value="<%= rfSelectedFacture.getIdFacture() %>">

                    <section class="card" aria-labelledby="payment-form-title">
                        <h2 id="payment-form-title">3. Saisir le règlement</h2>
                        <div class="form-grid">
                            <div class="form-group">
                                <label for="dateReglement">Date du règlement *</label>
                                <input class="form-control" type="date" id="dateReglement" name="dateReglement" value="<%= WebUtils.escapeHtml(rfDateValue) %>" required>
                            </div>
                            <div class="form-group">
                                <label for="montant">Montant à régler (DT) *</label>
                                <input class="form-control" type="number" id="montant" name="montant" step="0.001" min="0.001" max="<%= rfSelectedFacture.calculateResteAPayer().toPlainString() %>" value="<%= WebUtils.escapeHtml(rfMontantValue) %>" required>
                            </div>
                            <div class="form-group">
                                <label for="modeReglement">Mode de règlement *</label>
                                <select class="form-control" id="modeReglement" name="modeReglement" required>
                                    <% for (ModeReglement m : ModeReglement.values()) { %>
                                    <option value="<%= m.name() %>" <%= m.name().equals(rfModeParam) ? "selected" : "" %>><%= modeLabel(m) %></option>
                                    <% } %>
                                </select>
                            </div>
                            <div class="form-group">
                                <label for="reference">Référence (N° chèque, virement...)</label>
                                <input class="form-control" type="text" id="reference" name="reference" maxlength="100" value="<%= rfRefParam == null ? "" : WebUtils.escapeHtml(rfRefParam) %>" placeholder="Optionnel">
                            </div>
                        </div>
                        <div class="form-actions">
                            <button class="btn btn-success" type="submit">Enregistrer le règlement</button>
                            <a class="btn btn-secondary" href="${pageContext.request.contextPath}/reglements">Annuler</a>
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