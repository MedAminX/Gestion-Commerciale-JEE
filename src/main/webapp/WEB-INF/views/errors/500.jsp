<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<!DOCTYPE html>
<html lang="fr">
<head>
    <%@ include file="/WEB-INF/views/common/head.jspf" %>
    <title>500 — Erreur interne du serveur | Gestion Commerciale</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/errors.css">
</head>
<body class="error-page">
    <main class="error-layout">
        <div class="error-brand">Gestion Commerciale</div>
        <section class="card error-card" aria-labelledby="error-title">
            <svg class="error-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" focusable="false">
                <circle cx="12" cy="12" r="9"/>
                <path d="M12 7v6m0 3h.01"/>
            </svg>
            <p class="error-code">500</p>
            <h1 id="error-title">Erreur interne du serveur</h1>
            <p class="error-description">Une erreur inattendue est survenue. Veuillez réessayer ultérieurement.</p>
            <a class="btn btn-primary" href="${pageContext.request.contextPath}/produits">&larr; Revenir à l'application</a>
        </section>
        <%@ include file="/WEB-INF/views/common/footer.jspf" %>
    </main>
</body>
</html>
