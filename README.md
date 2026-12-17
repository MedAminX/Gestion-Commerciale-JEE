<div align="center">

# GestionCommerciale — Application Web de Gestion des Ventes (Jakarta EE)

**Plateforme complète de gestion du cycle commercial : de la commande client jusqu'au règlement comptable.**  
Développée avec **Java 21, Jakarta EE 10 (Servlet 6.0 / JSP 3.1), JDBC pur et Microsoft SQL Server** — *sans framework ORM ni Spring*, afin de démontrer une maîtrise rigoureuse de l'architecture MVC en couches, des transactions SQL et de la sécurité web.

![Java](https://img.shields.io/badge/Java-21%20LTS-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)
![Jakarta EE](https://img.shields.io/badge/Jakarta_EE-10_(Servlet_6.0_%7C_JSP_3.1)-FDB913?style=for-the-badge&logo=eclipseide&logoColor=black)
![Apache Tomcat](https://img.shields.io/badge/Apache_Tomcat-10.1-F8DC75?style=for-the-badge&logo=apachetomcat&logoColor=black)
![SQL Server](https://img.shields.io/badge/SQL_Server-JDBC_13.6.2-CC2927?style=for-the-badge&logo=microsoftsqlserver&logoColor=white)
![Maven](https://img.shields.io/badge/Maven-Wrapper-C71A36?style=for-the-badge&logo=apachemaven&logoColor=white)
![Architecture](https://img.shields.io/badge/Architecture-MVC_en_couches-1E3A8A?style=for-the-badge)

*Projet de fin de semestre — 3ème année Licence Business Information Systems • ISG Tunis (Université de Tunis)*

[Fonctionnalités](#-fonctionnalités-et-contrôle-daccès-rbac) •
[Architecture](#-architecture-logicielle) •
[Base de données](#-modèle-de-données-et-intégrité) •
[Installation](#-installation-et-démarrage-rapide) •
[Tests](#-tests-et-scénarios-validés)

</div>

---

## À propos du projet

Cette application web permet à une entreprise de piloter l'intégralité de son **cycle de vente B2B/B2C** avec une traçabilité stricte de bout en bout, la gestion des livraisons et paiements partiels, la prévention de la double facturation et le contrôle d'accès par rôle (RBAC).

```mermaid
flowchart LR
    A["Client"] --> B["Commande<br/>(BROUILLON)"]
    B --> C["Validation<br/>(VALIDEE)"]
    C --> D["Bon de livraison<br/>(Total / Partiel)"]
    D --> E["Facture<br/>(HT / TVA / TTC)"]
    E --> F["Règlement<br/>(Total / Partiel)"]
    D -. "Décrémente le stock<br/>(Transaction JDBC)" .-> G[("SQL Server")]
    E -. "Contrainte UNIQUE<br/>anti-double facturation" .-> G
    F -. "Mise à jour auto<br/>du statut facture" .-> G
```

### Points forts techniques (Architecture & Ingénierie)
- **Architecture pure JEE (MVC en couches)** : aucune dépendance Spring Boot, Hibernate ou JPA ; séparation stricte `Filtres → Servlets → Services → DAO → SQL Server` et vues `JSP` protégées dans `WEB-INF/views/`.
- **Intégrité transactionnelle & Concurrence** : gestion explicite des transactions JDBC (`setAutoCommit(false)`, `commit()`, `rollback()`) et verrous pessimistes SQL Server **`WITH (UPDLOCK, HOLDLOCK)`** (dans `CommandeDAO`, `FactureDAO` et `ReglementDAO`) empêchant les livraisons excessives, la double facturation et les dépassements de paiement lors d'accès simultanés.
- **Précision financière** : tous les calculs `HT`, `TVA` et `TTC` reposent sur `BigDecimal` (et `DECIMAL(18,3)` côté SQL Server, arrondi `HALF_UP` à 3 décimales via `MoneyUtils`), adaptés au dinar tunisien (`DT`).
- **Sécurité multicouche** : chaîne de 4 filtres (`EncodingFilter`, `AuthenticationFilter`, `AuthorizationFilter`, `CsrfFilter`), hachage **`PBKDF2WithHmacSHA256`** avec sel aléatoire de 16 octets (`SecureRandom` dans `PasswordUtils`), protection contre la **fixation de session** (`request.changeSessionId()` dans `LoginServlet`), jetons **CSRF** sur chaque `POST`, requêtes `PreparedStatement` systématiques et fermeture des ressources via `try-with-resources`.

---

## Fonctionnalités et contrôle d'accès (RBAC)

Chaque utilisateur s'authentifie et accède uniquement aux modules correspondant à son rôle (contrôle appliqué **côté serveur** par `AuthorizationFilter` et dans les Servlets) :

| Module | URL | Fonctionnalités clés | Rôles / Accès |
| :--- | :--- | :--- | :--- |
| **Authentification** | `/login`, `/logout` | Connexion sécurisée, `changeSessionId()` anti-fixation de session, déconnexion (`invalidate()`) | Tous les utilisateurs actifs |
| **Tableau de bord** | `/dashboard` | KPIs commerciaux et financiers en temps réel (commandes, ventes, factures impayées, encaissements, stock faible) | `ADMINISTRATEUR` |
| **Utilisateurs** | `/utilisateurs` | Création, modification, activation/désactivation logique et gestion des rôles | `ADMINISTRATEUR` |
| **Clients** | `/clients` | CRUD clients, recherche multicritère, désactivation sans perte d'historique | `ADMINISTRATEUR`, `COMMERCIAL` |
| **Produits & Stock** | `/produits` | Catalogue (référence, désignation, prix HT, TVA, stock), suivi des disponibilités | Selon matrice RBAC (`docs/CONTRAT_COMMUN.md`) |
| **Commandes** | `/commandes` | Saisie multi-lignes dynamique (`commande-form.js`), calcul auto `HT / TVA / TTC`, validation et annulation | `ADMINISTRATEUR`, `COMMERCIAL` |
| **Bons de livraison** | `/livraisons` | Livraisons **totales ou partielles**, calcul du reste à livrer, décrémentation atomique du stock et mise à jour du statut commande | `ADMINISTRATEUR`, `MAGASINIER` |
| **Factures** | `/factures` | Génération unique depuis un BL validé, numérotation séquentielle (`SEQ_FACTURE`), prévention de la double facturation | `ADMINISTRATEUR`, `COMPTABLE` |
| **Règlements** | `/reglements` | Paiements **totaux ou partiels** (`ESPECES`, `CHEQUE`, `VIREMENT`, `AUTRE`), calcul du reste à payer, mise à jour auto du statut facture | `ADMINISTRATEUR`, `COMPTABLE` |

> La matrice détaillée des permissions par action (`GET`/`POST`) est documentée dans [`docs/CONTRAT_COMMUN.md`](docs/CONTRAT_COMMUN.md).

---

## Architecture logicielle

```mermaid
flowchart TB
    Browser["Navigateur Web<br/>(HTML5 / CSS3 / JS)"] --> F1["EncodingFilter (UTF-8)"]
    F1 --> F2["AuthenticationFilter (Session)"]
    F2 --> F3["AuthorizationFilter (RBAC)"]
    F3 --> F4["CsrfFilter (Token POST)"]
    F4 --> C["Couche Contrôleur<br/>(HttpServlets)"]
    C --> S["Couche Service<br/>(Règles métier & Transactions JDBC)"]
    S --> D["Couche DAO<br/>(PreparedStatement & UPDLOCK/HOLDLOCK)"]
    D --> DB[("Microsoft SQL Server")]
    C -- "RequestDispatcher.forward() / PRG" --> V["Couche Vue<br/>(JSP / JSPF dans WEB-INF/views)"]
    V --> Browser
```

### Principes respectés
- **Zéro SQL et zéro logique métier critique dans les JSP** : toutes les vues se trouvent sous `WEB-INF/views/` afin d'empêcher tout accès direct par URL.
- **Exceptions typées** : séparation claire entre erreurs métier (`BusinessException`) et erreurs techniques (`DataAccessException`), avec pages d'erreur HTTP dédiées (`400`, `403`, `404`, `405`, `409`, `500`, `503`).
- **États typés par énumérations** :
  - `StatutCommande` : `BROUILLON` → `VALIDEE` → `PARTIELLEMENT_LIVREE` → `LIVREE` (ou `ANNULEE`)
  - `StatutBL` : `BROUILLON` → `VALIDEE` (ou `ANNULEE`)
  - `StatutFacture` : `NON_REGLEE` → `PARTIELLEMENT_REGLEE` → `REGLEE`
  - `ModeReglement` : `ESPECES`, `CHEQUE`, `VIREMENT`, `AUTRE`

---

## Stack technique

| Couche | Technologies & Versions exactes (`pom.xml`) |
| :--- | :--- |
| **Langage & Build** | Java **21 LTS** (`maven.compiler.release=21`), Maven Wrapper (`mvnw` / `mvnw.cmd`), `maven-compiler-plugin 3.13.0`, `maven-war-plugin 3.4.0`, packaging `WAR` (`GestionCommerciale.war`) |
| **Serveur Web / Conteneur** | **Apache Tomcat 10.1** (API `jakarta.servlet.*`) |
| **Spécifications JEE** | `jakarta.servlet-api 6.0.0` (`provided`), `jakarta.servlet.jsp-api 3.1.0` (`provided`) |
| **Accès aux données** | JDBC pur — `com.microsoft.sqlserver:mssql-jdbc:13.6.2.jre11` (`PreparedStatement`, `ResultSet`, `try-with-resources`) |
| **Base de données** | **Microsoft SQL Server** (`01_schema.sql`, séquences SQL, contraintes d'intégrité et verrous `UPDLOCK, HOLDLOCK`) |
| **Front-end** | HTML5, CSS3 modulaire (`app.css`, `login.css`, `errors.css`), JavaScript natif (`commande-form.js`, `login.js`) |
| **Sécurité** | Filtres Jakarta Servlet, **`PBKDF2WithHmacSHA256`** + sel `SecureRandom` (16 octets), `changeSessionId()`, jeton CSRF |

---

## Modèle de données et intégrité

La base de données repose sur **10 tables relationnelles** structurées selon le principe **Entête / Lignes** (voir [`docs/GestionCommerciale_ModeleRelationnel.mmd`](docs/GestionCommerciale_ModeleRelationnel.mmd)) :

```text
UTILISATEUR ──┐
CLIENT ───────┼──► COMMANDE ──► LIGNE_COMMANDE ──► LIGNE_BL ──► LIGNE_FACTURE ──► FACTURE ──► REGLEMENT
PRODUIT ──────┘        │                               ▲
                       └────► BON_LIVRAISON ───────────┘
```

### Garanties clés au niveau SQL Server
- **Traçabilité au niveau des lignes** : chaque `LIGNE_BL` référence une `LIGNE_COMMANDE` (calcul exact du *reste à livrer*) et chaque `LIGNE_FACTURE` référence une `LIGNE_BL`.
- **Prévention absolue de la double facturation** : contrainte **`UNIQUE`** sur `LIGNE_FACTURE.id_ligne_bl`.
- **Historisation des prix et TVA** : `prix_unitaire_ht` et `taux_tva` sont figés dans `LIGNE_COMMANDE` et `LIGNE_FACTURE`.
- **Protection de l'historique commercial** : clés étrangères en `ON DELETE NO ACTION` et désactivation logique des référentiels (`UTILISATEUR`, `CLIENT`, `PRODUIT`).
- **Verrous pessimistes** : `WITH (UPDLOCK, HOLDLOCK)` dans `CommandeDAO`, `FactureDAO` et `ReglementDAO` pour sécuriser les opérations concurrentes.

---

## Structure du projet

```text
GestionCommerciale/
├── docs/
│   ├── CONTRAT_COMMUN.md                        # Conventions, API, statuts et règles métier
│   └── GestionCommerciale_ModeleRelationnel.mmd # Diagramme relationnel (Mermaid)
├── sql/
│   ├── 01_schema.sql                            # Création des 10 tables, contraintes et séquences
│   ├── 02_seed.sql                              # Modèle de données initiales (sans mots de passe)
│   ├── 03_permissions.sql                       # Droits SQL du compte applicatif gc_app
│   ├── 04_verify_consistency.sql                # Requêtes d'audit de cohérence métier
│   └── SeedPasswordGenerator.java               # Générateur local de mots de passe hachés (PBKDF2)
├── src/
│   ├── main/
│   │   ├── java/tn/isg/gestioncommerciale/
│   │   │   ├── controller/                      # 10 HttpServlets (Auth, Dashboard, CRUD, Workflow)
│   │   │   ├── dao/                             # 8 classes DAO (JDBC / PreparedStatement)
│   │   │   ├── filter/                          # Encoding, Authentication, Authorization, Csrf
│   │   │   ├── model/                           # JavaBeans & Enums (Role, Statuts, ModeReglement)
│   │   │   ├── service/                         # Logique métier, transactions & exceptions
│   │   │   └── util/                            # DatabaseConnection, MoneyUtils, PasswordUtils, WebUtils
│   │   └── webapp/
│   │       ├── css/                             # app.css, login.css, errors.css
│   │       ├── js/                              # commande-form.js, login.js
│   │       ├── META-INF/context.xml
│   │       └── WEB-INF/
│   │           ├── web.xml
│   │           └── views/                       # auth, clients, commandes, livraisons, factures,
│   │                                            # reglements, produits, utilisateurs, dashboard, common, errors
│   └── test/java/tn/isg/gestioncommerciale/     # Tests DAO, Services, Modèles et Authentification
├── AI_USAGE.md                                  # Transparence sur l'utilisation de l'IA
├── mvnw / mvnw.cmd                              # Maven Wrapper
└── pom.xml                                      # Configuration Maven (Java 21, WAR)
```

---

## Installation et démarrage rapide

### Prérequis
- **JDK 21**
- **Apache Tomcat 10.1** (obligatoire pour `jakarta.servlet.*`)
- **Microsoft SQL Server** (avec authentification mixte **SQL Server & Windows** et protocole **TCP/IP** activés)
- **Git** *(Maven est optionnel grâce à `mvnw` / `mvnw.cmd`)*

### 1. Cloner le dépôt
```powershell
git clone https://github.com/MedAminX/Gestion-Commerciale-JEE.git
cd Gestion-Commerciale-JEE
```

### 2. Initialiser la base de données SQL Server
1. Créez la base de données `GestionCommerciale` dans **SSMS**.
2. Exécutez [`sql/01_schema.sql`](sql/01_schema.sql) sur cette base.
3. Générez les comptes initiaux avec vos propres mots de passe hachés :
   ```powershell
   cd sql
   java SeedPasswordGenerator.java 02_seed.sql 02_seed_local.sql
   cd ..
   ```
   Puis exécutez le fichier généré `sql/02_seed_local.sql` dans SSMS.
4. Créez le login applicatif `gc_app` sur le serveur (`master`), puis exécutez [`sql/03_permissions.sql`](sql/03_permissions.sql) sur `GestionCommerciale`.

### 3. Configurer les variables d'environnement
```powershell
DB_URL="jdbc:sqlserver://localhost;instanceName=SQLEXPRESS;databaseName=GestionCommerciale;encrypt=true;trustServerCertificate=true;"
DB_USER="gc_app"
DB_PASSWORD="VOTRE_MOT_DE_PASSE_SQL"
```
> *Redémarrez complètement votre IDE et Tomcat après modification des variables d'environnement.*

### 4. Compiler et déployer
```powershell
.\mvnw.cmd clean package
```
L'archive générée est **`target/GestionCommerciale.war`**. Déployez-la sur **Apache Tomcat 10.1**, puis accédez à :
```text
http://localhost:8080/GestionCommerciale/
```

---

## Tests et scénarios validés

Les tests couvrent les couches DAO, Service, Modèle et Authentification (`src/test/java/tn/isg/gestioncommerciale/`), complétés par [`sql/04_verify_consistency.sql`](sql/04_verify_consistency.sql).

| ID | Scénario | Résultat attendu |
| :--- | :--- | :--- |
| **T01** | Livraison partielle | Qté livrée enregistrée, reste à livrer calculé, stock diminué, commande en `PARTIELLEMENT_LIVREE` |
| **T02** | Livraison du solde | Reste à livrer = `0`, commande automatiquement passée en `LIVREE` |
| **T03** | Livraison excessive | Opération refusée, aucune modification du stock ni des documents |
| **T04** | Facturation d'un BL validé | Calculs exacts `HT / TVA / TTC`, numéro unique généré, statut `NON_REGLEE` |
| **T05** | Double facturation | Opération refusée (contrôle métier + contrainte SQL `UNIQUE` + verrou `UPDLOCK, HOLDLOCK`) |
| **T06** | Règlement partiel | Reste à payer mis à jour, facture passée en `PARTIELLEMENT_REGLEE` |
| **T07** | Règlement du solde | Reste à payer = `0.000 DT`, facture passée en `REGLEE` |
| **T08** | Opérations interdites | Refus propre (`HTTP 403`, messages métier explicites, `rollback` JDBC) |

<!--
## Aperçu de l'interface
Ajoutez vos captures d'écran dans un dossier `docs/screenshots/` puis décommentez :
| Connexion | Tableau de bord | Gestion des livraisons / factures |
| :---: | :---: | :---: |
| ![Login](docs/screenshots/login.png) | ![Dashboard](docs/screenshots/dashboard.png) | ![Factures](docs/screenshots/factures.png) |
-->

---

## Documentation complémentaire & Équipe

- [`docs/CONTRAT_COMMUN.md`](docs/CONTRAT_COMMUN.md) — Spécifications techniques partagées, conventions de nommage, règles de calcul et matrice RBAC.
- [`docs/GestionCommerciale_ModeleRelationnel.mmd`](docs/GestionCommerciale_ModeleRelationnel.mmd) — Schéma relationnel complet (Mermaid).
- [`AI_USAGE.md`](AI_USAGE.md) — Journal de transparence documentant l'usage des outils d'IA.

**Équipe de réalisation (Binôme — 3ème année Licence Business Information Systems, ISG Tunis) :**
- **Étudiant 1 :** Socle technique JEE/JDBC, Sécurité & Filtres, Gestion des Utilisateurs, Clients, Produits et Commandes.
- **Étudiant 2 :** Gestion des Bons de Livraison, Facturation, Règlements, Tableau de Bord et Intégration transactionnelle.

---

<div align="center">
  <sub>Projet académique • Institut Supérieur de Gestion de Tunis (ISG Tunis)</sub>
</div>