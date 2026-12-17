USE GestionCommerciale;
GO

-- 1. Vérifier que les quantités livrées validées ne dépassent jamais les quantités commandées
SELECT
    o.numero AS commande,
    p.reference AS produit,
    lc.quantite AS qte_commandee,
    COALESCE(SUM(CASE WHEN bl.statut = 'VALIDEE' THEN lb.quantite_livree ELSE 0 END), 0) AS qte_livree_validee,
    lc.quantite - COALESCE(SUM(CASE WHEN bl.statut = 'VALIDEE' THEN lb.quantite_livree ELSE 0 END), 0) AS reste_a_livrer,
    o.statut AS statut_commande
FROM dbo.LIGNE_COMMANDE lc
INNER JOIN dbo.COMMANDE o ON lc.id_commande = o.id_commande
INNER JOIN dbo.PRODUIT p ON lc.id_produit = p.id_produit
LEFT JOIN dbo.LIGNE_BL lb ON lb.id_ligne_commande = lc.id_ligne
LEFT JOIN dbo.BON_LIVRAISON bl ON lb.id_bl = bl.id_bl
GROUP BY o.numero, p.reference, lc.quantite, o.statut
ORDER BY o.numero, p.reference;

-- 2. Vérifier l'absence totale de double facturation (doit retourner 0 ligne)
SELECT id_ligne_bl, COUNT(*) AS nb_facturations
FROM dbo.LIGNE_FACTURE
GROUP BY id_ligne_bl
HAVING COUNT(*) > 1;

-- 3. Vérifier la cohérence des montants HT, TVA, TTC, réglés et statuts des factures
SELECT
    f.numero AS facture,
    f.montant_ht,
    f.montant_tva,
    f.montant_ttc,
    COALESCE(SUM(r.montant), 0.000) AS total_regle,
    f.montant_ttc - COALESCE(SUM(r.montant), 0.000) AS reste_a_payer,
    f.statut AS statut_facture
FROM dbo.FACTURE f
LEFT JOIN dbo.REGLEMENT r ON f.id_facture = r.id_facture
GROUP BY f.numero, f.montant_ht, f.montant_tva, f.montant_ttc, f.statut
ORDER BY f.numero;

-- 4. Vérifier les stocks disponibles actuels
SELECT id_produit, reference, designation, quantite_stock, actif
FROM dbo.PRODUIT
ORDER BY reference;