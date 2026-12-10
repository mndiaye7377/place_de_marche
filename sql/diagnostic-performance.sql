USE marche_test;

-- 1) Vérifier quels index existent sur les offres et les tables liées.
SHOW INDEX FROM Offre;
SHOW INDEX FROM Produit;
SHOW INDEX FROM Boutique;

-- 2) Plan de la recherche paginée par OFFSET (première page puis page éloignée).
EXPLAIN ANALYZE
SELECT o.idOffre, p.nom, p.marque, c.nom AS categorie,
       b.nom AS boutique, o.prix,
       o.stockPhysique - o.stockReserve AS disponible, o.etat
FROM Offre o
JOIN Produit p ON p.idProduit = o.idProduit
JOIN Categorie c ON c.idCategorie = p.idCategorie
JOIN Boutique b ON b.idBoutique = o.idBoutique
WHERE o.active = TRUE
  AND b.statut = 'VALIDEE'
  AND o.stockPhysique > o.stockReserve
ORDER BY p.nom, o.idOffre
LIMIT 50 OFFSET 10000;

-- 3) Plan de la pagination par curseur (remplacer 10000 par le dernier id affiché).
EXPLAIN ANALYZE
SELECT o.idOffre, p.nom, p.marque, c.nom AS categorie,
       b.nom AS boutique, o.prix,
       o.stockPhysique - o.stockReserve AS disponible, o.etat
FROM Offre o
JOIN Produit p ON p.idProduit = o.idProduit
JOIN Categorie c ON c.idCategorie = p.idCategorie
JOIN Boutique b ON b.idBoutique = o.idBoutique
WHERE o.idOffre > 10000
  AND o.active = TRUE
  AND b.statut = 'VALIDEE'
  AND o.stockPhysique > o.stockReserve
ORDER BY o.idOffre
LIMIT 50;

-- 4) Plan de la fiche produit (remplacer 1 par un vrai idProduit).
EXPLAIN ANALYZE
SELECT p.nom, p.description, p.marque, c.nom AS categorie,
       o.prix, o.stockPhysique - o.stockReserve AS disponible,
       o.etat, b.nom AS boutique
FROM Produit p
JOIN Categorie c ON c.idCategorie = p.idCategorie
LEFT JOIN Offre o ON o.idProduit = p.idProduit AND o.active = TRUE
LEFT JOIN Boutique b ON b.idBoutique = o.idBoutique AND b.statut = 'VALIDEE'
WHERE p.idProduit = 1
ORDER BY b.nom;
