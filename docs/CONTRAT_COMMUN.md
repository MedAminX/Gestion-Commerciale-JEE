# CONTRAT TECHNIQUE COMMUN — GestionCommerciale

**Version :** 1.0 — version finale validée en binôme
**Date :** 4 décembre 2026  
**Projet :** application commerciale de gestion des ventes, développement JEE  
**Étudiant 1 :** Noumi Raed  
**Étudiant 2 :** Ghrairi Med Amin

Ce document est une référence de conception et d'intégration, pas un contrat juridique ni une preuve de réalisation. Les conventions des étapes 2.1 à 2.7 sont consolidées ici. Les dix conventions de l'étape 2.7 ont été cochées par l'étudiant 1 ; l'accord de l'étudiant 2 reste à obtenir. Les propositions nouvelles ou les points à confirmer sont indiqués en section 12. Aucune table commerciale ni méthode métier n'est déclarée testée à ce stade.

## 1. Références, périmètre et livrables

- Sujet `Projet_JEE_Application_Commerciale.pdf`, p. 1–5, sections 1–12 : fonctionnalités, acteurs, règles minimales, technologies, schéma indicatif, tests et déclaration IA.
- Conception commune : diagramme de cas d'utilisation (étape 2.1), `docs/GestionCommerciale_ModeleRelationnel.mmd` (versions 0.1), exports graphiques associés.
- Ce document précise nos choix techniques au-delà des exigences du sujet. En cas de changement, mettre à jour les diagrammes, le dictionnaire SQL, les scripts, les signatures et les tests ensemble.

Périmètre : comptes et droits, clients professionnels et particuliers, catalogue et stock, commandes multilignes, livraisons partielles, factures des livraisons, paiements multiples, recherches, historique et tableau de bord. Traçabilité complète de la commande jusqu'aux paiements. Pour la première version, pas de réservation de stock, retours ou avoirs ; aucune suppression libre des documents émis. Toute extension est discutée ensemble.

Le sujet impose Java/JEE, Servlets, JSP, JavaBeans, JDBC avec SQL Server, HTML/CSS et Tomcat. Ne pas utiliser Spring Boot, Hibernate, JPA ou un framework remplaçant les notions évaluées. Chaque étudiant doit participer à la conception, au développement, aux tests et comprendre l'ensemble de l'application.

## 2. Responsabilités et livrables

| Domaine | Responsable principal | Interfaces / livrables |
|---|---|---|
| Analyse, UML, schéma SQL, règles, intégration | Les deux | Diagrammes, contrat, scripts partagés, tests |
| Socle Maven, Tomcat, JDBC | Étudiant 1 | `pom.xml`, `DatabaseConnection`, configuration locale |
| Authentification, comptes et droits | Étudiant 1 | `Utilisateur`, `Role`, `SessionUser`, AuthService, DAO, filtres, login/logout |
| Clients | Étudiant 1 | Client, DAO, service, Servlet, JSP et historique client |
| Produits | Étudiant 1 | Produit, DAO, service, Servlet, JSP et opérations de stock communes |
| Commandes et lignes | Étudiant 1 | Commande, LigneCommande, StatutCommande, DAO, service, Servlet, JSP ; recherche et validation |
| Calculs monétaires | Étudiant 1, validation commune | `MoneyUtils` réutilisée dans les deux parties |
| Livraisons et stock | Étudiant 2 | BonLivraison, LigneBL, StatutBL, DAO/service/Servlet/JSP ; diminution du stock et statut commande |
| Factures et lignes | Étudiant 2 | Facture, LigneFacture, StatutFacture, DAO/service/Servlet/JSP ; recherche et absence de double facturation |
| Paiements et suivi | Étudiant 2 | Reglement, ModeReglement, DAO/service/Servlet/JSP ; solde et statut facture |
| Tableau de bord | Étudiant 2 | DashboardService, Servlet et JSP ; indicateurs communs |
| Vérification et soutenance | Les deux | Scénarios §11, revue réciproque du code, explication de bout en bout |

L'étudiant 2 réutilise `CommandeDAO`, `ProduitDAO`, `ClientDAO`, les classes métier communes et `MoneyUtils`. L'étudiant 1 réutilise les consultations des DAO/services de l'étudiant 2 pour l'historique. Ne pas dupliquer une classe commune ni modifier sa signature unilatéralement.

## 3. Environnement et organisation du dépôt

| Élément | Convention |
|---|---|
| Projet / artifactId | GestionCommerciale |
| groupId | tn.isg |
| Version Maven | 1.0-SNAPSHOT |
| Packaging / finalName | WAR / GestionCommerciale |
| Java | JDK 21 (release 21) |
| Serveur | Tomcat 10.1 ; Jakarta Servlet 6.0, JSP 3.1 |
| Accès SQL | Microsoft SQL Server Express ; JDBC Microsoft 13.6.2.jre11 dans le POM existant |
| Encodage | UTF-8 |
| Contexte local | http://localhost:8080/GestionCommerciale |
| Package racine | tn.isg.gestioncommerciale |

Le socle a été préparé et testé par l'étudiant 1 sur son poste (connexion à `GestionCommercialeTest`, Servlet et JSP temporaires). Chaque étudiant configure son propre environnement et vérifie qu'il fonctionne ; la base de test n'est pas la future base commerciale. Ne pas recopier les chemins absolus ou secrets du poste de l'autre.

```text
GestionCommerciale/
  pom.xml
  README.md
  AI_USAGE.md
  docs/
    CONTRAT_COMMUN.md
    GestionCommerciale_ModeleRelationnel.mmd
    (exports PNG, SVG et PDF)
  sql/                         # à créer à l'étape 4
    01_schema.sql
    02_seed.sql
  src/main/java/tn/isg/gestioncommerciale/
    model/
    dao/
    service/
    controller/
    filter/
    util/
  src/main/webapp/
    css/
    js/
    WEB-INF/
      web.xml
      views/
        auth/ utilisateurs/ clients/ produits/ commandes/
        livraisons/ factures/ reglements/ common/ dashboard 
  src/test/                    # à compléter lors des tests
```

`DatabaseConnection.getConnection()` lit `DB_URL`, `DB_USER`, `DB_PASSWORD`. Les paramètres sont locaux, jamais publiés dans le code, les scripts, le README, le contrat ou le dépôt. Les comptes applicatifs ne sont ni `sysadmin` ni `db_owner` ; leur donner seulement les permissions nécessaires. La création du schéma se fait avec un compte d'administration distinct. Le certificat de confiance non vérifié n'est acceptable que pour le test local ; hors test, utiliser un certificat vérifié et HTTPS pour l'application.

