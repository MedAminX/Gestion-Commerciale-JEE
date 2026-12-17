# Utilisation de l'intelligence artificielle — Projet GestionCommerciale

## 1. Informations générales

* **Projet :** GestionCommerciale (Conception et réalisation d'une application commerciale de gestion des ventes)
* **Module :** Développement JEE — 3ème année Licence Business Information Systems (ISG Tunis)
* **Équipe :** Binôme (Étudiant 1 & Étudiant 2)
* **Outils d'intelligence artificielle utilisés :**
  * **Étudiant 1 :** ChatGPT (OpenAI)
  * **Étudiant 2 :** Gemini (Google)
* **Statut et dernière mise à jour :** Développement complet, intégration finale validée et vérifications terminées (Décembre 2026)

Ce document présente de manière transparente et unifiée l'utilisation des outils d'intelligence artificielle par les deux membres du binôme durant toute la réalisation du projet, conformément aux exigences de la section 10 du cahier des charges.

---

## 2. Objectifs et méthode de travail commune

Les outils d'IA ont été utilisés exclusivement comme assistants pédagogiques et techniques afin de :
* Comprendre les exigences fonctionnelles et techniques du cahier des charges.
* Structurer l'architecture MVC en couches (Modèle, DAO, Service, Contrôleur, Filtres, Utilitaires et Vues JSP) sans recourir aux frameworks interdits (Spring, Hibernate, JPA).
* Concevoir le modèle relationnel commun (`01_schema.sql`) et le contrat d'interface (`CONTRAT_COMMUN.md`).
* Obtenir des propositions de code, les analyser ligne par ligne et les adapter aux conventions du projet.
* Diagnostiquer les erreurs de configuration (JDK 21, Tomcat 10.1, JDBC, SQL Server) et vérifier la cohérence des transactions.

**Démarche appliquée à chaque étape :**
1. Identification du besoin métier ou technique.
2. Formulation d'une requête ciblée à l'assistant IA.
3. Analyse et compréhension détaillée de la réponse (en français et en arabe tunisien).
4. Intégration manuelle et adaptation au `CONTRAT_COMMUN.md`.
5. Compilation Maven, déploiement sur Apache Tomcat 10.1 et exécution de tests réels sur SQL Server.

---

## 3. Partie Étudiant 1 — Socle technique, Sécurité, Clients, Produits et Commandes

### 3.1 Tâches réalisées avec l'assistance de l'IA (ChatGPT)

| Tâche | Assistance apportée par l'IA |
|---|---|
| Analyse et architecture | Organisation des packages MVC et rédaction du `CONTRAT_COMMUN.md` |
| Environnement technique | Configuration du JDK 21, Maven (`pom.xml`), Tomcat 10.1 et SQL Server (TCP/IP) |
| Connexion JDBC | Conception de `DatabaseConnection.java` via variables d'environnement (`DB_URL`, `DB_USER`, `DB_PASSWORD`) |
| Sécurité et authentification | Mise en place du hachage PBKDF2-HMAC-SHA256 et des filtres (`EncodingFilter`, `AuthenticationFilter`, `AuthorizationFilter`, `CsrfFilter`) |
| Modules métier (Étudiant 1) | Développement des entités, DAO, Services, Servlets et JSP pour les Utilisateurs, Clients, Produits et Commandes |
| Gestion des erreurs | Configuration des pages d'erreur (`403.jsp`, `404.jsp`, `500.jsp`, `503.jsp`) et capture de `DataAccessException` |
| Documentation | Rédaction initiale du `README.md` et de la première partie d'`AI_USAGE.md` |

### 3.2 Exemples représentatifs de prompts (Étudiant 1)

* **Prompt 1 (Connexion JDBC) :** *« Passe à l'étape 5.7 — Création de la classe DatabaseConnection.java, progressivement avec une explication détaillée du code ligne par ligne en français et en arabe tunisien séparément. »*
* **Prompt 2 (Variables d'environnement) :** *« La classe DatabaseConnection.java est créée. Passe à l'étape 5.7.4 — Configuration des variables d'environnement sous Windows, progressivement en français et en arabe tunisien séparément. »*
* **Prompt 3 (Transmission Servlet $\rightarrow$ JSP) :** *« Passe à l'étape 5.9.4 — Transmission des données entre Servlet et JSP avec setAttribute(), avec explication détaillée en français et en arabe tunisien séparément. »*
* **Prompt 4 (Diagnostic d'erreur JDBC) :** Transmission de l'exception `java.sql.SQLException: Database configuration is missing` pour identifier l'absence de chargement des variables d'environnement dans le processus Tomcat et résoudre le problème par redémarrage complet du serveur et de l'IDE.

### 3.3 Éléments générés conservés ou modifiés (Étudiant 1)

* **Conservés :** Configuration `pom.xml` (Java 21, Jakarta Servlet 6.0 / JSP 3.1, pilote JDBC SQL Server, packaging WAR), classe utilitaire `DatabaseConnection.java`, architecture 4 couches et filtres de sécurité.
* **Modifiés / Nettoyés :** Suppression des classes REST générées par défaut par l'archétype Maven ; archivage puis suppression des fichiers temporaires de diagnostic (`DatabaseConnectionTest.java`, `TestServlet.java`, `test.jsp`) après validation de la connexion JDBC sous Tomcat ; migration des requêtes SQL de test vers les classes DAO dédiées.

### 3.4 Vérifications techniques réalisées par l'Étudiant 1

* Compilation Maven (`BUILD SUCCESS`) et inspection de l'archive WAR générée (présence des classes compilées et absence des fichiers temporaires).
* Validation de la connexion SQL Server avec le compte applicatif dédié (`gc_app`) disposant du principe du moindre privilège (`03_permissions.sql`).
* Vérification du cycle complet de gestion des clients, produits et commandes (création, calcul HT/TVA/TTC, validation et recherche).

---

## 4. Partie Étudiant 2 — Livraison, Facturation, Règlements et Tableau de bord

### 4.1 Tâches réalisées avec l'assistance de l'IA (Gemini)

| Tâche | Assistance apportée par l'IA |
|---|---|
| Analyse et jonction | Compréhension du point de jonction (`COMMANDE` validée) et respect strict du `CONTRAT_COMMUN.md` |
| Données de test SQL | Rédaction des scripts de données de test et des requêtes d'audit de cohérence SQL Server |
| Module Bons de livraison | Développement de `BonLivraison`, `LigneBL`, `BonLivraisonDAO`, `LigneBLDAO`, `LivraisonService`, `BonLivraisonServlet` et des vues JSP |
| Module Facturation | Développement de `Facture`, `LigneFacture`, `FactureDAO`, `LigneFactureDAO`, `FactureService`, `FactureServlet` et des vues JSP |
| Module Règlements | Développement de `Reglement`, `ReglementDAO`, `ReglementService`, `ReglementServlet` et des vues JSP |
| Module Tableau de bord | Développement de `DashboardStats`, `DashboardDAO`, `DashboardService`, `DashboardServlet` et `dashboard.jsp` (indicateurs temps réel et graphiques SVG/CSS) |
| Intégrité et concurrence | Mise en place des transactions JDBC (`commit`/`rollback`), verrous SQL Server (`UPDLOCK, HOLDLOCK`) et prévention de la double facturation et des dépassements |

### 4.2 Exemples représentatifs de prompts (Étudiant 2)

* **Prompt 1 (Bons de livraison et transactions) :** *« Aide-moi à développer le module des bons de livraison avec gestion des livraisons partielles, calcul du reste à livrer et mise à jour transactionnelle du stock et du statut de la commande. »*
* **Prompt 2 (Facturation et prévention de doublons) :** *« Comment calculer les montants HT, TVA et TTC avec BigDecimal et empêcher strictement la double facturation d'un bon de livraison sous SQL Server ? »*
* **Prompt 3 (Règlements partiels et totaux) :** *« Aide-moi à implémenter l'enregistrement des règlements partiels et totaux avec calcul du reste à payer et mise à jour automatique du statut de la facture dans une transaction JDBC. »*
* **Prompt 4 (Tableau de bord) :** *« Comment afficher les indicateurs réels depuis SQL Server sans double comptage et intégrer des graphiques légers sans dépendance externe ? »*

### 4.3 Éléments générés conservés ou modifiés (Étudiant 2)

* **Conservés :** Architecture MVC en 4 couches, calculs financiers exacts avec `BigDecimal` (`RoundingMode.HALF_UP` à 3 décimales), requêtes `PreparedStatement`, gestion transactionnelle JDBC.
* **Adaptations effectuées :**
  * Correction de la référence de rôle dans `dashboard.jsp` pour utiliser `Role.ADMINISTRATEUR` conformément à l'énumération commune du projet.
  * Conservation intacte de tous les fichiers communs (`AuthorizationFilter.java`, `AuthenticationFilter.java`, `CsrfFilter.java`, `sidebar.jspf`, modèles communs) pour garantir une intégration sans conflit.
  * Enrichissement visuel de `dashboard.jsp` avec des graphiques SVG/CSS natifs (taux de recouvrement et répartition des encaissements) sans bibliothèque externe.

---

## 5. Harmonisation finale et vérifications d'intégration (Décembre 2026)

Lors de la phase d'intégration finale réunissant les modules de l'Étudiant 1 et de l'Étudiant 2 au sein de l'application unique `GestionCommerciale`, les ajustements et vérifications suivants ont été effectués :

### 5.1 Ajustements techniques appliqués après revue de code
* **Uniformisation de la gestion des erreurs JDBC (`HTTP 503`) :** Ajout de la capture explicite de `DataAccessException` dans les Servlets du module Étudiant 2 (`BonLivraisonServlet`, `FactureServlet`, `ReglementServlet`, `DashboardServlet`) afin de renvoyer systématiquement la page d'erreur `503.jsp` (`Service Unavailable`), en cohérence avec les Servlets de l'Étudiant 1.
* **Complétion de `ReglementServlet` :** Implémentation du traitement `action=details` dans `doGet()` pour aligner le contrôleur avec les règles d'accès déclarées dans `CONTRAT_COMMUN.md` et `AuthorizationFilter`.
* **Compatibilité des paramètres HTTP :** Prise en charge conjointe des paramètres `commandeId` et `idCommande` dans `BonLivraisonServlet` et harmonisation de la documentation dans `CONTRAT_COMMUN.md`.
* **Mise à jour documentaire :** Actualisation des statuts d'avancement dans `README.md` et fusion complète des journaux IA dans le présent fichier `AI_USAGE.md`.

### 5.2 Validation des 8 scénarios de test obligatoires du cahier des charges
L'ensemble des scénarios de bout en bout a été exécuté sur Apache Tomcat 10.1 connecté à Microsoft SQL Server :
1. **Référentiel :** Création de clients et de produits, vérification de leur affichage et de la recherche.
2. **Commandes :** Création d'une commande multi-lignes avec calcul automatique des montants HT, TVA et TTC.
3. **Livraison partielle :** Validation d'une commande et émission d'un premier BL partiel $\rightarrow$ passage au statut `PARTIELLEMENT_LIVREE` et décrémentation exacte du stock.
4. **Livraison du solde et blocage d'excès :** Émission d'un second BL pour le reliquat $\rightarrow$ passage au statut `LIVREE` ; refus propre de toute quantité supérieure au reste à livrer.
5. **Facturation et anti-doublon :** Génération d'une facture à partir des quantités livrées (`NON_REGLEE`) et blocage strict de toute tentative de double facturation d'un même BL (contrôle applicatif + contrainte `UNIQUE` en base).
6. **Règlement partiel :** Enregistrement d'un paiement inférieur au TTC $\rightarrow$ passage au statut `PARTIELLEMENT_REGLEE` et calcul exact du reste à payer.
7. **Règlement total :** Paiement du solde restant $\rightarrow$ reste à payer égal à `0.000` et passage automatique au statut `REGLEE`.
8. **Sécurité et opérations interdites :** Vérification du rejet propre (HTTP `403`, messages d'erreur métier et `rollback` JDBC) face aux accès non autorisés par URL, jetons CSRF invalides, quantités ou montants négatifs, livraisons supérieures au stock et règlements dépassant le solde.

---

## 6. Sécurité, confidentialité et responsabilité académique

* **Confidentialité :** Aucun mot de passe, chaîne de connexion réelle ou donnée sensible n'a été transmis aux outils d'IA ni enregistré en clair dans le code source (utilisation exclusive des variables d'environnement système et hachage PBKDF2 des mots de passe).
* **Responsabilité :** Chaque proposition générée par l'IA a été relue, comprise, adaptée et testée par les membres du binôme. Les deux étudiants maîtrisent l'intégralité de l'architecture et du processus commercial en vue de la soutenance technique.