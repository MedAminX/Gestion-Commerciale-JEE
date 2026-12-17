<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="tn.isg.gestioncommerciale.model.Client,tn.isg.gestioncommerciale.model.Role,tn.isg.gestioncommerciale.model.SessionUser,tn.isg.gestioncommerciale.util.WebUtils" %>
<%
    Client cfClient = (Client) request.getAttribute("client");
    boolean cfEdit = Boolean.TRUE.equals(request.getAttribute("editMode"));
    SessionUser cfActor = WebUtils.getCurrentUser(request);
    boolean cfCommercial = cfActor != null && cfActor.getRole() == Role.COMMERCIAL;
%>
<!DOCTYPE html>
<html lang="fr">
<head>
    <%@ include file="/WEB-INF/views/common/head.jspf" %>
    <title>Formulaire client | Gestion Commerciale</title>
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
                    <h1><%= cfEdit ? "Modifier le client" : "Nouveau client" %></h1>
                    <p><%= cfEdit ? "Mettez à jour les coordonnées du client." : "Ajoutez un client à votre portefeuille." %></p>
                </div>
                <a class="btn btn-secondary" href="${pageContext.request.contextPath}/clients">Retour à la liste</a>
            </div>
            <% if (!cfCommercial) { %>
            <div class="alert alert-danger" role="alert">Action non autorisée.</div>
            <% } else if (cfEdit && cfClient == null) { %>
            <div class="alert alert-danger" role="alert">Client introuvable.</div>
            <% } else { %>
            <section class="card" aria-labelledby="client-form-title">
                <h2 id="client-form-title">Informations du client</h2>
                <p class="text-muted">Les champs marqués d'un astérisque sont obligatoires.</p>
                <form method="post" action="${pageContext.request.contextPath}/clients">
                    <input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}">
                    <input type="hidden" name="action" value="<%= cfEdit ? "update" : "create" %>">
                    <% if (cfEdit) { %>
                    <input type="hidden" name="id" value="<%= cfClient.getIdClient() %>">
                    <% } %>
                    <div class="form-grid">
                        <div class="form-group full-width">
                            <label for="raisonSociale">Raison sociale *</label>
                            <input class="form-control" type="text" id="raisonSociale" name="raisonSociale" maxlength="150" value="<%= cfClient == null ? "" : WebUtils.escapeHtml(cfClient.getRaisonSociale()) %>" required>
                        </div>
                        <div class="form-group full-width">
                            <label for="adresse">Adresse *</label>
                            <textarea class="form-control" id="adresse" name="adresse" maxlength="255" rows="3" required><%= cfClient == null ? "" : WebUtils.escapeHtml(cfClient.getAdresse()) %></textarea>
                        </div>
                        <div class="form-group">
                            <label for="telephone">Téléphone *</label>
                            <input class="form-control" type="tel" id="telephone" name="telephone" maxlength="25" value="<%= cfClient == null ? "" : WebUtils.escapeHtml(cfClient.getTelephone()) %>" required>
                        </div>
                        <div class="form-group">
                            <label for="email">Adresse email</label>
                            <input class="form-control" type="email" id="email" name="email" maxlength="255" value="<%= cfClient == null || cfClient.getEmail() == null ? "" : WebUtils.escapeHtml(cfClient.getEmail()) %>">
                        </div>
                        <div class="form-group full-width">
                            <label for="identifiantFiscal">Identifiant fiscal</label>
                            <input class="form-control" type="text" id="identifiantFiscal" name="identifiantFiscal" maxlength="50" value="<%= cfClient == null || cfClient.getIdentifiantFiscal() == null ? "" : WebUtils.escapeHtml(cfClient.getIdentifiantFiscal()) %>">
                        </div>
                    </div>
                    <% if (cfEdit) { %><p class="form-help">La modification des coordonnées ne change pas l'état actif ou inactif du client.</p><% } %>
                    <div class="form-actions">
                        <button class="btn btn-primary" type="submit"><%= cfEdit ? "Enregistrer les modifications" : "Créer le client" %></button>
                        <a class="btn btn-secondary" href="${pageContext.request.contextPath}/clients">Annuler</a>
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
