/* GestionCommerciale - seed v0.1, schema v0.1.
   Shared template: DO NOT execute directly. Generate a private local copy
   using SeedPasswordGenerator.java (JDK 21). No plaintext password here.
   Run the complete local copy in SSMS, with GestionCommerciale selected,
   using the administration account. Initial empty database only.
   All customer, product and account data below are fictional. */
SET NOCOUNT ON;
SET XACT_ABORT ON;

IF DB_NAME() <> N'GestionCommerciale'
    THROW 50101, 'Select GestionCommerciale before running the seed.', 1;
IF @@TRANCOUNT <> 0
    THROW 50102, 'Close the existing transaction before running the seed.', 1;

-- Replaced by the local Java generator; never put plaintext passwords here.
DECLARE @adminHash VARCHAR(255) = 'pbkdf2-sha256$600000$0QVDe0RdJP0KFw9ejiLRbQ==$4sJH4/czcbo01BCMO4wna8i8iZdCOLOEfibr3f4wqto=';
DECLARE @commercialHash VARCHAR(255) = 'pbkdf2-sha256$600000$WcfVIlfCpZW357qj6MdWHg==$ybF+VilMyd6EF+aLnU5rsy4FlUr2X3WbbRthada9Q+A=';
DECLARE @warehouseHash VARCHAR(255) = 'pbkdf2-sha256$600000$GLL7yFGQbLbCano+R+/ytw==$yJfLax//pMOlxO51yO8WXj1TR+5/VFC2C06GYqS1SHQ=';
DECLARE @accountantHash VARCHAR(255) = 'pbkdf2-sha256$600000$zh7Idf/pjazO56vbVCTQLA==$yWGyZyv30b5UII30DU/hNilEHb8gheNIZhSXqI0UfWI=';

IF EXISTS (
    SELECT 1 FROM (VALUES (@adminHash), (@commercialHash),
                          (@warehouseHash), (@accountantHash)) AS h(encoded_hash)
    WHERE encoded_hash NOT LIKE 'pbkdf2-sha256$600000$%'
          OR LEN(encoded_hash) <> 90
)
    THROW 50103, 'Generate the private local seed with SeedPasswordGenerator.java first.', 1;

BEGIN TRY
    BEGIN TRANSACTION;

    -- Refuse to seed a database that already contains business data.
    -- Run during setup, before starting the application or other writers.
    IF EXISTS (SELECT 1 FROM dbo.UTILISATEUR)
       OR EXISTS (SELECT 1 FROM dbo.CLIENT)
       OR EXISTS (SELECT 1 FROM dbo.PRODUIT)
       OR EXISTS (SELECT 1 FROM dbo.COMMANDE)
       OR EXISTS (SELECT 1 FROM dbo.LIGNE_COMMANDE)
       OR EXISTS (SELECT 1 FROM dbo.BON_LIVRAISON)
       OR EXISTS (SELECT 1 FROM dbo.LIGNE_BL)
       OR EXISTS (SELECT 1 FROM dbo.FACTURE)
       OR EXISTS (SELECT 1 FROM dbo.LIGNE_FACTURE)
       OR EXISTS (SELECT 1 FROM dbo.REGLEMENT)
        THROW 50104, 'Seed requires empty business tables. No existing data was replaced.', 1;

    -- Four local demonstration accounts, one per role.
    INSERT INTO dbo.UTILISATEUR (nom, prenom, email, password_hash, role, actif)
    VALUES
        (N'Demo', N'Admin', N'admin@example.invalid', @adminHash, 'ADMINISTRATEUR', 1),
        (N'Demo', N'Commercial', N'commercial@example.invalid', @commercialHash, 'COMMERCIAL', 1),
        (N'Demo', N'Magasinier', N'magasinier@example.invalid', @warehouseHash, 'MAGASINIER', 1),
        (N'Demo', N'Comptable', N'comptable@example.invalid', @accountantHash, 'COMPTABLE', 1);

    -- Fictional clients; example.invalid is not a deliverable mail domain.
    -- Telephone and fiscal identifiers are synthetic test values.
    INSERT INTO dbo.CLIENT (raison_sociale, adresse, telephone, email, identifiant_fiscal, actif)
    VALUES
        (N'Société Alpha', N'Tunis - adresse fictive', '00000001', N'alpha@example.invalid', 'TEST-ALPHA', 1),
        (N'Société Beta', N'Sfax - adresse fictive', '00000002', N'beta@example.invalid', 'TEST-BETA', 1),
        (N'Société Gamma', N'Sousse - adresse fictive', '00000003', NULL, NULL, 1);

    -- Prices and tax rates are fictional, not fiscal guidance.
    INSERT INTO dbo.PRODUIT (reference, designation, prix_ht, taux_tva, quantite_stock, actif)
    VALUES
        ('PR001', N'Clavier', 50.000, 19.00, 100, 1),
        ('PR002', N'Souris', 30.000, 19.00, 80, 1),
        ('PR003', N'Écran', 450.000, 19.00, 25, 1);

    -- No order, delivery, invoice or payment is inserted.
    -- Those workflows must be exercised through the application later.
    IF (SELECT COUNT(*) FROM dbo.UTILISATEUR) <> 4
       OR (SELECT COUNT(*) FROM dbo.CLIENT) <> 3
       OR (SELECT COUNT(*) FROM dbo.PRODUIT) <> 3
        THROW 50105, 'Unexpected seed row count.', 1;

    COMMIT TRANSACTION;
    PRINT 'Seed created successfully.';
END TRY
BEGIN CATCH
    IF XACT_STATE() <> 0 ROLLBACK TRANSACTION;
    THROW;
END CATCH;

-- Verification: do not expose password_hash.
SELECT id_utilisateur, email, role, actif FROM dbo.UTILISATEUR ORDER BY id_utilisateur;
SELECT id_client, raison_sociale, actif FROM dbo.CLIENT ORDER BY id_client;
SELECT id_produit, reference, designation, prix_ht, taux_tva, quantite_stock, actif
FROM dbo.PRODUIT ORDER BY id_produit;
SELECT
    (SELECT COUNT(*) FROM dbo.UTILISATEUR) AS TotalUsers,
    (SELECT COUNT(*) FROM dbo.CLIENT) AS TotalClients,
    (SELECT COUNT(*) FROM dbo.PRODUIT) AS TotalProducts,
    (SELECT COUNT(*) FROM dbo.COMMANDE) AS TotalOrders,
    (SELECT COUNT(*) FROM dbo.LIGNE_COMMANDE) AS TotalOrderLines,
    (SELECT COUNT(*) FROM dbo.BON_LIVRAISON) AS TotalDeliveries,
    (SELECT COUNT(*) FROM dbo.LIGNE_BL) AS TotalDeliveryLines,
    (SELECT COUNT(*) FROM dbo.FACTURE) AS TotalInvoices,
    (SELECT COUNT(*) FROM dbo.LIGNE_FACTURE) AS TotalInvoiceLines,
    (SELECT COUNT(*) FROM dbo.REGLEMENT) AS TotalPayments;
