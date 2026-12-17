/* GestionCommerciale - schema v0.1 (CONTRAT_COMMUN.md v0.1).
   Run the entire file in SSMS, with GestionCommerciale selected,
   using the administration account. Do not run selected fragments.
   Non-destructive: refuses an existing user-table schema.
   No sample data, logins or passwords are created here. */
SET NOCOUNT ON;
SET XACT_ABORT ON;

IF DB_NAME() <> N'GestionCommerciale'
    THROW 50001, 'Select GestionCommerciale before running this script.', 1;
IF @@TRANCOUNT <> 0
    THROW 50002, 'Close the existing transaction before running this script.', 1;
IF EXISTS (SELECT 1 FROM sys.tables WHERE is_ms_shipped = 0)
    THROW 50003, 'User tables already exist. Review the database before proceeding.', 1;

BEGIN TRY
    BEGIN TRANSACTION;

    -- Student 1: users, clients, products and orders.
    CREATE TABLE dbo.UTILISATEUR (
        id_utilisateur INT IDENTITY(1,1) NOT NULL,
        nom NVARCHAR(100) NOT NULL,
        prenom NVARCHAR(100) NOT NULL,
        email NVARCHAR(255) NOT NULL,
        password_hash VARCHAR(255) NOT NULL,
        role VARCHAR(30) NOT NULL,
        actif BIT NOT NULL CONSTRAINT DF_UTILISATEUR_ACTIF DEFAULT (1),
        CONSTRAINT PK_UTILISATEUR PRIMARY KEY (id_utilisateur),
        CONSTRAINT UQ_UTILISATEUR_EMAIL UNIQUE (email),
        CONSTRAINT CK_UTILISATEUR_ROLE CHECK (
            role COLLATE Latin1_General_100_BIN2 IN ('ADMINISTRATEUR','COMMERCIAL','MAGASINIER','COMPTABLE')
            AND DATALENGTH(role) = LEN(role))
    );

    CREATE TABLE dbo.CLIENT (
        id_client INT IDENTITY(1,1) NOT NULL,
        raison_sociale NVARCHAR(150) NOT NULL,
        adresse NVARCHAR(255) NOT NULL,
        telephone VARCHAR(25) NOT NULL,
        email NVARCHAR(255) NULL,
        identifiant_fiscal VARCHAR(50) NULL,
        actif BIT NOT NULL CONSTRAINT DF_CLIENT_ACTIF DEFAULT (1),
        CONSTRAINT PK_CLIENT PRIMARY KEY (id_client)
    );

    CREATE TABLE dbo.PRODUIT (
        id_produit INT IDENTITY(1,1) NOT NULL,
        reference VARCHAR(30) NOT NULL,
        designation NVARCHAR(150) NOT NULL,
        prix_ht DECIMAL(18,3) NOT NULL,
        taux_tva DECIMAL(5,2) NOT NULL,
        quantite_stock INT NOT NULL CONSTRAINT DF_PRODUIT_STOCK DEFAULT (0),
        actif BIT NOT NULL CONSTRAINT DF_PRODUIT_ACTIF DEFAULT (1),
        CONSTRAINT PK_PRODUIT PRIMARY KEY (id_produit),
        CONSTRAINT UQ_PRODUIT_REFERENCE UNIQUE (reference),
        CONSTRAINT CK_PRODUIT_PRIX CHECK (prix_ht >= 0),
        CONSTRAINT CK_PRODUIT_TVA CHECK (taux_tva BETWEEN 0 AND 100),
        CONSTRAINT CK_PRODUIT_STOCK CHECK (quantite_stock >= 0)
    );

    CREATE TABLE dbo.COMMANDE (
        id_commande INT IDENTITY(1,1) NOT NULL,
        numero VARCHAR(30) NOT NULL,
        date_commande DATE NOT NULL,
        statut VARCHAR(30) NOT NULL CONSTRAINT DF_COMMANDE_STATUT DEFAULT ('BROUILLON'),
        id_client INT NOT NULL,
        id_utilisateur INT NOT NULL,
        CONSTRAINT PK_COMMANDE PRIMARY KEY (id_commande),
        CONSTRAINT UQ_COMMANDE_NUMERO UNIQUE (numero),
        CONSTRAINT CK_COMMANDE_STATUT CHECK (
            statut COLLATE Latin1_General_100_BIN2 IN ('BROUILLON','VALIDEE','PARTIELLEMENT_LIVREE','LIVREE','ANNULEE')
            AND DATALENGTH(statut) = LEN(statut)),
        CONSTRAINT FK_COMMANDE_CLIENT FOREIGN KEY (id_client)
            REFERENCES dbo.CLIENT(id_client) ON DELETE NO ACTION ON UPDATE NO ACTION,
        CONSTRAINT FK_COMMANDE_UTILISATEUR FOREIGN KEY (id_utilisateur)
            REFERENCES dbo.UTILISATEUR(id_utilisateur) ON DELETE NO ACTION ON UPDATE NO ACTION
    );

    CREATE TABLE dbo.LIGNE_COMMANDE (
        id_ligne INT IDENTITY(1,1) NOT NULL,
        id_commande INT NOT NULL,
        id_produit INT NOT NULL,
        quantite INT NOT NULL,
        prix_unitaire_ht DECIMAL(18,3) NOT NULL,
        taux_tva DECIMAL(5,2) NOT NULL,
        CONSTRAINT PK_LIGNE_COMMANDE PRIMARY KEY (id_ligne),
        CONSTRAINT FK_LIGNE_COMMANDE_COMMANDE FOREIGN KEY (id_commande)
            REFERENCES dbo.COMMANDE(id_commande) ON DELETE NO ACTION ON UPDATE NO ACTION,
        CONSTRAINT FK_LIGNE_COMMANDE_PRODUIT FOREIGN KEY (id_produit)
            REFERENCES dbo.PRODUIT(id_produit) ON DELETE NO ACTION ON UPDATE NO ACTION,
        CONSTRAINT CK_LIGNE_COMMANDE_QUANTITE CHECK (quantite > 0),
        CONSTRAINT CK_LIGNE_COMMANDE_PRIX CHECK (prix_unitaire_ht >= 0),
        CONSTRAINT CK_LIGNE_COMMANDE_TVA CHECK (taux_tva BETWEEN 0 AND 100)
    );

    -- Student 2: deliveries, invoices and payments.
    CREATE TABLE dbo.BON_LIVRAISON (
        id_bl INT IDENTITY(1,1) NOT NULL,
        numero VARCHAR(30) NOT NULL,
        date_bl DATE NOT NULL,
        statut VARCHAR(30) NOT NULL CONSTRAINT DF_BON_LIVRAISON_STATUT DEFAULT ('BROUILLON'),
        id_commande INT NOT NULL,
        CONSTRAINT PK_BON_LIVRAISON PRIMARY KEY (id_bl),
        CONSTRAINT UQ_BON_LIVRAISON_NUMERO UNIQUE (numero),
        CONSTRAINT CK_BON_LIVRAISON_STATUT CHECK (
            statut COLLATE Latin1_General_100_BIN2 IN ('BROUILLON','VALIDEE','ANNULEE')
            AND DATALENGTH(statut) = LEN(statut)),
        CONSTRAINT FK_BON_LIVRAISON_COMMANDE FOREIGN KEY (id_commande)
            REFERENCES dbo.COMMANDE(id_commande) ON DELETE NO ACTION ON UPDATE NO ACTION
    );

    CREATE TABLE dbo.LIGNE_BL (
        id_ligne_bl INT IDENTITY(1,1) NOT NULL,
        id_bl INT NOT NULL,
        id_ligne_commande INT NOT NULL,
        quantite_livree INT NOT NULL,
        CONSTRAINT PK_LIGNE_BL PRIMARY KEY (id_ligne_bl),
        CONSTRAINT FK_LIGNE_BL_BON_LIVRAISON FOREIGN KEY (id_bl)
            REFERENCES dbo.BON_LIVRAISON(id_bl) ON DELETE NO ACTION ON UPDATE NO ACTION,
        CONSTRAINT FK_LIGNE_BL_LIGNE_COMMANDE FOREIGN KEY (id_ligne_commande)
            REFERENCES dbo.LIGNE_COMMANDE(id_ligne) ON DELETE NO ACTION ON UPDATE NO ACTION,
        CONSTRAINT CK_LIGNE_BL_QUANTITE CHECK (quantite_livree > 0)
    );

    CREATE TABLE dbo.FACTURE (
        id_facture INT IDENTITY(1,1) NOT NULL,
        numero VARCHAR(30) NOT NULL,
        date_facture DATE NOT NULL,
        montant_ht DECIMAL(18,3) NOT NULL,
        montant_tva DECIMAL(18,3) NOT NULL,
        montant_ttc DECIMAL(18,3) NOT NULL,
        statut VARCHAR(30) NOT NULL CONSTRAINT DF_FACTURE_STATUT DEFAULT ('NON_REGLEE'),
        CONSTRAINT PK_FACTURE PRIMARY KEY (id_facture),
        CONSTRAINT UQ_FACTURE_NUMERO UNIQUE (numero),
        CONSTRAINT CK_FACTURE_HT CHECK (montant_ht >= 0),
        CONSTRAINT CK_FACTURE_TVA CHECK (montant_tva >= 0),
        CONSTRAINT CK_FACTURE_TTC CHECK (montant_ttc >= 0),
        CONSTRAINT CK_FACTURE_TOTAL CHECK (montant_ttc = montant_ht + montant_tva),
        CONSTRAINT CK_FACTURE_STATUT CHECK (
            statut COLLATE Latin1_General_100_BIN2 IN ('NON_REGLEE','PARTIELLEMENT_REGLEE','REGLEE')
            AND DATALENGTH(statut) = LEN(statut))
    );

    CREATE TABLE dbo.LIGNE_FACTURE (
        id_ligne_facture INT IDENTITY(1,1) NOT NULL,
        id_facture INT NOT NULL,
        id_ligne_bl INT NOT NULL,
        quantite_facturee INT NOT NULL,
        prix_unitaire_ht DECIMAL(18,3) NOT NULL,
        taux_tva DECIMAL(5,2) NOT NULL,
        CONSTRAINT PK_LIGNE_FACTURE PRIMARY KEY (id_ligne_facture),
        CONSTRAINT FK_LIGNE_FACTURE_FACTURE FOREIGN KEY (id_facture)
            REFERENCES dbo.FACTURE(id_facture) ON DELETE NO ACTION ON UPDATE NO ACTION,
        CONSTRAINT FK_LIGNE_FACTURE_LIGNE_BL FOREIGN KEY (id_ligne_bl)
            REFERENCES dbo.LIGNE_BL(id_ligne_bl) ON DELETE NO ACTION ON UPDATE NO ACTION,
        CONSTRAINT UQ_LIGNE_FACTURE_LIGNE_BL UNIQUE (id_ligne_bl),
        CONSTRAINT CK_LIGNE_FACTURE_QUANTITE CHECK (quantite_facturee > 0),
        CONSTRAINT CK_LIGNE_FACTURE_PRIX CHECK (prix_unitaire_ht >= 0),
        CONSTRAINT CK_LIGNE_FACTURE_TVA CHECK (taux_tva BETWEEN 0 AND 100)
    );

    CREATE TABLE dbo.REGLEMENT (
        id_reglement INT IDENTITY(1,1) NOT NULL,
        date_reglement DATE NOT NULL,
        montant DECIMAL(18,3) NOT NULL,
        mode_reglement VARCHAR(30) NOT NULL,
        reference VARCHAR(100) NULL,
        id_facture INT NOT NULL,
        CONSTRAINT PK_REGLEMENT PRIMARY KEY (id_reglement),
        CONSTRAINT FK_REGLEMENT_FACTURE FOREIGN KEY (id_facture)
            REFERENCES dbo.FACTURE(id_facture) ON DELETE NO ACTION ON UPDATE NO ACTION,
        CONSTRAINT CK_REGLEMENT_MONTANT CHECK (montant > 0),
        CONSTRAINT CK_REGLEMENT_MODE CHECK (
            mode_reglement COLLATE Latin1_General_100_BIN2 IN ('ESPECES','VIREMENT','CHEQUE','AUTRE')
            AND DATALENGTH(mode_reglement) = LEN(mode_reglement))
    );

    -- Foreign-key indexes (id_ligne_bl in LIGNE_FACTURE already has a unique index).
    CREATE INDEX IX_COMMANDE_CLIENT ON dbo.COMMANDE(id_client);
    CREATE INDEX IX_COMMANDE_UTILISATEUR ON dbo.COMMANDE(id_utilisateur);
    CREATE INDEX IX_LIGNE_COMMANDE_COMMANDE ON dbo.LIGNE_COMMANDE(id_commande);
    CREATE INDEX IX_LIGNE_COMMANDE_PRODUIT ON dbo.LIGNE_COMMANDE(id_produit);
    CREATE INDEX IX_BON_LIVRAISON_COMMANDE ON dbo.BON_LIVRAISON(id_commande);
    CREATE INDEX IX_LIGNE_BL_BL ON dbo.LIGNE_BL(id_bl);
    CREATE INDEX IX_LIGNE_BL_LIGNE_COMMANDE ON dbo.LIGNE_BL(id_ligne_commande);
    CREATE INDEX IX_LIGNE_FACTURE_FACTURE ON dbo.LIGNE_FACTURE(id_facture);
    CREATE INDEX IX_REGLEMENT_FACTURE ON dbo.REGLEMENT(id_facture);

    -- Additional proposed indexes for status/date searches.
    CREATE INDEX IX_COMMANDE_STATUT_DATE ON dbo.COMMANDE(statut, date_commande);
    CREATE INDEX IX_FACTURE_STATUT_DATE ON dbo.FACTURE(statut, date_facture);

    -- Proposed commercial numbering (contract section 10).
    -- Java will format each sequence value with CMD, BL or FAC + 10 digits.
    -- No cycling; gaps are possible. These are not tables or primary keys.
    CREATE SEQUENCE dbo.SEQ_COMMANDE AS BIGINT START WITH 1 INCREMENT BY 1
        MINVALUE 1 MAXVALUE 9999999999 NO CYCLE;
    CREATE SEQUENCE dbo.SEQ_BON_LIVRAISON AS BIGINT START WITH 1 INCREMENT BY 1
        MINVALUE 1 MAXVALUE 9999999999 NO CYCLE;
    CREATE SEQUENCE dbo.SEQ_FACTURE AS BIGINT START WITH 1 INCREMENT BY 1
        MINVALUE 1 MAXVALUE 9999999999 NO CYCLE;

    -- Check the expected structure before committing.
    IF (SELECT COUNT(*) FROM sys.tables WHERE is_ms_shipped = 0) <> 10
        THROW 50004, 'Unexpected table count.', 1;
    IF (SELECT COUNT(*) FROM sys.columns c JOIN sys.tables t ON c.object_id = t.object_id WHERE t.is_ms_shipped = 0) <> 61
        THROW 50005, 'Unexpected column count.', 1;
    IF (SELECT COUNT(*) FROM sys.key_constraints k JOIN sys.tables t ON k.parent_object_id = t.object_id WHERE k.type = 'PK' AND t.is_ms_shipped = 0) <> 10
        THROW 50006, 'Unexpected primary key count.', 1;
    IF (SELECT COUNT(*) FROM sys.foreign_keys f JOIN sys.tables t ON f.parent_object_id = t.object_id WHERE t.is_ms_shipped = 0) <> 10
        THROW 50007, 'Unexpected foreign key count.', 1;

    COMMIT TRANSACTION;
    PRINT 'Schema created successfully.';
END TRY
BEGIN CATCH
    IF XACT_STATE() <> 0
        ROLLBACK TRANSACTION;
    THROW;
END CATCH;

-- Business checks still belong in the Java services: cross-table consistency,
-- validated delivery quantities, stock, full BL invoicing, payment balance,
-- non-empty documents, zero-value invoice status, permissions and history.