Proposition pour l'étape 4 : nom de base `GestionCommerciale` et même version de schéma sur les deux postes. Un seul script de création commun ; jeu de données fictives reproductible ; aucun mot de passe en clair dans le seed. Le premier compte administrateur est initialisé avec une empreinte générée localement et un secret communiqué de manière sûre, pas avec un mot de passe universel codé en dur.

## 4. Architecture MVC et conventions de nommage

Flux : navigateur → filtres → Servlet → service → DAO → JDBC → SQL Server. Le DAO construit les objets du modèle ; le contrôleur transmet les données à une JSP sous `WEB-INF/views` et la JSP produit le HTML. Après un POST réussi, redirection vers un GET (Post/Redirect/Get).

| Package | Rôle |
|---|---|
| model | Dix JavaBeans métier, cinq énumérations et objet `SessionUser` sans secret |
| dao | SQL paramétré, mapping ResultSet, aucune navigation HTTP |
| service | Validation, autorisations, calculs, transactions et coordination des DAO |
| controller | Paramètres HTTP, appels aux services, attributs et navigation |
| filter | Encodage, authentification et autorisation ; vérification CSRF des POST |
| util | DatabaseConnection, PasswordUtils, MoneyUtils |

Les JavaBeans ont un constructeur public sans paramètre et des accesseurs cohérents. Les associations UML se traduisent en références objet (`Commande.client`, `Commande.utilisateur`, `Commande.lignes`, etc.) ; ne pas ajouter de champs FK concurrents sans convention. Les calculs simples des beans délèguent à MoneyUtils. Utiliser les directives JSP, EL, objets implicites et actions JavaBeans appropriées ; aucun SQL ni traitement métier dans les JSP. Échapper les données affichées et valider côté serveur les entrées.

| Élément | Convention | Exemple |
|---|---|---|
| Classes / enums | PascalCase, noms métier français | CommandeService, StatutCommande |
| Attributs métier | camelCase, français | prixUnitaireHt |
| Méthodes / variables techniques / commentaires | anglais, camelCase pour méthodes et variables | validateOrder, orderId |
| Accesseurs JavaBeans | get/set/is + nom de propriété | getPrixUnitaireHt, isActif |
| Constantes / valeurs enum | UPPER_SNAKE_CASE | MONEY_SCALE, VALIDEE |
| Packages | minuscules | model, dao |
| SQL | tables en majuscules, colonnes snake_case | LIGNE_COMMANDE, prix_unitaire_ht |
| Contraintes / index | PK_, FK_, UQ_, CK_, DF_, IX_ | FK_COMMANDE_CLIENT |
| URL | français, minuscules, pluriel pour modules | /commandes |

Énumérations communes (valeurs exactes, identiques en Java et SQL ; `name()` / `valueOf()`):

| Type | Valeurs |
|---|---|
| Role | ADMINISTRATEUR, COMMERCIAL, MAGASINIER, COMPTABLE |
| StatutCommande | BROUILLON, VALIDEE, PARTIELLEMENT_LIVREE, LIVREE, ANNULEE |
| StatutBL | BROUILLON, VALIDEE, ANNULEE |
| StatutFacture | NON_REGLEE, PARTIELLEMENT_REGLEE, REGLEE |
| ModeReglement | ESPECES, VIREMENT, CHEQUE, AUTRE |

## 5. Modèle relationnel : dictionnaire de données

10 tables, 61 colonnes, 10 PK, 10 FK. Les dix PK sont `INT IDENTITY(1,1) PRIMARY KEY`. Toutes les colonnes sont `NOT NULL` sauf celles signalées `NULL`. Toutes les FK sont obligatoires, avec `ON DELETE NO ACTION ON UPDATE NO ACTION`. Les longueurs, valeurs par défaut et contraintes sont les choix de l'étape 2.4.7. Par rapport au sujet indicatif, `password_hash` remplace `mot_de_passe` et `CLIENT.actif` est ajouté.

### Étudiant 1

| Table | Colonne | Type SQL | Contrainte complémentaire |
|---|---|---|---|
| UTILISATEUR | id_utilisateur | INT | PK IDENTITY |
| UTILISATEUR | nom | NVARCHAR(100) | |
| UTILISATEUR | prenom | NVARCHAR(100) | |
| UTILISATEUR | email | NVARCHAR(255) | UNIQUE |
| UTILISATEUR | password_hash | VARCHAR(255) | empreinte encodée |
| UTILISATEUR | role | VARCHAR(30) | CHECK valeurs Role |
| UTILISATEUR | actif | BIT | DEFAULT 1 |
| CLIENT | id_client | INT | PK IDENTITY |
| CLIENT | raison_sociale | NVARCHAR(150) | nom ou raison sociale |
| CLIENT | adresse | NVARCHAR(255) | |
| CLIENT | telephone | VARCHAR(25) | |
| CLIENT | email | NVARCHAR(255) | NULL |
| CLIENT | identifiant_fiscal | VARCHAR(50) | NULL |
| CLIENT | actif | BIT | DEFAULT 1 |
| PRODUIT | id_produit | INT | PK IDENTITY |
| PRODUIT | reference | VARCHAR(30) | UNIQUE |
| PRODUIT | designation | NVARCHAR(150) | |
| PRODUIT | prix_ht | DECIMAL(18,3) | CHECK >= 0 |
| PRODUIT | taux_tva | DECIMAL(5,2) | CHECK BETWEEN 0 AND 100 |
| PRODUIT | quantite_stock | INT | CHECK >= 0, DEFAULT 0 |
| PRODUIT | actif | BIT | DEFAULT 1 |
| COMMANDE | id_commande | INT | PK IDENTITY |
| COMMANDE | numero | VARCHAR(30) | UNIQUE |
| COMMANDE | date_commande | DATE | |
| COMMANDE | statut | VARCHAR(30) | CHECK StatutCommande, DEFAULT BROUILLON |
| COMMANDE | id_client | INT | FK CLIENT.id_client |
| COMMANDE | id_utilisateur | INT | FK UTILISATEUR.id_utilisateur |
| LIGNE_COMMANDE | id_ligne | INT | PK IDENTITY |
| LIGNE_COMMANDE | id_commande | INT | FK COMMANDE.id_commande |
| LIGNE_COMMANDE | id_produit | INT | FK PRODUIT.id_produit |
| LIGNE_COMMANDE | quantite | INT | CHECK > 0 |
| LIGNE_COMMANDE | prix_unitaire_ht | DECIMAL(18,3) | CHECK >= 0 |
| LIGNE_COMMANDE | taux_tva | DECIMAL(5,2) | CHECK BETWEEN 0 AND 100 |

