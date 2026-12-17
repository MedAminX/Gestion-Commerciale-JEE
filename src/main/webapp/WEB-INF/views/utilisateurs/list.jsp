<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="tn.isg.gestioncommerciale.model.Utilisateur,tn.isg.gestioncommerciale.model.Role,tn.isg.gestioncommerciale.model.SessionUser,tn.isg.gestioncommerciale.util.WebUtils" %>
<%@ page import="java.util.List" %>
<%
    List<Utilisateur> uiUsers = (List<Utilisateur>) request.getAttribute("utilisateurs");
    Object uiCurrent = session.getAttribute("currentUser");
    SessionUser uiActor = uiCurrent instanceof SessionUser ? (SessionUser) uiCurrent : null;
%>
<!DOCTYPE html>
<html lang="fr">
<head>
    <%@ include file="/WEB-INF/views/common/head.jspf" %>
    <title>Gestion des utilisateurs | Gestion Commerciale</title>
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
                    <h1>Gestion des utilisateurs</h1>
                    <p>Gérez les comptes et leurs rôles dans l'application.</p>
                </div>
                <a class="btn btn-primary" href="${pageContext.request.contextPath}/utilisateurs?action=new">+ Nouvel utilisateur</a>
            </div>
            <section class="card" aria-labelledby="users-title">
                <div class="toolbar">
                    <h2 id="users-title">Liste des utilisateurs</h2>
                    <% if (uiUsers != null) { %>
                    <span class="text-muted">Nombre d'utilisateurs : <%= uiUsers.size() %></span>
                    <% } %>
                </div>
                <% if (uiUsers == null) { %>
                <div class="alert alert-danger" role="alert">La liste des utilisateurs est indisponible.</div>
                <% } else if (uiUsers.isEmpty()) { %>
                <p class="empty-state">Aucun utilisateur enregistré.</p>
                <% } else { %>
                <div class="table-wrap">
                    <table class="data-table">
                        <thead>
                            <tr><th scope="col">ID</th><th scope="col">Nom et prénom</th><th scope="col">Email</th><th scope="col">Rôle</th><th scope="col">État</th><th scope="col">Actions</th></tr>
                        </thead>
                        <tbody>
                        <% for (Utilisateur uiUser : uiUsers) { %>
                            <tr>
                                <td><%= uiUser.getIdUtilisateur() %></td>
                                <td><strong><%= WebUtils.escapeHtml(uiUser.getNom()) %> <%= WebUtils.escapeHtml(uiUser.getPrenom()) %></strong></td>
                                <td><%= WebUtils.escapeHtml(uiUser.getEmail()) %></td>
                                <td><span class="badge badge-info"><%= uiUser.getRole().name() %></span></td>
                                <td><span class="badge <%= uiUser.isActif() ? "badge-success" : "badge-neutral" %>"><%= uiUser.isActif() ? "Actif" : "Inactif" %></span></td>
                                <td>
                                    <div class="actions">
                                        <a class="btn btn-secondary btn-sm" href="${pageContext.request.contextPath}/utilisateurs?action=details&amp;id=<%= uiUser.getIdUtilisateur() %>">Détails</a>
                                        <a class="btn btn-secondary btn-sm" href="${pageContext.request.contextPath}/utilisateurs?action=edit&amp;id=<%= uiUser.getIdUtilisateur() %>">Modifier le rôle</a>
                                        <% if (uiUser.isActif() && uiActor != null && uiActor.getIdUtilisateur() != uiUser.getIdUtilisateur()) { %>
                                        <form method="post" action="${pageContext.request.contextPath}/utilisateurs">
                                            <input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}">
                                            <input type="hidden" name="action" value="disable">
                                            <input type="hidden" name="id" value="<%= uiUser.getIdUtilisateur() %>">
                                            <button class="btn btn-danger btn-sm" type="submit">Désactiver</button>
                                        </form>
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
        </main>
        <%@ include file="/WEB-INF/views/common/footer.jspf" %>
    </div>
</div>
</body>
</html>
