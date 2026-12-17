<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="tn.isg.gestioncommerciale.model.Produit,tn.isg.gestioncommerciale.model.Role,tn.isg.gestioncommerciale.model.SessionUser,tn.isg.gestioncommerciale.util.WebUtils" %>
<%
    Produit pfProduct = (Produit) request.getAttribute("produit");
    boolean pfEdit = Boolean.TRUE.equals(request.getAttribute("editMode"));
    SessionUser pfActor = WebUtils.getCurrentUser(request);
    boolean pfMagasinier = pfActor != null && pfActor.getRole() == Role.MAGASINIER;
%>
<!DOCTYPE html>
<html lang="fr">
<head>
    <%@ include file="/WEB-INF/views/common/head.jspf" %>
    <title>Formulaire produit | Gestion Commerciale</title>
</head>
<body>
<div class="app-layout">
    <%@ include file="/WEB-INF/views/common/sidebar.jspf" %>
    <div class="app-main">
        <%@ include file="/WEB-INF/views/common/header.jspf" %>
        <main class="main-content">
            <%@ include file="/WEB-INF/views/common/messages.jspf" %>
            <div class="page-header">
                <div><h1><%= pfEdit ? "Modifier le produit" : "Nouveau produit" %></h1>
                <p><%= pfEdit ? "Mettez à jour les informations du catalogue." : "Ajoutez un produit à votre catalogue." %></p></div>
                <a class="btn btn-secondary" href="${pageContext.request.contextPath}/produits">Retour à la liste</a>
            </div>
            <% if (!pfMagasinier) { %>
            <div class="alert alert-danger" role="alert">Action non autorisée.</div>
            <% } else if (pfEdit && pfProduct == null) { %>
            <div class="alert alert-danger" role="alert">Produit introuvable.</div>
            <% } else { %>
            <section class="card" aria-labelledby="product-form-title">
                <h2 id="product-form-title">Informations du produit</h2>
                <p class="text-muted">Les champs marqués d'un astérisque sont obligatoires.</p>
                <form method="post" action="${pageContext.request.contextPath}/produits">
                    <input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}">
                    <input type="hidden" name="action" value="<%= pfEdit ? "update" : "create" %>">
                    <% if (pfEdit) { %>
                    <input type="hidden" name="id" value="<%= pfProduct.getIdProduit() %>">
                    <% } %>
                    <div class="form-grid">
                        <div class="form-group">
                            <label for="reference">Référence *</label>
                            <input class="form-control" type="text" maxlength="30" id="reference" name="reference" value="<%= pfProduct == null ? "" : WebUtils.escapeHtml(pfProduct.getReference()) %>" required>
                        </div>
                        <div class="form-group">
                            <label for="designation">Désignation *</label>
                            <input class="form-control" type="text" maxlength="150" id="designation" name="designation" value="<%= pfProduct == null ? "" : WebUtils.escapeHtml(pfProduct.getDesignation()) %>" required>
                        </div>
                        <div class="form-group">
                            <label for="prixHt">Prix HT (DT) *</label>
                            <input class="form-control" type="number" min="0" max="999999999999999.999" step="0.001" id="prixHt" name="prixHt" value="<%= pfProduct == null || pfProduct.getPrixHt() == null ? "" : pfProduct.getPrixHt().toPlainString() %>" required>
                        </div>
                        <div class="form-group">
                            <label for="tauxTva">TVA (%) *</label>
                            <input class="form-control" type="number" min="0" max="100" step="0.01" id="tauxTva" name="tauxTva" value="<%= pfProduct == null || pfProduct.getTauxTva() == null ? "" : pfProduct.getTauxTva().toPlainString() %>" required>
                        </div>
                        <% if (pfEdit) { %>
                        <div class="form-group full-width">
                            <label for="currentStock">Stock actuel</label>
                            <input class="form-control" id="currentStock" type="text" value="<%= pfProduct.getQuantiteStock() %>" readonly>
                            <span class="form-help">Le stock se modifie séparément depuis la fiche produit.</span>
                        </div>
                        <% } else { %>
                        <div class="form-group">
                            <label for="quantiteStock">Stock initial *</label>
                            <input class="form-control" type="number" id="quantiteStock" name="quantiteStock" min="0" max="2147483647" step="1" value="<%= pfProduct == null ? 0 : pfProduct.getQuantiteStock() %>" required>
                        </div>
                        <% } %>
                    </div>
                    <div class="form-actions">
                        <button type="submit" class="btn btn-primary"><%= pfEdit ? "Enregistrer les modifications" : "Créer le produit" %></button>
                        <a class="btn btn-secondary" href="${pageContext.request.contextPath}/produits">Annuler</a>
                    </div>
                </form>
            </section>
            <% } %>
        </main>
        <%@ include file="/WEB-INF/views/common/footer.jspf" %>
    </div>
</div>
</body>
</html>
