<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="tn.isg.gestioncommerciale.model.Client,tn.isg.gestioncommerciale.model.Role,tn.isg.gestioncommerciale.model.SessionUser,tn.isg.gestioncommerciale.util.WebUtils" %>
<%
    Client cdClient = (Client) request.getAttribute("client");
    SessionUser cdActor = WebUtils.getCurrentUser(request);
    boolean cdCommercial = cdActor != null && cdActor.getRole() == Role.COMMERCIAL;
    boolean cdMagasinier = cdActor != null && cdActor.getRole() == Role.MAGASINIER;
    String cdBack = cdMagasinier ? "/commandes" : "/clients";
%>
<!DOCTYPE html>
<html lang="fr">
<head>
    <%@ include file="/WEB-INF/views/common/head.jspf" %>
    <title>Détails client | Gestion Commerciale</title>
</head>
<body>
<div class="app-layout">
    <%@ include file="/WEB-INF/views/common/sidebar.jspf" %>
    <div class="app-main">
        <%@ include file="/WEB-INF/views/common/header.jspf" %>
        <main class="main-content">
            <%@ include file="/WEB-INF/views/common/messages.jspf" %>
            <div class="page-header">
                <div><h1>Détails du client</h1><p>Consultez les informations et les coordonnées du client.</p></div>
                <a class="btn btn-secondary" href="<%= request.getContextPath() + cdBack %>"><%= cdMagasinier ? "Retour aux commandes" : "Retour à la liste" %></a>
            </div>
            <% if (cdClient == null) { %>
            <div class="alert alert-danger" role="alert">Client introuvable.</div>
            <% } else { %>
            <section class="card" aria-labelledby="client-detail-title">
                <div class="toolbar">
                    <h2 id="client-detail-title"><%= WebUtils.escapeHtml(cdClient.getRaisonSociale()) %></h2>
                    <span class="badge <%= cdClient.isActif() ? "badge-success" : "badge-neutral" %>"><%= cdClient.isActif() ? "Actif" : "Inactif" %></span>
                </div>
                <dl class="detail-grid">
                    <div class="detail-item"><dt>Identifiant</dt><dd><%= cdClient.getIdClient() %></dd></div>
                    <div class="detail-item"><dt>Raison sociale</dt><dd><%= WebUtils.escapeHtml(cdClient.getRaisonSociale()) %></dd></div>
                    <div class="detail-item"><dt>Adresse</dt><dd><%= WebUtils.escapeHtml(cdClient.getAdresse()) %></dd></div>
                    <div class="detail-item"><dt>Téléphone</dt><dd><%= WebUtils.escapeHtml(cdClient.getTelephone()) %></dd></div>
                    <div class="detail-item"><dt>Adresse email</dt><dd><%= cdClient.getEmail() == null || cdClient.getEmail().isBlank() ? "—" : WebUtils.escapeHtml(cdClient.getEmail()) %></dd></div>
                    <div class="detail-item"><dt>Identifiant fiscal</dt><dd><%= cdClient.getIdentifiantFiscal() == null || cdClient.getIdentifiantFiscal().isBlank() ? "—" : WebUtils.escapeHtml(cdClient.getIdentifiantFiscal()) %></dd></div>
                    <div class="detail-item"><dt>État du client</dt><dd><%= cdClient.isActif() ? "Actif" : "Inactif" %></dd></div>
                </dl>
                <% if (cdCommercial) { %>
                <div class="form-actions">
                    <a class="btn btn-primary" href="${pageContext.request.contextPath}/clients?action=edit&amp;id=<%= cdClient.getIdClient() %>">Modifier le client</a>
                </div>
                <% } %>
            </section>
            <% } %>
        </main>
        <%@ include file="/WEB-INF/views/common/footer.jspf" %>
    </div>
</div>
</body>
</html>