### Étudiant 2

| Table | Colonne | Type SQL | Contrainte complémentaire |
|---|---|---|---|
| BON_LIVRAISON | id_bl | INT | PK IDENTITY |
| BON_LIVRAISON | numero | VARCHAR(30) | UNIQUE |
| BON_LIVRAISON | date_bl | DATE | |
| BON_LIVRAISON | statut | VARCHAR(30) | CHECK StatutBL, DEFAULT BROUILLON |
| BON_LIVRAISON | id_commande | INT | FK COMMANDE.id_commande |
| LIGNE_BL | id_ligne_bl | INT | PK IDENTITY |
| LIGNE_BL | id_bl | INT | FK BON_LIVRAISON.id_bl |
| LIGNE_BL | id_ligne_commande | INT | FK LIGNE_COMMANDE.id_ligne |
| LIGNE_BL | quantite_livree | INT | CHECK > 0 |
| FACTURE | id_facture | INT | PK IDENTITY |
| FACTURE | numero | VARCHAR(30) | UNIQUE |
| FACTURE | date_facture | DATE | |
| FACTURE | montant_ht | DECIMAL(18,3) | CHECK >= 0 |
| FACTURE | montant_tva | DECIMAL(18,3) | CHECK >= 0 |
| FACTURE | montant_ttc | DECIMAL(18,3) | CHECK >= 0 ; TTC = HT + TVA |
| FACTURE | statut | VARCHAR(30) | CHECK StatutFacture, DEFAULT NON_REGLEE |
| LIGNE_FACTURE | id_ligne_facture | INT | PK IDENTITY |
| LIGNE_FACTURE | id_facture | INT | FK FACTURE.id_facture |
| LIGNE_FACTURE | id_ligne_bl | INT | FK LIGNE_BL.id_ligne_bl, UNIQUE |
| LIGNE_FACTURE | quantite_facturee | INT | CHECK > 0 |
| LIGNE_FACTURE | prix_unitaire_ht | DECIMAL(18,3) | CHECK >= 0 |
| LIGNE_FACTURE | taux_tva | DECIMAL(5,2) | CHECK BETWEEN 0 AND 100 |
| REGLEMENT | id_reglement | INT | PK IDENTITY |
| REGLEMENT | date_reglement | DATE | |
| REGLEMENT | montant | DECIMAL(18,3) | CHECK > 0 |
| REGLEMENT | mode_reglement | VARCHAR(30) | CHECK ModeReglement |
| REGLEMENT | reference | VARCHAR(100) | NULL |
| REGLEMENT | id_facture | INT | FK FACTURE.id_facture |

Types Java : `int`, `String`, `BigDecimal`, `LocalDate`, `boolean`, enums. `NULL` pour champ facultatif absent ; chaînes obligatoires non vides après trim, email validé côté serveur, pas de troncature silencieuse. Les montants doivent respecter la précision SQL ; refuser les entrées monétaires à plus de 3 décimales et taux à plus de 2 décimales, ainsi que les dépassements de capacité des totaux.

### Cardinalités et traçabilité

| Parent (1) | Enfant | Enfants par parent |
|---|---|---|
| UTILISATEUR | COMMANDE | 0..* |
| CLIENT | COMMANDE | 0..* |
| COMMANDE | LIGNE_COMMANDE | 0..* (1 minimum à la validation) |
| PRODUIT | LIGNE_COMMANDE | 0..* |
| COMMANDE | BON_LIVRAISON | 0..* |
| BON_LIVRAISON | LIGNE_BL | 1..* |
| LIGNE_COMMANDE | LIGNE_BL | 0..* |
| FACTURE | LIGNE_FACTURE | 1..* |
| LIGNE_BL | LIGNE_FACTURE | 0..1 |
| FACTURE | REGLEMENT | 0..* |

Le BL contient au moins une ligne dès son enregistrement ; les FK seules ne garantissent pas ce minimum. Le lien facture–BL est indirect, via LIGNE_FACTURE → LIGNE_BL → BON_LIVRAISON. Le client est retrouvé via la commande. La facture doit couvrir toutes les lignes d'un seul BL validé. Le reste à facturer = quantités des BL validés qui ne sont pas encore facturées, par ligne de commande ; ne pas confondre avec le reste à livrer. Index sur les FK et les recherches fréquentes à définir lors du script SQL.

Ordre possible de création : UTILISATEUR, CLIENT, PRODUIT, COMMANDE, LIGNE_COMMANDE, BON_LIVRAISON, LIGNE_BL, FACTURE, LIGNE_FACTURE, REGLEMENT.

## 6. Règles métier communes (RG01–RG47)

| Code | Règle de conception |
|---|---|
| RG01 | Identifiant unique par utilisateur. |
| RG02 | Email utilisateur obligatoire et unique. |
| RG03 | Mot de passe stocké uniquement sous forme d'empreinte sécurisée avec sel. |
| RG04 | Un rôle par compte pour cette version. |
| RG05 | Compte inactif : accès refusé. |
| RG06 | Vérifier les autorisations côté serveur. |
| RG07 | Identifiant unique par client. |
| RG08 | Pas de nouvelle commande pour client inactif. |
| RG09 | Conserver son historique. |
| RG10 | Référence produit unique. |
| RG11 | Prix HT non négatif. |
| RG12 | TVA entre 0 et 100 %. |
| RG13 | Stock non négatif. |
| RG14 | Produit inactif : pas de nouvelle ligne de commande. |
| RG15 | Une commande correspond à un client. |
| RG16 | Conserver l'identité du créateur de la commande. |
| RG17 | Numéro de commande unique. |
| RG18 | Une ligne correspond à un produit. |
| RG19 | Quantité commandée entière et positive. |
| RG20 | Au moins une ligne cohérente avant validation. |
| RG21 | Conserver le prix et taux historiques par ligne. |
| RG22 | Calcul automatique HT, TVA et TTC. |
| RG23 | Modification libre limitée aux brouillons, sous contrôles. |
| RG24 | Pas de diminution ni réservation du stock à la validation de la commande. |
| RG25 | Livraison seulement pour commande VALIDEE ou PARTIELLEMENT_LIVREE. |
| RG26 | Plusieurs BL possibles par commande. |
| RG27 | Toute ligne livrée appartient à la commande du BL. |
| RG28 | Quantité livrée entière et positive. |
| RG29 | Total des livraisons validées <= quantité commandée, par ligne. |
| RG30 | Vérifier stock suffisant pour chaque produit (quantités cumulées). |
| RG31 | Diminuer le stock une seule fois à la validation effective du BL. |
| RG32 | Recalculer le statut commande selon les livraisons validées. |
| RG33 | Facture issue d'un BL validé. |
| RG34 | Numéro de facture unique. |
| RG35 | Une facture par BL complet. |
| RG36 | Une ligne BL facturée au plus une fois. |
| RG37 | Quantité facturée = quantité effectivement livrée. |
| RG38 | Prix et taux historiques issus des lignes de commande. |
| RG39 | Calcul des montants facture à partir de ses lignes. |
| RG40 | Facture émise : pas de modification/suppression libre. |
| RG41 | Chaque règlement correspond à une facture. |
| RG42 | Plusieurs règlements possibles. |
| RG43 | Montant du règlement strictement positif. |
| RG44 | Montant <= reste à payer, sans exception dans cette version. |
| RG45 | Solde calculé à partir des règlements validés. |
| RG46 | Mise à jour du statut facture dans la transaction de règlement. |
| RG47 | Mode de règlement dans ModeReglement. |

