<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="tn.isg.gestioncommerciale.model.Utilisateur,tn.isg.gestioncommerciale.model.Role,tn.isg.gestioncommerciale.model.SessionUser,tn.isg.gestioncommerciale.util.WebUtils" %>
<%
    Utilisateur ufUser = (Utilisateur) request.getAttribute("utilisateur");
    boolean ufEdit = Boolean.TRUE.equals(request.getAttribute("editMode"));
%>
<!DOCTYPE html>
<html lang="fr">
<head>
    <%@ include file="/WEB-INF/views/common/head.jspf" %>
    <title>Formulaire utilisateur | Gestion Commerciale</title>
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
                    <h1><%= ufEdit ? "Modifier le rôle" : "Nouvel utilisateur" %></h1>
                    <p><%= ufEdit ? "Mettez à jour le rôle du compte." : "Créez un compte et attribuez-lui un rôle." %></p>
                </div>
                <a class="btn btn-secondary" href="${pageContext.request.contextPath}/utilisateurs">Retour à la liste</a>
            </div>
            <% if (ufEdit && ufUser == null) { %>
            <div class="alert alert-danger" role="alert">Utilisateur introuvable.</div>
            <% } else { %>
            <section class="card" aria-labelledby="user-form-title">
                <h2 id="user-form-title">Informations du compte</h2>
                <form method="post" action="${pageContext.request.contextPath}/utilisateurs">
                    <input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}">
                    <input type="hidden" name="action" value="<%= ufEdit ? "update" : "create" %>">
                    <% if (ufEdit) { %>
                    <input type="hidden" name="id" value="<%= ufUser.getIdUtilisateur() %>">
                    <% } %>
                    <div class="form-grid">
                        <% if (ufEdit) { %>
                        <div class="form-group"><label for="nom">Nom</label><input class="form-control" id="nom" type="text" value="<%= WebUtils.escapeHtml(ufUser.getNom()) %>" readonly></div>
                        <div class="form-group"><label for="prenom">Prénom</label><input class="form-control" id="prenom" type="text" value="<%= WebUtils.escapeHtml(ufUser.getPrenom()) %>" readonly></div>
                        <div class="form-group full-width"><label for="email">Adresse email</label><input class="form-control" id="email" type="email" value="<%= WebUtils.escapeHtml(ufUser.getEmail()) %>" readonly></div>
                        <% } else { %>
                        <div class="form-group"><label for="nom">Nom</label><input class="form-control" id="nom" name="nom" type="text" maxlength="100" autocomplete="family-name" required></div>
                        <div class="form-group"><label for="prenom">Prénom</label><input class="form-control" id="prenom" name="prenom" type="text" maxlength="100" autocomplete="given-name" required></div>
                        <div class="form-group full-width"><label for="email">Adresse email</label><input class="form-control" id="email" name="email" type="email" maxlength="255" autocomplete="off" required></div>
                        <div class="form-group full-width">
                            <label for="password">Mot de passe temporaire</label>
                            <input class="form-control" id="password" name="password" type="password" minlength="12" maxlength="128" autocomplete="new-password" aria-describedby="password-help" required>
                            <small class="form-help" id="password-help">Entre 12 et 128 caractères.</small>
                        </div>
                        <% } %>
                        <div class="form-group full-width">
                            <label for="role">Rôle</label>
                            <select class="form-control" id="role" name="role" required>
                                <% if (!ufEdit) { %><option value="" selected disabled>Choisir un rôle</option><% } %>
                                <% for (Role ufRole : Role.values()) { %>
                                <option value="<%= ufRole.name() %>"<%= ufEdit && ufUser.getRole() == ufRole ? " selected" : "" %>><%= ufRole.name() %></option>
                                <% } %>
                            </select>
                            <% if (ufEdit) { %><small class="form-help">Seul le rôle est modifiable. Les autres informations restent inchangées.</small><% } %>
                        </div>
                    </div>
                    <div class="form-actions">
                        <button class="btn btn-primary" type="submit"><%= ufEdit ? "Enregistrer le rôle" : "Créer l'utilisateur" %></button>
                        <a class="btn btn-secondary" href="${pageContext.request.contextPath}/utilisateurs">Annuler</a>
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
