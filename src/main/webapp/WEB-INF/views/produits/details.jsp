<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="tn.isg.gestioncommerciale.model.Produit,tn.isg.gestioncommerciale.model.Role,tn.isg.gestioncommerciale.model.SessionUser,tn.isg.gestioncommerciale.util.WebUtils" %>
<%
    Produit pdProduct = (Produit) request.getAttribute("produit");
    SessionUser pdActor = WebUtils.getCurrentUser(request);
    boolean pdMagasinier = pdActor != null && pdActor.getRole() == Role.MAGASINIER;
%>
<!DOCTYPE html>
<html lang="fr">
<head>
    <%@ include file="/WEB-INF/views/common/head.jspf" %>
    <title>Détails du produit | Gestion Commerciale</title>
</head>
<body>
<div class="app-layout">
    <%@ include file="/WEB-INF/views/common/sidebar.jspf" %>
    <div class="app-main">
        <%@ include file="/WEB-INF/views/common/header.jspf" %>
        <main class="main-content">
            <%@ include file="/WEB-INF/views/common/messages.jspf" %>
            <div class="page-header">
                <div><h1>Détails du produit</h1><p>Informations du catalogue et disponibilité.</p></div>
                <a class="btn btn-secondary" href="${pageContext.request.contextPath}/produits">Retour à la liste</a>
            </div>
            <% if (pdProduct == null) { %>
            <div class="alert alert-danger" role="alert">Produit introuvable.</div>
            <% } else { %>
            <section class="card" aria-labelledby="product-detail-title">
                <div class="toolbar">
                    <h2 id="product-detail-title"><%= WebUtils.escapeHtml(pdProduct.getDesignation()) %></h2>
                    <span class="badge <%= pdProduct.isActif() ? "badge-success" : "badge-neutral" %>"><%= pdProduct.isActif() ? "Actif" : "Inactif" %></span>
                </div>
                <dl class="detail-grid">
                    <div class="detail-item"><dt>Identifiant</dt><dd><%= pdProduct.getIdProduit() %></dd></div>
                    <div class="detail-item"><dt>Référence</dt><dd><%= WebUtils.escapeHtml(pdProduct.getReference()) %></dd></div>
                    <div class="detail-item"><dt>Désignation</dt><dd><%= WebUtils.escapeHtml(pdProduct.getDesignation()) %></dd></div>
                    <div class="detail-item"><dt>Prix HT (DT)</dt><dd><%= pdProduct.getPrixHt().toPlainString() %></dd></div>
                    <div class="detail-item"><dt>TVA (%)</dt><dd><%= pdProduct.getTauxTva().toPlainString() %></dd></div>
                    <div class="detail-item"><dt>Prix TTC unitaire (DT)</dt><dd><%= pdProduct.calculatePriceTtc().toPlainString() %></dd></div>
                    <div class="detail-item"><dt>Stock actuel</dt><dd><%= pdProduct.getQuantiteStock() %></dd></div>
                    <div class="detail-item"><dt>État</dt><dd><%= pdProduct.isActif() ? "Actif" : "Inactif" %></dd></div>
                </dl>
                <% if (pdMagasinier) { %>
                <div class="form-actions">
                    <a class="btn btn-primary" href="${pageContext.request.contextPath}/produits?action=edit&amp;id=<%= pdProduct.getIdProduit() %>">Modifier le produit</a>
                    <% if (pdProduct.isActif()) { %>
                    <form method="post" action="${pageContext.request.contextPath}/produits">
                                            <input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}">
                                            <input type="hidden" name="action" value="disable">
                                            <input type="hidden" name="id" value="<%= pdProduct.getIdProduit() %>">
                                            <button type="submit" class="btn btn-danger btn-sm">Désactiver</button>
                                        </form>
                    <% } %>
                </div>
                <% } %>
            </section>
            <% if (pdMagasinier) { %>
            <section class="card" aria-labelledby="stock-title">
                <h2 id="stock-title">Ajustement du stock</h2>
                <p class="text-muted">Stock actuel : <strong><%= pdProduct.getQuantiteStock() %> unités</strong></p>
                <form method="post" action="${pageContext.request.contextPath}/produits">
                    <input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}">
                    <input type="hidden" name="action" value="adjustStock">
                    <input type="hidden" name="id" value="<%= pdProduct.getIdProduit() %>">
                    <div class="form-grid">
                        <div class="form-group">
                            <label for="delta">Quantité à ajouter ou retirer *</label>
                            <input class="form-control" id="delta" name="delta" type="number" step="1" min="-2147483648" max="2147483647" placeholder="Ex. 10 ou -5" required>
                            <span class="form-help">Positif : ajout. Négatif : retrait. Zéro est interdit. Le stock final ne peut pas être négatif.</span>
                        </div>
                    </div>
                    <div class="form-actions"><button class="btn btn-primary" type="submit">Ajuster le stock</button></div>
                </form>
            </section>
            <% } %>
            <% } %>
        </main>
        <%@ include file="/WEB-INF/views/common/footer.jspf" %>
    </div>
</div>
</body>
</html>
