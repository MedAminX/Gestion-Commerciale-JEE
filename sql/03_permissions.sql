/* GestionCommerciale - permissions v0.1.
   Run only after creating the SQL Server login gc_app locally in SSMS.
   Run the complete file as an administrator with GestionCommerciale selected.
   No passwords are included. Refuses an existing user or role.
   Same grants as step 4.6.2; not a migration script. */
SET XACT_ABORT ON;
IF DB_NAME() <> N'GestionCommerciale'
    THROW 50001, 'Wrong database.', 1;
IF @@TRANCOUNT <> 0
    THROW 50002, 'Existing transaction.', 1;
IF NOT EXISTS (SELECT 1 FROM sys.server_principals
               WHERE name = N'gc_app' AND type = 'S' AND is_disabled = 0)
    THROW 50003, 'Active SQL login gc_app not found.', 1;
IF IS_SRVROLEMEMBER('sysadmin', 'gc_app') <> 0
   OR IS_SRVROLEMEMBER('sysadmin', 'gc_app') IS NULL
   OR EXISTS (SELECT 1 FROM sys.server_role_members m
              JOIN sys.server_principals u ON u.principal_id = m.member_principal_id
              WHERE u.name = N'gc_app')
    THROW 50004, 'Unexpected server role membership.', 1;
IF DATABASE_PRINCIPAL_ID('gc_app') IS NOT NULL
   OR DATABASE_PRINCIPAL_ID('gc_app_role') IS NOT NULL
    THROW 50005, 'Database user or role already exists. Review before proceeding.', 1;
BEGIN TRY
    BEGIN TRANSACTION;
    CREATE USER gc_app FOR LOGIN gc_app WITH DEFAULT_SCHEMA = dbo;
    CREATE ROLE gc_app_role AUTHORIZATION dbo;
    ALTER ROLE gc_app_role ADD MEMBER gc_app;
    GRANT SELECT, INSERT, UPDATE ON OBJECT::dbo.UTILISATEUR TO gc_app_role;
    GRANT SELECT, INSERT, UPDATE ON OBJECT::dbo.CLIENT TO gc_app_role;
    GRANT SELECT, INSERT, UPDATE ON OBJECT::dbo.PRODUIT TO gc_app_role;
    GRANT SELECT, INSERT, UPDATE ON OBJECT::dbo.COMMANDE TO gc_app_role;
    GRANT SELECT, INSERT, DELETE ON OBJECT::dbo.LIGNE_COMMANDE TO gc_app_role;
    GRANT SELECT, INSERT, UPDATE ON OBJECT::dbo.BON_LIVRAISON TO gc_app_role;
    GRANT SELECT, INSERT ON OBJECT::dbo.LIGNE_BL TO gc_app_role;
    GRANT SELECT, INSERT, UPDATE ON OBJECT::dbo.FACTURE TO gc_app_role;
    GRANT SELECT, INSERT ON OBJECT::dbo.LIGNE_FACTURE TO gc_app_role;
    GRANT SELECT, INSERT ON OBJECT::dbo.REGLEMENT TO gc_app_role;
    GRANT UPDATE ON OBJECT::dbo.SEQ_COMMANDE TO gc_app_role;
    GRANT UPDATE ON OBJECT::dbo.SEQ_BON_LIVRAISON TO gc_app_role;
    GRANT UPDATE ON OBJECT::dbo.SEQ_FACTURE TO gc_app_role;
    COMMIT TRANSACTION;
    PRINT 'Application permissions configured successfully.';
END TRY
BEGIN CATCH
    IF XACT_STATE() <> 0 ROLLBACK TRANSACTION;
    THROW;
END CATCH;
