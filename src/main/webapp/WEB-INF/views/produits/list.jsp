<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="tn.isg.gestioncommerciale.model.Produit,tn.isg.gestioncommerciale.model.Role,tn.isg.gestioncommerciale.model.SessionUser,tn.isg.gestioncommerciale.util.WebUtils" %>
<%@ page import="java.util.List" %>
<%
    List<Produit> plProducts = (List<Produit>) request.getAttribute("produits");
    SessionUser plActor = WebUtils.getCurrentUser(request);
    boolean plMagasinier = plActor != null && plActor.getRole() == Role.MAGASINIER;
    String plKeyword = request.getParameter("keyword");
    if (plKeyword == null) { plKeyword = ""; }
%>
<!DOCTYPE html>
<html lang="fr">
<head>
    <%@ include file="/WEB-INF/views/common/head.jspf" %>
    <title>Gestion des produits | Gestion Commerciale</title>
</head>
<body>
<div class="app-layout">
    <%@ include file="/WEB-INF/views/common/sidebar.jspf" %>
    <div class="app-main">
        <%@ include file="/WEB-INF/views/common/header.jspf" %>
        <main class="main-content">
            <%@ include file="/WEB-INF/views/common/messages.jspf" %>
            <div class="page-header">
                <div><h1>Gestion des produits</h1><p>Consultez le catalogue et suivez les stocks.</p></div>
                <% if (plMagasinier) { %>
                <a class="btn btn-primary" href="${pageContext.request.contextPath}/produits?action=new">+ Nouveau produit</a>
                <% } %>
            </div>
            <section class="card" aria-labelledby="products-title">
                <div class="toolbar">
                    <h2 id="products-title">Liste des produits</h2>
                    <% if (plProducts != null) { %>
                    <span class="text-muted">Nombre de produits : <%= plProducts.size() %></span>
                    <% } %>
                </div>
                <div class="toolbar">
                    <form class="search-form" method="get" action="${pageContext.request.contextPath}/produits">
                        <input type="hidden" name="action" value="search">
                        <div class="form-group">
                            <label for="keyword">Rechercher un produit</label>
                            <input class="form-control" type="search" id="keyword" name="keyword" value="<%= WebUtils.escapeHtml(plKeyword) %>" placeholder="Référence ou désignation">
                        </div>
                        <button class="btn btn-primary" type="submit">Rechercher</button>
                        <a class="btn btn-secondary" href="${pageContext.request.contextPath}/produits">Réinitialiser</a>
                    </form>
                </div>
                <% if (plProducts == null) { %>
                <div class="alert alert-danger" role="alert">La liste des produits est indisponible.</div>
                <% } else if (plProducts.isEmpty()) { %>
                <p class="empty-state">Aucun produit trouvé.</p>
                <% } else { %>
                <div class="table-wrap">
                    <table class="data-table">
                        <thead><tr>
                            <th scope="col">ID</th><th scope="col">Référence</th><th scope="col">Désignation</th>
                            <th scope="col" class="number">Prix HT (DT)</th><th scope="col" class="number">TVA (%)</th>
                            <th scope="col" class="number">Stock</th><th scope="col">État</th><th scope="col">Actions</th>
                        </tr></thead>
                        <tbody>
                        <% for (Produit plProduct : plProducts) { %>
                            <tr>
                                <td><%= plProduct.getIdProduit() %></td>
                                <td><%= WebUtils.escapeHtml(plProduct.getReference()) %></td>
                                <td><strong><%= WebUtils.escapeHtml(plProduct.getDesignation()) %></strong></td>
                                <td class="number"><%= plProduct.getPrixHt().toPlainString() %></td>
                                <td class="number"><%= plProduct.getTauxTva().toPlainString() %></td>
                                <td class="number"><span class="badge <%= plProduct.getQuantiteStock() == 0 ? "badge-warning" : "badge-neutral" %>"><%= plProduct.getQuantiteStock() %></span></td>
                                <td><span class="badge <%= plProduct.isActif() ? "badge-success" : "badge-neutral" %>"><%= plProduct.isActif() ? "Actif" : "Inactif" %></span></td>
                                <td><div class="actions">
                                    <a class="btn btn-secondary btn-sm" href="${pageContext.request.contextPath}/produits?action=details&amp;id=<%= plProduct.getIdProduit() %>">Détails</a>
                                    <% if (plMagasinier) { %>
                                    <a class="btn btn-secondary btn-sm" href="${pageContext.request.contextPath}/produits?action=edit&amp;id=<%= plProduct.getIdProduit() %>">Modifier</a>
                                    <% if (plProduct.isActif()) { %>
                                    <form method="post" action="${pageContext.request.contextPath}/produits">
                                            <input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}">
                                            <input type="hidden" name="action" value="disable">
                                            <input type="hidden" name="id" value="<%= plProduct.getIdProduit() %>">
                                            <button type="submit" class="btn btn-danger btn-sm">Désactiver</button>
                                        </form>
                                    <% } } %>
                                </div></td>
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
