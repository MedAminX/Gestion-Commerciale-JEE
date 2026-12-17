# GestionCommerciale — Application Web de Gestion des Ventes (Jakarta EE)

![Java](https://img.shields.io/badge/Java-21%20LTS-orange?style=for-the-badge&logo=openjdk)
![Jakarta EE](https://img.shields.io/badge/Jakarta%20EE-10%20(Servlet%206.0%20%7C%20JSP%203.1)-blue?style=for-the-badge&logo=eclipseide)
![Apache Tomcat](https://img.shields.io/badge/Apache%20Tomcat-10.1-yellow?style=for-the-badge&logo=apachetomcat)
![SQL Server](https://img.shields.io/badge/Microsoft%20SQL%20Server-2025%20Express-CC2927?style=for-the-badge&logo=microsoftsqlserver)
![Maven](https://img.shields.io/badge/Apache%20Maven-3.9-C71A36?style=for-the-badge&logo=apachemaven)
![Architecture](https://img.shields.io/badge/Architecture-MVC%204%20Couches%20%7C%20JDBC%20Pur-success?style=for-the-badge)

## 1. Présentation du projet

**GestionCommerciale** est une application web d'entreprise dédiée à la gestion complète du cycle de vente B2B/B2C, conçue et développée en **Jakarta EE** natif (sans framework ORM ou IoC externe) avec une base de données **Microsoft SQL Server**.

Réalisée dans le cadre du projet de fin de semestre de 3ème année **Licence Business Information Systems (ISG Tunis)**, cette application automatise et sécurise l'intégralité de la chaîne commerciale :

```text
[Client] ──▶ [Commande] ──▶ [Validation] ──▶ [Bon(s) de Livraison] ──▶ [Facture] ──▶ [Règlement(s)]
```

### Points forts techniques (Architecture & Ingénierie)
* **Architecture MVC stricte en 4 couches :** Séparation nette des responsabilités (`model`, `dao`, `service`, `controller`) soutenue par une chaîne de filtres (`filter`) et des vues JSP découplées de toute logique métier ou SQL.
* **Intégrité transactionnelle & Concurrence :** Gestion explicite des transactions JDBC (`commit` / `rollback`) et verrous pessimistes SQL Server (`WITH (UPDLOCK, HOLDLOCK)`) empêchant les livraisons excessives, la double facturation et les dépassements de paiement lors d'accès simultanés.
* **Précision financière :** Calculs monétaires exacts en `BigDecimal` (`RoundingMode.HALF_UP` à 3 décimales — Dinar Tunisien `DT`) avec conservation des prix et taux de TVA historiques sur chaque document.
* **Sécurité multicouche :** Hachage des mots de passe par **PBKDF2-HMAC-SHA256**, protection contre la fixation de session, jetons **CSRF** sur chaque formulaire `POST`, requêtes `PreparedStatement` systématiques et contrôle d'accès par rôles (RBAC) côté serveur.

---

## 2. Fonctionnalités et Rôles (RBAC)

L'application gère 4 profils métiers aux permissions strictement contrôlées par `AuthorizationFilter` :

| Rôle | Périmètre fonctionnel et responsabilités |
| :--- | :--- |
| **Administrateur** | Gestion complète des comptes utilisateurs, attribution des rôles, activation/désactivation des comptes et supervision globale du tableau de bord. |
| **Commercial** | Gestion du référentiel clients et produits, création de commandes multi-lignes, calcul automatique HT/TVA/TTC, validation ou annulation des commandes et consultation de l'historique client. |
| **Gestionnaire / Magasinier** | Suivi des commandes validées à préparer, émission de bons de livraison (partiels ou complets), calcul en temps réel du reste à livrer et décrémentation transactionnelle du stock. |
| **Comptable** | Facturation des quantités réellement livrées (avec blocage strict des doublons), enregistrement des règlements partiels ou totaux (Espèces, Chèque, Virement), suivi du reste à payer et pilotage financier. |

### Modules clés implémentés
1. **Authentification & Sécurité :** Connexion sécurisée, gestion de session HTTP, déconnexion propre et pages d'erreur personnalisées (`403`, `404`, `500`, `503`).
2. **Référentiel Clients & Produits :** Opérations CRUD complètes, recherche multicritère, contrôle de disponibilité des stocks et protection de l'intégrité référentielle.
3. **Gestion des Commandes :** Cycle de vie complet (`BROUILLON` $\rightarrow$ `VALIDEE` $\rightarrow$ `PARTIELLEMENT_LIVREE` $\rightarrow$ `LIVREE` / `ANNULEE`).
4. **Bons de Livraison (BL) :** Livraisons fractionnées sur une même commande, vérification stricte `quantité <= reste à livrer` et `quantité <= stock disponible`.
5. **Facturation :** Génération automatique d'un numéro unique par séquence SQL (`SEQ_FACTURE`), liaison directe aux lignes de BL (`UNIQUE` sur `id_ligne_bl`) garantissant l'impossibilité de facturer deux fois une même livraison.
6. **Règlements & Recouvrement :** Paiements fractionnés, calcul dynamique du solde restant et mise à jour automatique du statut de la facture (`NON_REGLEE` $\rightarrow$ `PARTIELLEMENT_REGLEE` $\rightarrow$ `REGLEE`).
7. **Tableau de Bord Décisionnel :** Indicateurs clés en temps réel depuis SQL Server (chiffre d'affaires commandé, montant facturé, encaissements, impayés) avec visualisations SVG/CSS natives sans dépendance externe.

---

## 3. Stack Technique

| Couche / Outil | Technologie & Version | Rôle dans le projet |
| :--- | :--- | :--- |
| **Langage** | Java SE 21.0.12 LTS | Développement backend, `BigDecimal`, `java.time` |
| **Spécification Web** | Jakarta EE 10 (Servlet 6.0, JSP 3.1, JSTL 3.0) | Contrôleurs HTTP, filtres de sécurité et vues dynamiques |
| **Serveur d'applications** | Apache Tomcat 10.1 | Conteneur de Servlets et exécution de l'archive WAR |
| **Base de données** | Microsoft SQL Server 2025 Express | Persistance relationnelle, séquences, contraintes et verrous |
| **Accès aux données** | JDBC Pur (`mssql-jdbc` 13.6.2) | `PreparedStatement`, `ResultSet`, gestion des transactions |
| **Build & Dépendances** | Apache Maven 3.9 | Gestion du cycle de vie et génération du package `.war` |
| **Frontend** | HTML5, CSS3, JavaScript Vanilla, SVG | Interfaces responsives et graphiques du tableau de bord |

---

## 4. Architecture du Projet

```text
GestionCommerciale/
├── database/                           # Scripts SQL Server (Schéma, données, permissions)
│   ├── 01_schema.sql                   # Création des 10 tables, contraintes, index et séquences
│   ├── 02_seed_data.sql                # Données initiales (utilisateurs, référentiel)
│   ├── 03_permissions.sql              # Principe du moindre privilège pour le compte gc_app
│   └── 03_student2_test_data.sql       # Jeu de données pour scénarios de livraison/facturation
├── docs/                               # Documentation technique et contrat d'interface
│   └── CONTRAT_COMMUN.md               # Spécifications partagées (Modèle, URLs, Statuts, Règles)
├── src/
│   └── main/
│       ├── java/tn/isg/gestioncommerciale/
│       │   ├── controller/             # Servlets HTTP (Auth, Client, Produit, Commande, BL, Facture, Reglement, Dashboard)
│       │   ├── dao/                    # Data Access Objects (Requêtes SQL paramétrées JDBC)
│       │   ├── exception/              # Exceptions métier (BusinessException) et techniques (DataAccessException)
│       │   ├── filter/                 # Chaîne de filtres (Encoding, Authentication, Authorization, Csrf)
│       │   ├── model/                  # JavaBeans et Énumérations de statuts/rôles
│       │   ├── service/                # Logique métier, calculs BigDecimal et gestion des transactions JDBC
│       │   └── util/                   # DatabaseConnection, PasswordUtil (PBKDF2), ValidationUtil, CsrfUtil
│       └── webapp/
│           ├── css/                    # Feuilles de style de l'application
│           ├── js/                     # Scripts d'interaction côté client
│           └── WEB-INF/
│               ├── jspf/               # Fragments réutilisables (header, sidebar, messages)
│               ├── views/              # Pages JSP organisées par module + pages d'erreur (403, 404, 500, 503)
│               └── web.xml             # Configuration des filtres, session et gestion des erreurs HTTP
├── AI_USAGE.md                         # Journal détaillé et transparent de l'utilisation de l'IA
├── pom.xml                             # Configuration Maven (Java 21, Jakarta EE 10, SQL Server JDBC)
└── README.md                           # Documentation principale du projet
```

### Modèle Relationnel (10 Tables)
* **Administration & Référentiel :** `UTILISATEUR`, `CLIENT`, `PRODUIT`
* **Cycle des Ventes :** `COMMANDE` $\leftrightarrow$ `LIGNE_COMMANDE`
* **Logistique :** `BON_LIVRAISON` $\leftrightarrow$ `LIGNE_BL` (relié à `LIGNE_COMMANDE`)
* **Finance & Trésorerie :** `FACTURE` $\leftrightarrow$ `LIGNE_FACTURE` (relié à `LIGNE_BL` avec contrainte `UNIQUE`) $\leftrightarrow$ `REGLEMENT`

---

## 5. Installation et Déploiement Local

### 5.1 Prérequis
* **JDK 21** (ou supérieur)
* **Apache Maven 3.9+**
* **Apache Tomcat 10.1+** (compatible `jakarta.servlet.*`)
* **Microsoft SQL Server** (avec protocole TCP/IP activé sur le port `1433`)

### 5.2 Configuration de la Base de Données
1. Ouvrez **SQL Server Management Studio (SSMS)** et créez la base de données `GestionCommerciale`.
2. Exécutez dans l'ordre les scripts situés dans le dossier `database/` :
   * `01_schema.sql` (structure des 10 tables, clés étrangères, contraintes `CHECK` et séquences).
   * `02_seed_data.sql` (insertion des comptes utilisateurs initiaux et données de base).
   * `03_permissions.sql` (création du compte applicatif `gc_app` avec uniquement les droits `SELECT`, `INSERT`, `UPDATE`, `DELETE` — sans rôle `sysadmin` ni `db_owner`).

### 5.3 Variables d'Environnement Système
Pour garantir qu'aucun identifiant sensible ne soit stocké dans le code source ou sur GitHub, `DatabaseConnection.java` lit la configuration depuis les variables d'environnement du système :

| Variable | Exemple de valeur | Description |
| :--- | :--- | :--- |
| `DB_URL` | `jdbc:sqlserver://127.0.0.1:1433;databaseName=GestionCommerciale;encrypt=true;trustServerCertificate=true;` | Chaîne de connexion JDBC SQL Server |
| `DB_USER` | `gc_app` | Identifiant du compte SQL dédié à l'application |
| `DB_PASSWORD` | `VotreMotDePasseSecurise` | Mot de passe du compte SQL |

> **Note :** Après la définition de ces variables sous Windows/Linux, redémarrez complètement votre IDE et le serveur **Apache Tomcat** afin que le processus JVM charge les nouvelles valeurs.

### 5.4 Compilation et Lancement
1. **Compiler et générer l'archive WAR avec Maven :**
   ```bash
   mvn clean package
   ```
   L'archive est générée dans `target/GestionCommerciale.war`.
2. **Déployer sur Apache Tomcat 10.1 :**
   * Copiez `target/GestionCommerciale.war` dans le répertoire `webapps/` de Tomcat (ou lancez directement depuis NetBeans / IntelliJ IDEA).
3. **Accéder à l'application :**
   ```text
   http://localhost:8080/GestionCommerciale/
   ```

---

## 6. Sécurité et Bonnes Pratiques Implémentées

* **Protection des mots de passe :** Aucun mot de passe en clair en base ; utilisation de PBKDF2-HMAC-SHA256 avec sel aléatoire (`Salt`) unique par utilisateur.
* **Prévention des injections SQL :** 100 % des requêtes passent par `PreparedStatement` avec typage strict des paramètres.
* **Protection CSRF & XSS :** Vérification d'un jeton de session unique sur toutes les requêtes `POST` (`CsrfFilter`) et échappement systématique des sorties dans les vues JSP (`<c:out>` / JSTL).
* **Gestion rigoureuse des ressources :** Fermeture systématique des objets `Connection`, `PreparedStatement` et `ResultSet` via des blocs `try-with-resources`.
* **Principe du moindre privilège :** L'application ne se connecte jamais avec le compte `sa`, mais via un utilisateur SQL restreint aux seules tables du schéma `dbo`.

---

## 7. Scénarios de Validation Fonctionnelle

L'application a été intégralement testée sur l'ensemble des 8 scénarios critiques du cycle commercial :

1. **Référentiel :** Création, modification et recherche de clients et de produits.
2. **Commandes :** Création d'une commande multi-lignes avec calcul exact HT, TVA et TTC.
3. **Livraison partielle :** Validation de la commande et création d'un premier BL partiel $\rightarrow$ passage au statut `PARTIELLEMENT_LIVREE` et décrémentation exacte du stock.
4. **Livraison du solde :** Émission d'un second BL pour le reliquat $\rightarrow$ statut `LIVREE` ; rejet bloquant de toute quantité supérieure au reste à livrer.
5. **Facturation & Anti-doublon :** Génération d'une facture (`NON_REGLEE`) à partir des quantités livrées et blocage strict de toute tentative de double facturation d'un même BL.
6. **Règlement partiel :** Encaissement inférieur au montant TTC $\rightarrow$ passage au statut `PARTIELLEMENT_REGLEE` et mise à jour du reste à payer.
7. **Règlement total :** Paiement du reliquat $\rightarrow$ reste à payer à `0.000 DT` et statut `REGLEE`.
8. **Résilience & Sécurité :** Rejet propre (`HTTP 403`, messages métier explicites et `rollback` transactionnel) face aux accès non autorisés par URL, montants négatifs, livraisons supérieures au stock ou paiements excédant le solde.

---

## 8. Aperçu de l'Interface (Captures d'écran)

> *Espace réservé pour votre portfolio GitHub — Ajoutez vos captures d'écran dans un dossier `docs/screenshots/` après la soutenance :*
> * `docs/screenshots/login.png` — Écran d'authentification sécurisé
> * `docs/screenshots/dashboard.png` — Tableau de bord et indicateurs KPI en temps réel
> * `docs/screenshots/commande_detail.png` — Cycle complet : Commande, Bons de livraison et Facturation
> * `docs/screenshots/reglement.png` — Suivi des règlements partiels et du reste à payer

---

## 9. Documentation Complémentaire & Auteurs

* **`docs/CONTRAT_COMMUN.md` :** Spécifications techniques d'intégration entre les modules (schéma SQL, signatures DAO/Service, conventions HTTP et statuts).
* **`AI_USAGE.md` :** Documentation transparente de l'assistance par intelligence artificielle durant le cycle de développement.

**Équipe de réalisation (Binôme — ISG Tunis) :**
* **Étudiant 1 :** Socle technique JEE/JDBC, Sécurité & Filtres, Gestion des Utilisateurs, Clients, Produits et Commandes.
* **Étudiant 2 :** Gestion des Bons de Livraison, Facturation, Règlements, Tableau de Bord et Intégration transactionnelle.