Précisions : le client et les produits sont contrôlés de nouveau lors de la validation d'un brouillon. Une désactivation ultérieure n'empêche pas de terminer les opérations déjà validées. L'identité du créateur n'est pas remplacée lors d'une modification. Dans cette version, tous les règlements enregistrés avec succès sont considérés validés : pas de statut de règlement ajouté. Les totaux de commande ne sont pas stockés ; ceux de facture sont calculés puis enregistrés lors de l'émission. Les documents validés et leurs lignes historiques ne sont plus librement modifiables. Les historiques doivent rester consultables.

### Transitions et annulation

| Document | Transitions autorisées / conditions |
|---|---|
| Commande | BROUILLON → VALIDEE si complète ; BROUILLON → ANNULEE ; VALIDEE → ANNULEE seulement sans BL validé (annuler aussi les BL brouillons dans la même transaction) |
| Commande (livraison) | VALIDEE → PARTIELLEMENT_LIVREE ou LIVREE ; PARTIELLEMENT_LIVREE → LIVREE ; aucune annulation directe après livraison validée |
| BL | BROUILLON → VALIDEE si cohérent, quantité et stock disponibles ; BROUILLON → ANNULEE ; pas de validation répétée ni d'annulation directe d'un BL validé |
| Facture | NON_REGLEE → PARTIELLEMENT_REGLEE ou REGLEE ; PARTIELLEMENT_REGLEE → REGLEE ; si TTC = 0, créer directement REGLEE |
| Règlement | Paiement enregistré définitivement après succès de la transaction ; pas de suppression libre |

Proposition de simplification : utiliser l'annulation plutôt que la suppression même pour les brouillons. Pas de procédure d'avoir ou retour dans cette première version. Ce périmètre ne remplace pas une véritable politique de régularisation commerciale.

### Calculs partagés

- Dinar tunisien, `BigDecimal`, montants `DECIMAL(18,3)`, taux `DECIMAL(5,2)` exprimé en pourcentage (19.00 = 19 %).
- HT ligne = quantité × prix unitaire HT ; TVA ligne = HT × taux / 100, arrondie à 3 décimales avec `RoundingMode.HALF_UP` ; TTC ligne = HT + TVA. Totaux = somme des lignes correspondantes. Ne pas utiliser double/float pour les montants.
- Chaque facture partielle est calculée sur ses propres lignes ; de petits écarts d'arrondi entre commande et ensemble des factures sont possibles, à expliquer. Le solde est fondé sur la facture émise.
- Reste à livrer = quantité commandée − somme des quantités des BL validés, par ligne. Reste à payer = TTC − somme des règlements enregistrés et validés ; si aucun, somme = 0.
- Statut facture : REGLEE si solde nul, sinon NON_REGLEE si total payé nul, sinon PARTIELLEMENT_REGLEE. La facture nulle ne reçoit pas de règlement nul.

## 7. Accès et session

Matrice proposée de l'étape 2.5 :

| Opération | ADMINISTRATEUR | COMMERCIAL | MAGASINIER | COMPTABLE |
|---|:---:|:---:|:---:|:---:|
| Gérer les comptes | X | | | |
| Gérer les clients | | X | | |
| Gérer le catalogue et le stock | | | X | |
| Consulter produits et commandes | X | X | X | X |
| Créer/modifier/valider/annuler commande | | X | | |
| Créer/valider/annuler BL brouillon | | | X | |
| Émettre facture et enregistrer paiement | | | | X |
| Tableau de bord | X | | | |

Compléments proposés pour les consultations : client et historique consultables par administrateur/commercial ; magasinier consulte les informations client nécessaires aux livraisons ; comptable consulte clients, BL et commandes nécessaires à la facturation. Administrateur et commercial peuvent consulter les documents en lecture seule pour le suivi ; comptable consulte factures/règlements ; magasinier consulte BL. À confirmer ensemble. Un administrateur ne reçoit pas automatiquement les droits d'écriture des autres rôles. Le cumul de rôles autorisé comme option par le sujet n'est pas implémenté dans ce modèle.

- `currentUser` : `SessionUser` (idUtilisateur, nom, prenom, email, role), sans mot de passe ni empreinte. Utiliser `actorId` issu uniquement de cette session, jamais du formulaire. Vérifier compte actif et rôle actuel côté serveur à chaque requête protégée et dans les opérations sensibles.
- `csrfToken` : String aléatoire cryptographiquement sûr, vérifié pour chaque POST (y compris connexion/déconnexion), renouvelé à l'authentification. `flashMessage` : String temporaire, consommée après une redirection.
- Login réussi : changer l'identifiant de session ; logout : invalider la session. Proposition : expiration après 30 minutes d'inactivité. Erreur de connexion générique, sans indiquer si l'adresse existe. Ne jamais journaliser les mots de passe ou empreintes. `PasswordUtils` : algorithme à confirmer avant l'authentification (proposition PBKDF2-HMAC-SHA256 avec sel aléatoire et coût documenté ; pas de SHA-256 seul).
- Filtres dans l'ordre : encodage UTF-8, authentification, autorisation (dont CSRF). Login et ressources statiques publiques ; racine redirigée vers login ou accueil autorisé. Non connecté : redirection login ; authentifié mais non autorisé : HTTP 403. Les contrôles s'appliquent aux actions, pas seulement à l'URL ou aux boutons.

