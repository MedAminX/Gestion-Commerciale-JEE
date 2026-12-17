<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="tn.isg.gestioncommerciale.model.Utilisateur,tn.isg.gestioncommerciale.model.Role,tn.isg.gestioncommerciale.model.SessionUser,tn.isg.gestioncommerciale.util.WebUtils" %>
<%
    Utilisateur udUser = (Utilisateur) request.getAttribute("utilisateur");
%>
<!DOCTYPE html>
<html lang="fr">
<head>
    <%@ include file="/WEB-INF/views/common/head.jspf" %>
    <title>Détails utilisateur | Gestion Commerciale</title>
</head>
<body>
<div class="app-layout">
    <%@ include file="/WEB-INF/views/common/sidebar.jspf" %>
    <div class="app-main">
        <%@ include file="/WEB-INF/views/common/header.jspf" %>
        <main class="main-content">
            <%@ include file="/WEB-INF/views/common/messages.jspf" %>
            <div class="page-header">
                <div><h1>Détails de l'utilisateur</h1><p>Consultez les informations du compte.</p></div>
                <a class="btn btn-secondary" href="${pageContext.request.contextPath}/utilisateurs">Retour à la liste</a>
            </div>
            <% if (udUser == null) { %>
            <div class="alert alert-danger" role="alert">Utilisateur introuvable.</div>
            <% } else { %>
            <section class="card" aria-labelledby="user-detail-title">
                <div class="toolbar">
                    <h2 id="user-detail-title"><%= WebUtils.escapeHtml(udUser.getPrenom()) %> <%= WebUtils.escapeHtml(udUser.getNom()) %></h2>
                    <span class="badge <%= udUser.isActif() ? "badge-success" : "badge-neutral" %>"><%= udUser.isActif() ? "Actif" : "Inactif" %></span>
                </div>
                <dl class="detail-grid">
                    <div class="detail-item"><dt>Identifiant</dt><dd><%= udUser.getIdUtilisateur() %></dd></div>
                    <div class="detail-item"><dt>Rôle</dt><dd><span class="badge badge-info"><%= udUser.getRole().name() %></span></dd></div>
                    <div class="detail-item"><dt>Nom</dt><dd><%= WebUtils.escapeHtml(udUser.getNom()) %></dd></div>
                    <div class="detail-item"><dt>Prénom</dt><dd><%= WebUtils.escapeHtml(udUser.getPrenom()) %></dd></div>
                    <div class="detail-item"><dt>Adresse email</dt><dd><%= WebUtils.escapeHtml(udUser.getEmail()) %></dd></div>
                    <div class="detail-item"><dt>État du compte</dt><dd><%= udUser.isActif() ? "Actif" : "Inactif" %></dd></div>
                </dl>
                <div class="form-actions">
                    <a class="btn btn-primary" href="${pageContext.request.contextPath}/utilisateurs?action=edit&amp;id=<%= udUser.getIdUtilisateur() %>">Modifier le rôle</a>
                </div>
            </section>
            <% } %>
        </main>
        <%@ include file="/WEB-INF/views/common/footer.jspf" %>
    </div>
</div>
</body>
</html>
