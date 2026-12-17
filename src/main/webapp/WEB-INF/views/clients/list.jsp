<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="tn.isg.gestioncommerciale.model.Client,tn.isg.gestioncommerciale.model.Role,tn.isg.gestioncommerciale.model.SessionUser,tn.isg.gestioncommerciale.util.WebUtils" %>
<%@ page import="java.util.List" %>
<%
    List<Client> clClients = (List<Client>) request.getAttribute("clients");
    SessionUser clActor = WebUtils.getCurrentUser(request);
    boolean clCommercial = clActor != null && clActor.getRole() == Role.COMMERCIAL;
    String clKeyword = request.getParameter("keyword");
    if (clKeyword == null) { clKeyword = ""; }
%>
<!DOCTYPE html>
<html lang="fr">
<head>
    <%@ include file="/WEB-INF/views/common/head.jspf" %>
    <title>Gestion des clients | Gestion Commerciale</title>
</head>
<body>
<div class="app-layout">
    <%@ include file="/WEB-INF/views/common/sidebar.jspf" %>
    <div class="app-main">
        <%@ include file="/WEB-INF/views/common/header.jspf" %>
        <main class="main-content">
            <%@ include file="/WEB-INF/views/common/messages.jspf" %>
            <div class="page-header">
                <div><h1>Gestion des clients</h1><p>Gérez votre portefeuille de clients.</p></div>
                <% if (clCommercial) { %>
                <a class="btn btn-primary" href="${pageContext.request.contextPath}/clients?action=new">+ Nouveau client</a>
                <% } %>
            </div>
            <section class="card" aria-labelledby="clients-title">
                <div class="toolbar">
                    <h2 id="clients-title">Liste des clients</h2>
                    <% if (clClients != null) { %>
                    <span class="text-muted">Nombre de clients : <%= clClients.size() %></span>
                    <% } %>
                </div>
                <form class="search-form" method="get" action="${pageContext.request.contextPath}/clients">
                    <input type="hidden" name="action" value="search">
                    <div class="form-group">
                        <label for="keyword">Rechercher un client</label>
                        <input class="form-control" type="search" name="keyword" id="keyword" value="<%= WebUtils.escapeHtml(clKeyword) %>" placeholder="Raison sociale ou coordonnées">
                    </div>
                    <button class="btn btn-primary" type="submit">Rechercher</button>
                    <a class="btn btn-secondary" href="${pageContext.request.contextPath}/clients">Réinitialiser</a>
                </form>
                <% if (clClients == null) { %>
                <div class="alert alert-danger" role="alert">La liste des clients est indisponible.</div>
                <% } else if (clClients.isEmpty()) { %>
                <p class="empty-state">Aucun client trouvé.</p>
                <% } else { %>
                <div class="table-wrap">
                    <table class="data-table">
                        <thead>
                            <tr><th scope="col">ID</th><th scope="col">Raison sociale</th><th scope="col">Adresse</th><th scope="col">Téléphone</th><th scope="col">Email</th><th scope="col">Identifiant fiscal</th><th scope="col">État</th><th scope="col">Actions</th></tr>
                        </thead>
                        <tbody>
                        <% for (Client clClient : clClients) { %>
                            <tr>
                                <td><%= clClient.getIdClient() %></td>
                                <td><strong><%= WebUtils.escapeHtml(clClient.getRaisonSociale()) %></strong></td>
                                <td><%= WebUtils.escapeHtml(clClient.getAdresse()) %></td>
                                <td><%= WebUtils.escapeHtml(clClient.getTelephone()) %></td>
                                <td><%= clClient.getEmail() == null || clClient.getEmail().isBlank() ? "—" : WebUtils.escapeHtml(clClient.getEmail()) %></td>
                                <td><%= clClient.getIdentifiantFiscal() == null || clClient.getIdentifiantFiscal().isBlank() ? "—" : WebUtils.escapeHtml(clClient.getIdentifiantFiscal()) %></td>
                                <td><span class="badge <%= clClient.isActif() ? "badge-success" : "badge-neutral" %>"><%= clClient.isActif() ? "Actif" : "Inactif" %></span></td>
                                <td>
                                    <div class="actions">
                                        <a class="btn btn-secondary btn-sm" href="${pageContext.request.contextPath}/clients?action=details&amp;id=<%= clClient.getIdClient() %>">Détails</a>
                                        <% if (clCommercial) { %>
                                        <a class="btn btn-secondary btn-sm" href="${pageContext.request.contextPath}/clients?action=edit&amp;id=<%= clClient.getIdClient() %>">Modifier</a>
                                        <% if (clClient.isActif()) { %>
                                        <form method="post" action="${pageContext.request.contextPath}/clients">
                                            <input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}">
                                            <input type="hidden" name="action" value="disable">
                                            <input type="hidden" name="id" value="<%= clClient.getIdClient() %>">
                                            <button class="btn btn-danger btn-sm" type="submit">Désactiver</button>
                                        </form>
                                        <% } } %>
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