## 8. Contrat des DAO et des services

Les déclarations ci-dessous sont des signatures de conception, pas des fichiers Java exécutables. Tous les DAO sont dans `dao`, méthodes publiques d'instance, `throws SQLException`. `c` représente `java.sql.Connection`, passé par le service ; aucun DAO ne ferme cette connexion ni ne fait commit/rollback. Chaque DAO ferme ses `PreparedStatement` et `ResultSet`. `findById` renvoie objet ou null ; `findAll` et recherches renvoient liste non nulle (vide si rien) ; `insert` retourne la PK générée ; `update`, `setActive`, `updateStatus`, `decreaseStock` retournent le nombre de lignes affectées (0 indique échec/conflit pour une mise à jour attendue). Un `SUM` sans ligne renvoie 0. Les recherches acceptent null pour un filtre facultatif.

### DAO étudiant 1

```java
// UtilisateurDAO
Utilisateur findById(Connection c, int userId)
Utilisateur findByEmail(Connection c, String email)
List<Utilisateur> findAll(Connection c)
int insert(Connection c, Utilisateur user)
int update(Connection c, Utilisateur user)
int setActive(Connection c, int userId, boolean active)

// ClientDAO
Client findById(Connection c, int clientId)
List<Client> findAll(Connection c)
List<Client> search(Connection c, String keyword)
int insert(Connection c, Client client)
int update(Connection c, Client client)
int setActive(Connection c, int clientId, boolean active)

// ProduitDAO
Produit findById(Connection c, int productId)
List<Produit> findAll(Connection c)
List<Produit> search(Connection c, String keyword)
int insert(Connection c, Produit product)
int update(Connection c, Produit product)
int setActive(Connection c, int productId, boolean active)
int decreaseStock(Connection c, int productId, int quantity)
int adjustStock(Connection c, int productId, int delta) // complément proposé

// CommandeDAO
Commande findById(Connection c, int orderId)
List<Commande> findAll(Connection c)
List<Commande> findByClientId(Connection c, int clientId)
List<Commande> findDeliverableOrders(Connection c)
List<Commande> search(Connection c, Integer clientId,
    LocalDate startDate, LocalDate endDate, StatutCommande status)
int insert(Connection c, Commande order)
int update(Connection c, Commande order)
int insertLine(Connection c, int orderId, LigneCommande line)
List<LigneCommande> findLinesByOrderId(Connection c, int orderId)
int updateStatus(Connection c, int orderId, StatutCommande status)
int deleteLinesByOrderId(Connection c, int orderId) // brouillon seulement, complément
```

`ProduitDAO.update` ne modifie pas le stock. `adjustStock` permet les ajustements autorisés du magasinier (proposition sans table de mouvements dans cette version) ; `decreaseStock` réservé à la validation livraison. Mise à jour conditionnelle du stock, refus de quantité négative, zéro ligne affectée = échec. `CommandeDAO.findDeliverableOrders` retourne uniquement les commandes validées ou partiellement livrées avec reste positif. `findById` des documents retourne un détail avec lignes et références utiles ; les listes peuvent rester des résumés sans charger toutes les lignes. `deleteLinesByOrderId` ne s'utilise que sous contrôle du service sur un brouillon verrouillé sans BL ; si les lignes inchangées sont recréées, leur prix historique est conservé. Les nouveaux produits/lignes reçoivent le prix du catalogue côté serveur.

### DAO étudiant 2

```java
// BonLivraisonDAO
BonLivraison findById(Connection c, int deliveryId)
List<BonLivraison> findAll(Connection c)
List<BonLivraison> findByOrderId(Connection c, int orderId)
List<LigneBL> findLinesByDeliveryId(Connection c, int deliveryId)
int calculateDeliveredQuantity(Connection c, int orderLineId)
int insert(Connection c, BonLivraison delivery)
int insertLine(Connection c, int deliveryId, LigneBL line)
int updateStatus(Connection c, int deliveryId, StatutBL status)

// FactureDAO
Facture findById(Connection c, int invoiceId)
List<Facture> findAll(Connection c)
List<Facture> findByClientId(Connection c, int clientId)
List<Facture> findByOrderId(Connection c, int orderId)
List<Facture> search(Connection c, String number,
    Integer clientId, StatutFacture status)
List<LigneFacture> findLinesByInvoiceId(Connection c, int invoiceId)
boolean isDeliveryInvoiced(Connection c, int deliveryId)
int insert(Connection c, Facture invoice)
int insertLine(Connection c, int invoiceId, LigneFacture line)
int updateStatus(Connection c, int invoiceId, StatutFacture status)

// ReglementDAO
Reglement findById(Connection c, int paymentId)
List<Reglement> findAll(Connection c)
List<Reglement> findByInvoiceId(Connection c, int invoiceId)
BigDecimal calculatePaidAmount(Connection c, int invoiceId)
int insert(Connection c, Reglement payment)
```

