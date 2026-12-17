<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<!DOCTYPE html>
<html lang="fr">
<head>
    <%@ include file="/WEB-INF/views/common/head.jspf" %>
    <title>Connexion | Gestion Commerciale</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/login.css">
    <script src="${pageContext.request.contextPath}/js/login.js" defer></script>
</head>
<body class="login-page">
    <main class="login-layout">
        <section class="login-brand" aria-labelledby="brand-title">
            <div class="login-brand-content">
                <div class="login-logo" aria-hidden="true">
                    <svg viewBox="0 0 24 24" width="32" height="32" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round">
                        <rect x="4" y="7" width="16" height="14" rx="2"/>
                        <path d="M8 9V6a4 4 0 0 1 8 0v3"/>
                    </svg>
                </div>
                <p class="login-kicker">VOTRE ESPACE DE GESTION</p>
                <h2 id="brand-title">Gestion <br>Commerciale</h2>
                <p class="login-intro">Pilotez votre activité commerciale depuis un espace de travail unique.</p>
                <ul class="login-features">
                    <li><span aria-hidden="true">01</span> Gestion des clients</li>
                    <li><span aria-hidden="true">02</span> Produits et stocks</li>
                    <li><span aria-hidden="true">03</span> Suivi des commandes</li>
                    <li><span aria-hidden="true">04</span> Livraisons et facturation</li>
                </ul>
            </div>
            <p class="login-brand-footer">ISG Tunis &middot; Projet JEE &middot; 2026–2027</p>
        </section>
        <section class="login-panel" aria-labelledby="login-title">
            <div class="login-card">
                <p class="login-kicker">ESPACE PROFESSIONNEL</p>
                <h1 id="login-title">Bienvenue</h1>
                <p class="login-description">Connectez-vous à votre espace de travail.</p>

                <%@ include file="/WEB-INF/views/common/messages.jspf" %>

                <form class="login-form" method="post" action="${pageContext.request.contextPath}/login">
                    <input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}">
                    <div class="form-group">
                        <label for="login-email">Adresse email</label>
                        <input id="login-email" class="form-control" type="email" name="email"
                               maxlength="255" autocomplete="username" placeholder="nom@exemple.com" required>
                    </div>
                    <div class="form-group">
                        <label for="login-password">Mot de passe</label>
                        <div class="login-password-wrap">
                            <input id="login-password" class="form-control" type="password" name="password"
                                   maxlength="128" autocomplete="current-password" required>
                            <button id="login-password-toggle" class="login-password-toggle" type="button"
                                    aria-controls="login-password" aria-pressed="false" hidden>Afficher</button>
                        </div>
                    </div>
                    <button class="btn btn-primary btn-block login-submit" type="submit">Se connecter</button>
                </form>
                <p class="login-notice">Accès réservé aux utilisateurs autorisés.</p>
            </div>
        </section>
    </main>
</body>
</html>
