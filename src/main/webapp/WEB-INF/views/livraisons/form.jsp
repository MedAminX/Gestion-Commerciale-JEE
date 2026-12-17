<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="java.util.Map,java.time.LocalDate,tn.isg.gestioncommerciale.model.Commande,tn.isg.gestioncommerciale.model.LigneCommande,tn.isg.gestioncommerciale.model.Role,tn.isg.gestioncommerciale.model.SessionUser,tn.isg.gestioncommerciale.util.WebUtils" %>
<%
    Commande dfOrder = (Commande) request.getAttribute("commande");
    @SuppressWarnings("unchecked")
    Map<Integer, Integer> dfDeliveredMap = (Map<Integer, Integer>) request.getAttribute("deliveredQuantities");
    SessionUser dfActor = WebUtils.getCurrentUser(request);
    boolean dfMagasinier = dfActor != null && dfActor.getRole() == Role.MAGASINIER;
    String dfDateParam = request.getParameter("dateBl");
    String dfDateValue = (dfDateParam != null && !dfDateParam.isBlank()) ? dfDateParam : LocalDate.now().toString();
%>
<!DOCTYPE html>
<html lang="fr">
<head>
    <%@ include file="/WEB-INF/views/common/head.jspf" %>
    <title>Nouveau bon de livraison | Gestion Commerciale</title>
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
                    <h1>Nouveau bon de livraison</h1>
                    <p>Saisissez les quantités à livrer (livraison complète ou partielle).</p>
                </div>
                <a class="btn btn-secondary" href="${pageContext.request.contextPath}/livraisons">Retour à la liste</a>
            </div>

            <% if (!dfMagasinier) { %>
                <div class="alert alert-danger" role="alert">Action non autorisée.</div>
            <% } else if (dfOrder == null) { %>
                <div class="alert alert-danger" role="alert">Commande introuvable.</div>
            <% } else { %>
            <form method="post" action="${pageContext.request.contextPath}/livraisons">
                <input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}">
                <input type="hidden" name="action" value="create">
                <input type="hidden" name="commandeId" value="<%= dfOrder.getIdCommande() %>">

                <section class="card" aria-labelledby="bl-info-title">
                    <h2 id="bl-info-title">Informations de livraison</h2>
                    <dl class="detail-grid" style="margin-bottom: 18px;">
                        <div class="detail-item"><dt>Commande d'origine</dt><dd><%= WebUtils.escapeHtml(dfOrder.getNumero()) %></dd></div>
                        <div class="detail-item"><dt>Client</dt><dd><%= dfOrder.getClient() == null ? "—" : WebUtils.escapeHtml(dfOrder.getClient().getRaisonSociale()) %></dd></div>
                    </dl>
                    <div class="form-grid">
                        <div class="form-group">
                            <label for="dateBl">Date du bon de livraison *</label>
                            <input class="form-control" type="date" id="dateBl" name="dateBl" value="<%= WebUtils.escapeHtml(dfDateValue) %>" required>
                        </div>
                    </div>
                </section>

                <section class="card" aria-labelledby="bl-lines-title">
                    <h2 id="bl-lines-title">Lignes à livrer</h2>
                    <p class="text-muted">Indiquez 0 pour les produits non inclus dans cette livraison. La validation du BL décrémentera le stock.</p>
                    <div class="table-wrap">
                        <table class="data-table">
                            <thead>
                                <tr>
                                    <th scope="col">Produit</th>
                                    <th scope="col" class="number">PU HT (DT)</th>
                                    <th scope="col" class="number">Commandée</th>
                                    <th scope="col" class="number">Déjà livrée</th>
                                    <th scope="col" class="number">Reste à livrer</th>
                                    <th scope="col" class="number">Stock dispo.</th>
                                    <th scope="col">Quantité à livrer</th>
                                </tr>
                            </thead>
                            <tbody>
                            <% for (LigneCommande ligne : dfOrder.getLignes()) {
                                int alreadyDelivered = dfDeliveredMap != null ? dfDeliveredMap.getOrDefault(ligne.getIdLigne(), 0) : 0;
                                int remaining = Math.max(0, ligne.getQuantite() - alreadyDelivered);
                                int stock = ligne.getProduit().getQuantiteStock();
                                int maxAllowed = Math.min(remaining, stock);
                            %>
                                <tr>
                                    <td>
                                        <input type="hidden" name="idLigneCommande" value="<%= ligne.getIdLigne() %>">
                                        <strong><%= WebUtils.escapeHtml(ligne.getProduit().getReference()) %> — <%= WebUtils.escapeHtml(ligne.getProduit().getDesignation()) %></strong>
                                    </td>
                                    <td class="number"><%= ligne.getPrixUnitaireHt().toPlainString() %></td>
                                    <td class="number"><%= ligne.getQuantite() %></td>
                                    <td class="number"><%= alreadyDelivered %></td>
                                    <td class="number"><strong><%= remaining %></strong></td>
                                    <td class="number"><%= stock %></td>
                                    <td>
                                        <% if (remaining == 0) { %>
                                            <input type="hidden" name="quantiteLivree" value="0">
                                            <span class="badge badge-success">Ligne soldée</span>
                                        <% } else { %>
                                            <input class="form-control" type="number" name="quantiteLivree" aria-label="Quantité à livrer" min="0" max="<%= remaining %>" step="1" value="<%= maxAllowed %>">
                                        <% } %>
                                    </td>
                                </tr>
                            <% } %>
                            </tbody>
                        </table>
                    </div>
                </section>

                <section class="card" aria-labelledby="bl-save-title">
                    <h2 id="bl-save-title">Enregistrement du brouillon</h2>
                    <p class="text-muted">Le BL est créé en statut Brouillon. Vous pourrez le valider sur l'écran suivant pour confirmer la sortie de stock.</p>
                    <div class="form-actions">
                        <button class="btn btn-primary" type="submit">Enregistrer le brouillon de BL</button>
                        <a class="btn btn-secondary" href="${pageContext.request.contextPath}/livraisons">Annuler</a>
                    </div>
                </section>
            </form>
            <% } %>
        </main>
        <%@ include file="/WEB-INF/views/common/footer.jspf" %>
    </div>
</div>
</body>
</html>