`calculateDeliveredQuantity` somme uniquement les BL VALIDEE. `isDeliveryInvoiced` détecte au moins une ligne déjà facturée (la présence d'une facture partielle incohérente doit bloquer une nouvelle émission). `findByClientId` et `findByOrderId` utilisent les relations via lignes, sans doublons. Les signatures détaillées non fixées à l'étape 2.7 sont des compléments proposés.

### Services étudiant 1

```java
// AuthService
SessionUser authenticate(String email, String password)

// UtilisateurService
List<Utilisateur> findAll(int actorId)
int createUser(Utilisateur user, String password, int actorId)
void changeRole(int userId, Role role, int actorId)
void disableUser(int userId, int actorId)

// ClientService
List<Client> findAll()
List<Client> search(String keyword)
Client findById(int clientId)
int createClient(Client client, int actorId)
void updateClient(Client client, int actorId)
void disableClient(int clientId, int actorId)

// ProduitService
List<Produit> findAll()
List<Produit> search(String keyword)
Produit findById(int productId)
int createProduct(Produit product, int actorId)
void updateProduct(Produit product, int actorId)
void disableProduct(int productId, int actorId)
void adjustStock(int productId, int delta, int actorId) // complément

// CommandeService
int createOrder(Commande order, int actorId)
void updateDraftOrder(Commande order, int actorId)
Commande findById(int orderId)
List<Commande> findAll()
List<Commande> findByClientId(int clientId)
List<Commande> findDeliverableOrders()
List<Commande> search(Integer clientId, LocalDate startDate,
    LocalDate endDate, StatutCommande status)
void validateOrder(int orderId, int actorId)
void cancelOrder(int orderId, int actorId)
```

### Services étudiant 2

```java
// BonLivraisonService
int createDelivery(BonLivraison delivery, int actorId)
void validateDelivery(int deliveryId, int actorId)
void cancelDraftDelivery(int deliveryId, int actorId)
int calculateRemainingQuantity(int orderLineId)
BonLivraison findById(int deliveryId)
List<BonLivraison> findAll()
List<BonLivraison> findByOrderId(int orderId)

// FactureService
int createInvoice(int deliveryId, int actorId)
Facture findById(int invoiceId)
List<Facture> findAll()
List<Facture> findByClientId(int clientId)
List<Facture> findByOrderId(int orderId)
List<Facture> search(String number, Integer clientId, StatutFacture status)
int calculateRemainingToInvoice(int orderLineId)

// ReglementService
int registerPayment(Reglement payment, int actorId)
BigDecimal calculatePaidAmount(int invoiceId)
BigDecimal calculateRemainingAmount(int invoiceId)
Reglement findById(int paymentId)
List<Reglement> findAll()
List<Reglement> findByInvoiceId(int invoiceId)

// DashboardService
int countOrders()
BigDecimal calculateSales()
List<Facture> findUnpaidInvoices()
BigDecimal calculateTotalPayments()
```

Compléments de sémantique : `authenticate` renvoie null si identifiants incorrects ou compte inactif ; les erreurs techniques ne sont pas assimilées à des identifiants invalides. `createOrder` crée un brouillon, `createDelivery` un BL brouillon non vide ; `createInvoice` émet directement le document complet ; `registerPayment` enregistre définitivement un paiement. Les services valident les entrées et les droits des acteurs pour les modifications. Les consultations sans actorId sont réservées aux contrôleurs autorisés. Les utilisateurs renvoyés à l'interface ne doivent pas exposer leur empreinte. Proposition : `BusinessException` pour refus métier, `DataAccessException` pour erreur technique, exceptions non vérifiées (package `service`), sans détails SQL ni secrets dans les messages utilisateurs ; refus d'autorisation mappé à 403. L'implémentation et les tests d'erreurs restent à faire.

Dashboard : proposition d'indicateurs globaux (sans filtre de date initial) : nombre de commandes non annulées, ventes = somme TTC des factures émises, factures impayées = solde strictement positif, total paiements enregistrés. Afficher également nombre de règlements et nombre de factures impayées ; compléter le service si besoin. Définition de ventes TTC à confirmer.

### Utilitaires communs

```java
// DatabaseConnection (existe déjà)
public static Connection getConnection() throws SQLException

// MoneyUtils (à créer)
public static BigDecimal calculateHt(int quantity, BigDecimal unitPriceHt)
public static BigDecimal calculateTva(BigDecimal amountHt, BigDecimal taxRate)
public static BigDecimal calculateTtc(BigDecimal amountHt, BigDecimal amountTva)

// PasswordUtils (signatures proposées)
public static String hashPassword(String password)
public static boolean verifyPassword(String password, String encodedHash)
```

## 9. Contrat HTTP et JSP

| Servlet | Mapping | Actions GET | Actions POST |
|---|---|---|---|
| LoginServlet | /login | formulaire | connexion |
| LogoutServlet | /logout | — | déconnexion |
| UtilisateurServlet | /utilisateurs | list, new, edit, details | create, update (rôle), disable |
| ClientServlet | /clients | list, search, details, new, edit | create, update, disable |
| ProduitServlet | /produits | list, search, details, new, edit | create, update, disable, adjustStock* |
| CommandeServlet | /commandes | list, search, details, new, edit | create, update, validate, cancel |
| BonLivraisonServlet | /livraisons | list, details, new | create, validate, cancel |
| FactureServlet | /factures | list, search, details, new | create |
| ReglementServlet | /reglements | list, details, new | create |
| DashboardServlet | dashboard | — |

`*` Action supplémentaire proposée pour l'ajustement du stock. En absence d'action GET, défaut `list` (ou `index` pour dashboard) ; action POST explicite obligatoire hors login/logout. Rejeter les actions inconnues ou incompatibles avec le verbe HTTP. GET ne modifie pas l'état. Utiliser `request.getContextPath()` pour construire les liens et redirections. En cas de refus, aucune modification ; retourner un message adapté et le formulaire ou une page d'erreur.

| Paramètre HTTP | Convention |
|---|---|
| action | action autorisée |
| id | identifiant du document consulté/modifié/validé/annulé |
| raisonSociale, adresse, telephone, email, identifiantFiscal | formulaire client |
| reference, designation, prixHt, tauxTva, quantiteStock | formulaire produit (stock initial à la création ; modification dédiée ensuite) |
| idClient, dateCommande | en-tête commande |
| idProduit, quantite | tableaux de valeurs de même longueur dans formulaire commande, lus par getParameterValues |
| idCommande, dateBl, idLigneCommande, quantiteLivree | en-tête et tableaux de lignes de BL |
| idBl | BL complet à facturer |
| idFacture, dateReglement, montant, modeReglement, reference | paiement |
| keyword, idClient, startDate, endDate, statut, numero | recherches selon module |
| csrfToken | jeton de sécurité pour les POST |

Dates transportées en ISO `yyyy-MM-dd`. Prix, taux et totaux d'une nouvelle ligne de commande sont calculés côté serveur à partir du catalogue ; ceux des factures à partir de l'historique. Le navigateur ne décide pas du rôle, du créateur, du statut, du stock restant, ni des montants calculés. Toute saisie est vérifiée côté serveur. Noms des paramètres de tableaux et règles de conservation des identifiants de lignes lors de l'édition à valider avant codage.

Attributs de requête : `clients`, `client`, `produits`, `produit`, `commandes`, `commande`, `livraisons`, `livraison`, `factures`, `facture`, `reglements`, `reglement`, `utilisateurs`, `errorMessage`. Les listes et détails sont fournis par les services ; ne pas mettre de listes métier durables en session. Attributs de session décrits §7.

JSP : `WEB-INF/views/<module>/list.jsp`, `form.jsp`, `details.jsp` selon besoin ; `auth/login.jsp`, `dashboard.jsp`, `common/header.jsp`, `common/footer.jsp`. Modules : utilisateurs, clients, produits, commandes, livraisons, factures, reglements. Les formulaires de facturation et d'ajustement stock peuvent avoir leur propre JSP, à fixer avec le responsable. CSS et JS en commun.

## 10. Intégration transactionnelle et numéros

Le service ouvre une connexion par opération, désactive l'auto-commit si transaction, appelle les DAO avec la même connexion, valide par `commit()` ou annule par `rollback()` en cas d'erreur, puis ferme les ressources. Une connexion n'est jamais partagée globalement entre requêtes. Les erreurs sont propagées jusqu'au service ; ne pas confirmer de succès avant commit.

| Opération | Éléments atomiques |
|---|---|
| Création/modification commande | En-tête + lignes + prix historiques |
| Validation/annulation commande | Vérifier statut, client, lignes ; transition conditionnelle ; annuler les BL brouillons si nécessaire |
| Création/validation BL | Vérifier commande et lignes, enregistrer les lignes ; à la validation, verrouiller et contrôler, mettre à jour stock et statut commande |
| Émission facture | Verrouiller BL, vérifier VALIDEE et absence de facturation, créer facture et toutes les lignes |
| Règlement | Verrouiller facture, recalculer solde, vérifier montant, insérer paiement et mettre à jour statut |

Proposition concrète de concurrence SQL Server : lectures avec verrou de mise à jour sur les enregistrements parents concernés, conservé jusqu'à la fin de la transaction (par ex. UPDLOCK, HOLDLOCK, stratégie à tester) ; commande verrouillée avant création/validation/annulation du BL, puis BL et produits dans un ordre stable d'identifiants. Facturation verrouille le BL ; paiement verrouille la facture. Stock : mise à jour conditionnelle atomique avec stock suffisant et contrôle du nombre de lignes affectées ; changements de statut conditionnés au statut précédent. Tous les chemins modifiant les mêmes données doivent respecter les mêmes verrous. La contrainte UNIQUE sur id_ligne_bl reste une protection supplémentaire. En cas de conflit ou d'échec, rollback et message approprié. Ce plan n'est pas encore testé ; vérifier notamment les opérations concurrentes et interblocages.

Numéros commerciaux : décision à confirmer à l'étape 4. Proposition de trois séquences SQL Server distinctes et préfixes CMD, BL et FAC (ex. CMD0000000001). Séquences non assimilées aux PK, valeurs uniques via contraintes, trous possibles ; ne pas utiliser MAX(numero)+1 sans protection. Aucune nouvelle table n'est nécessaire pour cette proposition. Ne pas confondre ce format pédagogique avec une exigence fiscale de production.

### Exemple de passage de relais

Étudiant 1 : `CommandeService.validateOrder(101, actorId)` → statut VALIDEE. Étudiant 2 : `CommandeDAO.findDeliverableOrders(c)` puis `findLinesByOrderId(c, 101)` → préparer BL. Lors de la validation de 6 unités sur 10 : `ProduitDAO.decreaseStock(c, productId, 6)` puis `CommandeDAO.updateStatus(c, 101, PARTIELLEMENT_LIVREE)` dans la même transaction que le BL. La deuxième livraison de 4 unités donne LIVREE. Les factures reprennent les prix historiques et les paiements se rattachent aux factures. L'étudiant 1 peut consulter les documents liés via les services de l'étudiant 2.

## 11. Tests, intégration et utilisation de l'IA

Scénarios de la section 9 du sujet, reformulés avec données fictives communes : 10 claviers à 50 DT HT, 5 souris à 30 DT HT, TVA illustrative 19 %, stock initial suffisant. Ne pas présenter ces résultats attendus comme des résultats exécutés.

| Test | Opération / résultat attendu | Responsable | État |
|---|---|---|---|
| T01 | Créer client et deux produits ; les listes les affichent | E1 | À faire |
| T02 | Commande 10 claviers + 5 souris ; HT 650.000, TVA 123.500, TTC 773.500 DT | E1 | À faire |
| T03 | Valider commande sans diminuer stock ; BL1 (6 claviers, 2 souris), statut PARTIELLEMENT_LIVREE | E1+E2 | À faire |
| T04 | Refuser dépassement ; BL2 (4 claviers, 3 souris), statut LIVREE, reste 0, stock diminué une seule fois | E2 | À faire |
| T05 | FAC1 TTC 428.400, FAC2 TTC 345.100 ; réémission du BL1 refusée | E2 | À faire |
| T06 | Paiement FAC1 200.000 ; solde 228.400, PARTIELLEMENT_REGLEE | E2 | À faire |
| T07 | Paiement FAC1 228.400 ; solde 0, REGLEE | E2 | À faire |
| T08 | Refuser accès interdit, quantité négative, livraison excessive et paiement excessif, sans effet de bord | E1+E2 | À faire |

Compléments proposés : désactivation et historique, changement de prix catalogue, facture zéro, arrondi au millime, annulation contrôlée, doublon de référence, FK invalide, session expirée/rôle modifié, CSRF, échec JDBC en milieu de transaction et tentatives concurrentes de livraison/facturation/paiement. Vérifier également recherches et indicateurs. Conserver résultats attendus, résultats observés, captures non sensibles et statut réel de chaque test.

Méthode de collaboration : même POM et schéma, chacun travaille sur une copie locale synchronisée ; si Git est utilisé, branche par fonctionnalité et revue avant fusion. Sans Git, transmettre des versions datées et ne pas écraser les fichiers communs sans accord. À chaque intégration, compiler `mvn clean package`, déployer sur Tomcat, exécuter les scénarios de bout en bout. Mettre à jour README avec procédure reproductible.

Déclaration IA (sujet §10) : tenir `AI_USAGE.md` avec outil (ChatGPT), tâches, exemples de prompts effectivement utilisés, éléments repris/modifiés, vérifications réellement effectuées. Exemple réel de prompt : demande de création du contrat technique commun à l'étape 2.8. La synthèse proposée a été comparée au sujet, UML et modèle relationnel ; elle n'a pas été compilée ni exécutée en base. Chaque étudiant doit comprendre et vérifier ce qu'il conserve.

## 12. Points de validation et gestion des changements

### Choix déjà proposés dans les étapes précédentes, à confirmer en binôme

- [x] Dix tables, dictionnaire SQL, cardinalités et contraintes ; un rôle par compte.
- [x] Matrice des droits, consultations historiques et séparation des responsabilités.
- [x] Prix/TVA historiques, calculs partagés HALF_UP par ligne, trois décimales, facture nulle réglée.
- [x] Stock sans réservation, décrément uniquement à la validation du BL.
- [x] Facture par BL complet, pas de double facturation, paiement limité au solde.
- [x] Annulation avant livraison validée, historique préservé, pas de retours/avoirs dans la version initiale.
- [x] Packages, conventions, signatures DAO/Service, URL, session et échanges intermodules.

### Compléments proposés dans ce contrat (à examiner explicitement)

- [x] Nom de base définitive et emplacement des scripts `sql/` ; bootstrap admin sans secret partagé.
- [x] Génération des numéros par séquences ; limites et formats des formulaires.
- [x] Ajustement de stock distinct du catalogue ; modalités de modification des lignes brouillon ; annulation plutôt que suppression des brouillons.
- [x] Signatures secondaires, exceptions métier/techniques, paramètres des lignes et JSP manquantes.
- [X] PBKDF2 avec paramètres à documenter, durée session, CSRF et droits de lecture détaillés.
- [X] Indicateurs du tableau de bord, verrouillage et tests concurrents.

Après accord, passer la version à 1.0. Toute modification affectant une interface partagée doit être discutée, inscrite au contrat et répercutée dans les scripts, diagrammes et tests. Ne pas créer deux variantes incompatibles du schéma.

| Validation | Accord | Date |
|---|---|---|
| Étudiant 1 | À confirmer |06/12/2026|
| Étudiant 2 | À confirmer |06/12/2026|

---

## 13. شرح الاتفاق المشترك بالتونسي

### الهدف

المشروع متاعكم تطبيق واحد، حتى كان الخدمة مقسومة على زوز طلبة. الوثيقة هاذي تجمع القرارات اللي يلزمكم تتّفقوا عليها قبل البرمجة، باش كل واحد يعرف مسؤولياتو وكيفاش يستعمل الخدمة اللي حضّرها الآخر.

### تقسيم الخدمة

الطالب الأول مسؤول على تسجيل الدخول والمستخدمين والحرفاء والمنتجات والطلبيات والمصادقة عليهم. الطالب الثاني مسؤول على التسليم وتحديث المخزون والفواتير وعمليات الدفع ولوحة المتابعة. الزوز مسؤولين على التصميم وقاعدة البيانات والتجارب وتجميع التطبيق، ويلزم كل واحد يفهم المشروع الكل.

### قاعدة البيانات

عنا عشرة جداول وواحد وستّين عمود. كل جدول عندو مفتاح أساسي يميّز الأسطر. وعنا عشرة مفاتيح أجنبية تربط المعلومات بين الجداول. ما نعملوش جدول جديد لنفس المعلومة في الجزء الثاني من المشروع. المفاتيح والشروط تمنع برشة أغلاط، أما يلزم زادة التثبّت من قواعد العمل داخل التطبيق.

### قواعد العمليات التجارية

وقت الطالب الأول يصادق على طلبية، ما ينقّصش المخزون. الطالب الثاني ينقّصو مرّة واحدة وقت المصادقة على التسليم، بعد ما يتثبّت من الكمية المطلوبة والكمية الموجودة. ينجم الحريف يتسلّم الطلبية على عدّة مرّات. حسب الاقتراح الحالي، كل وثيقة تسليم مصادق عليها تتفوتر كاملة في فاتورة واحدة، وما نعاودوش نفوتروا نفس الكمية مرّتين. الحريف ينجم يخلّص على عدّة دفعات، أما المبلغ ما يفوتش الباقي المطلوب.

### الحسابات وحماية المعلومات

يلزم الزوز يستعملوا نفس طريقة حساب الأسعار والأداءات، ويقرّبوا المبالغ لثلاثة أرقام بعد الفاصلة. السعر القديم يبقى محفوظ حتى إذا تبدّل سعر المنتج. ما نمسحوش الوثائق التجارية القديمة بطريقة عشوائية. وإذا عملية تستحقّ تغييرات في عدّة جداول، التغييرات الكل يلزمها تنجح مع بعضها؛ وإذا تصير غلطة نلغيوهم الكل.

### طريقة تنظيم الشفرة

الأصناف اللي تمثّل الحريف والمنتج والطلبية مشتركة. الجزء المسؤول على قاعدة البيانات ينفّذ الأوامر، والجزء المسؤول على قواعد العمل يتثبّت من الشروط، والجزء المسؤول على الطلبات يستقبل معلومات المستخدم ويختار الصفحة. الصفحات تعرض النتائج فقط. ما نحطّوش أوامر قاعدة البيانات والحسابات التجارية داخل الصفحات.

### الاتفاق على طرق التواصل بين الأجزاء

يلزمكم تتّفقوا على أسماء الأصناف والطرق، والمعلومات اللي تستقبلها كل طريقة والنتيجة اللي ترجعها. صاحبك يستعمل نفس الطريقة اللي باش تبرمجها إنت لاسترجاع الطلبيات المصادق عليها. وزادة يستعمل الطريقة المشتركة لتنقيص المخزون وتحديث حالة الطلبية. ما يعاودش يعمل أصناف مختلفة لنفس الخدمة.

### حساب المستخدم وصلاحياته

بعد تسجيل الدخول، التطبيق يحتفظ بهوية المستخدم ودورو في الجلسة، من غير كلمة السر ولا البصمة الرقمية متاعها. كل عملية تستحقّ صلاحية معيّنة، والتثبّت يصير في الخادم حتى إذا المستخدم حاول يطلب العملية مباشرة. إذا الحساب تعطّل، ما عادش ينجم يستعمل الصلاحيات القديمة.

### شنوّة تعمل بالوثيقة؟

حمّل الوثيقة وحطّها في المجلّد الرئيسي للمشروع مع ملف التعريف بالمشروع. ابعث نسخة لصاحبك واقراوها مع بعضكم. ثبّتوا القرارات الموجودة فيها، وخاصة القرارات اللي مازال ما اتّفقتوش عليها. بعد الاتفاق، بدّلوا رقم النسخة وسجّلوا موافقة الزوز. بعدها تنجموا تبدأوا إنشاء قاعدة البيانات بنفس الأوامر على الجهازين.

الوثيقة هاذي تصميم مشترك، موش تطبيق جاهز. التجارب التجارية مازالت ما تصيرتش، والقرارات الجديدة يلزمها موافقة الزوز قبل التنفيذ.
