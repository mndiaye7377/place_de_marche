USE marche;

-- 1. Utilisateurs --------------------------------------------
INSERT INTO Utilisateur (idUtilisateur, nom, email, motDePasseHash, sel, telephone, role) VALUES
(1, 'Administrateur Marche', 'admin@marche.sn',    'IpV1nkp8AOvuQQFzgIV/l1dChgE0I4CLuGon1PB0vGc=', 'HhV4ZkXzYGPdg/PpsBEEVQ==', '770000001', 'ADMIN'),
(2, 'Awa Diop',              'awa@marche.sn',      '/156kRDGfOFLVpC38OwUqDyHwaOO1hGfgS8GXL/M01E=', 'taUOeVj6Vqcay3PJvBa49g==', '770000002', 'VENDEUR'),
(3, 'Moussa Ndiaye',         'moussa@marche.sn',   '17/jBqjIF2GZYCDtVhC7VNUc4FgdAJVX4kUPKlwsrpQ=', 'ycal6mLh7+LaVNOo2WvhTg==', '770000003', 'VENDEUR'),
(4, 'Fatou Sow',             'fatou@marche.sn',    'uiqKQUKsTAmlCbWJqPc/x1x3BSXiYjRI4RRVPvpm2R4=', 'op1ZqneE5y/bYEtPBC0xUg==', '770000004', 'VENDEUR'),
(5, 'Ibrahima Fall',         'ibrahima@marche.sn', 'hx8KByQDr+tLadosFf0D/j2RCznk1+L6qmU83KEUEOg=', 'rcNiNfofWFLFS1T0KmcJhw==', '770000005', 'CLIENT'),
(6, 'Mariama Ba',            'mariama@marche.sn',  '2lZR4QdzBrz9kLlrxteSHuajvsCwjCLpBp+3I75V3gI=', 'GbtGdB6xfFHXGuESKjbRzA==', '770000006', 'CLIENT');

-- 2. Adresses de livraison (EF-04) ---------------------------
INSERT INTO Adresse (idAdresse, rue, ville, parDefaut, idUtilisateur) VALUES
(1, 'Cité Keur Gorgui, villa 12', 'Dakar',      TRUE,  5),
(2, 'Rue 10 x 15, Médina',        'Dakar',      FALSE, 5),
(3, 'Avenue Cheikh Anta Diop',    'Diamniadio', TRUE,  6);

-- 3. Catégories (EF-05, RG-08) -------------------------------
-- Taux de catégorie renseigné seulement sur Téléphones et Vêtements.
INSERT INTO Categorie (idCategorie, nom, tauxCommission, idParent) VALUES
(1, 'Électronique', NULL,   NULL),
(2, 'Téléphones',   0.0800, 1),
(3, 'Ordinateurs',  NULL,   1),
(4, 'Mode',         NULL,   NULL),
(5, 'Vêtements',    0.1200, 4),
(6, 'Maison',       NULL,   NULL);

-- 4. Boutiques (EF-02, EF-03, RG-01, RG-08) ------------------
INSERT INTO Boutique (idBoutique, nom, description, coordonneesReversement, statut, tauxCommission, idUtilisateur) VALUES
(1, 'Awa Tech & Mode',     'Téléphones et vêtements traditionnels',  'WAVE 770000002',   'VALIDEE',    NULL,   2);
-- 5. Deux autres boutiques pour tester les commandes multi-vendeurs
INSERT INTO Boutique (idBoutique, nom, description, coordonneesReversement, statut, tauxCommission, idUtilisateur) VALUES
(2, 'Moussa Informatique', 'Accessoires et informatique', 'WAVE 770000003', 'VALIDEE', NULL, 3),
(3, 'Fatou Maison', 'Articles pour la maison', 'WAVE 770000004', 'VALIDEE', NULL, 4);

-- 6. Produits de démonstration
INSERT INTO Produit (idProduit, nom, description, marque, idCategorie) VALUES
(1, 'Telephone simple', 'Téléphone de démonstration', 'Nokia', 2),
(2, 'Chemise classique', 'Chemise de démonstration', 'Local', 5),
(3, 'Lampe de bureau', 'Lampe de démonstration', 'Maison+', 6);

-- 7. Offres de trois vendeurs différents
INSERT INTO Offre (idOffre, prix, stockPhysique, stockReserve, seuilAlerte, etat, active, idProduit, idBoutique) VALUES
(1, 45000.00, 10, 0, 2, 'NEUF', TRUE, 1, 1),
(2, 12000.00, 15, 0, 3, 'NEUF', TRUE, 2, 2),
(3, 8500.00, 8, 0, 2, 'NEUF', TRUE, 3, 3);

INSERT INTO MouvementStock (typeMouvement, quantite, dateMouvement, idOffre) VALUES
('ENTREE', 10, NOW(), 1),
('ENTREE', 15, NOW(), 2),
('ENTREE', 8, NOW(), 3);
