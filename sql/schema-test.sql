CREATE DATABASE IF NOT EXISTS marche_test CHARACTER SET utf8mb4;
USE marche_test;

-- 1. Tables sans dépendance
CREATE TABLE Utilisateur (
    idUtilisateur  BIGINT PRIMARY KEY AUTO_INCREMENT,
    nom            VARCHAR(100) NOT NULL,
    email          VARCHAR(150) NOT NULL UNIQUE,          -- EF-01
    motDePasseHash VARCHAR(255) NOT NULL,                 -- RG-15
    sel            VARCHAR(100) NOT NULL,
    telephone      VARCHAR(30),
    role           VARCHAR(20)  NOT NULL                  -- CLIENT, VENDEUR, ADMIN
);

CREATE TABLE Categorie (
    idCategorie    BIGINT PRIMARY KEY AUTO_INCREMENT,
    nom            VARCHAR(100) NOT NULL,
    tauxCommission DECIMAL(5,4),                          -- RG-08 (optionnel)
    idParent       BIGINT,                                -- auto-association
    FOREIGN KEY (idParent) REFERENCES Categorie(idCategorie)
);

CREATE TABLE ParametrePlateforme (
    idParametre          INT PRIMARY KEY AUTO_INCREMENT,
    tauxCommissionDefaut DECIMAL(5,4) NOT NULL DEFAULT 0.1000   -- RG-08 : 10 %
);
INSERT INTO ParametrePlateforme (tauxCommissionDefaut) VALUES (0.1000);

-- 2. Comptes, boutiques, produits
CREATE TABLE Adresse (
    idAdresse     BIGINT PRIMARY KEY AUTO_INCREMENT,
    rue           VARCHAR(150) NOT NULL,
    ville         VARCHAR(100) NOT NULL,
    parDefaut     BOOLEAN NOT NULL DEFAULT FALSE,
    idUtilisateur BIGINT NOT NULL,
    FOREIGN KEY (idUtilisateur) REFERENCES Utilisateur(idUtilisateur) ON DELETE CASCADE
);

CREATE TABLE Boutique (
    idBoutique             BIGINT PRIMARY KEY AUTO_INCREMENT,
    nom                    VARCHAR(100) NOT NULL,
    description            TEXT,
    coordonneesReversement VARCHAR(150),
    statut                 VARCHAR(20) NOT NULL DEFAULT 'EN_ATTENTE',   -- RG-01
    tauxCommission         DECIMAL(5,4),                                -- RG-08 (optionnel)
    idUtilisateur          BIGINT NOT NULL UNIQUE,                      -- 0..1 boutique par utilisateur
    FOREIGN KEY (idUtilisateur) REFERENCES Utilisateur(idUtilisateur)
);

CREATE TABLE Produit (
    idProduit   BIGINT PRIMARY KEY AUTO_INCREMENT,
    nom         VARCHAR(150) NOT NULL,
    description TEXT,
    marque      VARCHAR(100),
    idCategorie BIGINT NOT NULL,
    FOREIGN KEY (idCategorie) REFERENCES Categorie(idCategorie)
);

CREATE TABLE AttributProduit (
    idAttribut BIGINT PRIMARY KEY AUTO_INCREMENT,
    nom        VARCHAR(50)  NOT NULL,                     -- couleur, taille...
    valeur     VARCHAR(100) NOT NULL,
    idProduit  BIGINT NOT NULL,
    FOREIGN KEY (idProduit) REFERENCES Produit(idProduit) ON DELETE CASCADE
);

-- 3. Offres et stock
CREATE TABLE Offre (
    idOffre       BIGINT PRIMARY KEY AUTO_INCREMENT,
    prix          DECIMAL(12,2) NOT NULL,                 -- RG-09
    stockPhysique INT NOT NULL DEFAULT 0,
    stockReserve  INT NOT NULL DEFAULT 0,
    seuilAlerte   INT NOT NULL DEFAULT 0,                 -- EF-15
    etat          VARCHAR(20) NOT NULL,                   -- NEUF, OCCASION
    active        BOOLEAN NOT NULL DEFAULT TRUE,          -- EF-08
    version       INT NOT NULL DEFAULT 0,                 -- RG-07
    idProduit     BIGINT NOT NULL,
    idBoutique    BIGINT NOT NULL,
    UNIQUE (idProduit, idBoutique, etat),                 -- RG-02
    CHECK (stockReserve >= 0 AND stockReserve <= stockPhysique),   -- RG-03
    FOREIGN KEY (idProduit)  REFERENCES Produit(idProduit),
    FOREIGN KEY (idBoutique) REFERENCES Boutique(idBoutique)
);

CREATE TABLE MouvementStock (
    idMouvement     BIGINT PRIMARY KEY AUTO_INCREMENT,
    typeMouvement   VARCHAR(20) NOT NULL,                 -- ENTREE, SORTIE, RESERVATION, LIBERATION, AJUSTEMENT, RETOUR
    quantite        INT NOT NULL,
    dateMouvement   DATETIME NOT NULL,
    idOffre         BIGINT NOT NULL,
    FOREIGN KEY (idOffre) REFERENCES Offre(idOffre) ON DELETE CASCADE
);

-- 4. Panier
CREATE TABLE Panier (
    idPanier      BIGINT PRIMARY KEY AUTO_INCREMENT,
    idUtilisateur BIGINT NOT NULL UNIQUE,
    FOREIGN KEY (idUtilisateur) REFERENCES Utilisateur(idUtilisateur)
);

CREATE TABLE LignePanier (
    idPanier BIGINT NOT NULL,
    idOffre  BIGINT NOT NULL,
    quantite INT NOT NULL CHECK (quantite > 0),
    PRIMARY KEY (idPanier, idOffre),
    FOREIGN KEY (idPanier) REFERENCES Panier(idPanier) ON DELETE CASCADE,
    FOREIGN KEY (idOffre)  REFERENCES Offre(idOffre)
);

-- 5. Commandes
CREATE TABLE Commande (
    idCommande   BIGINT PRIMARY KEY AUTO_INCREMENT,
    dateCreation DATETIME NOT NULL,                       -- RG-06 (expiration 15 min)
    statut       VARCHAR(20) NOT NULL DEFAULT 'EN_ATTENTE',   -- EN_ATTENTE, PAYEE, LIVREE, ANNULEE, EXPIREE, REMBOURSEE
    total        DECIMAL(12,2) NOT NULL,
    idClient     BIGINT NOT NULL,
    idAdresse    BIGINT NOT NULL,
    FOREIGN KEY (idClient)  REFERENCES Utilisateur(idUtilisateur),
    FOREIGN KEY (idAdresse) REFERENCES Adresse(idAdresse)
);

CREATE TABLE SousCommande (
    idSousCommande BIGINT PRIMARY KEY AUTO_INCREMENT,
    statut         VARCHAR(20) NOT NULL DEFAULT 'EN_ATTENTE',   -- EN_ATTENTE, PAYEE, LIVREE, ANNULEE, EXPIREE, REMBOURSEE
    sousTotal      DECIMAL(12,2) NOT NULL,
    commission     DECIMAL(12,2) NOT NULL,
    netVendeur     DECIMAL(12,2) NOT NULL,
    idCommande     BIGINT NOT NULL,
    idBoutique     BIGINT NOT NULL,
    FOREIGN KEY (idCommande) REFERENCES Commande(idCommande) ON DELETE CASCADE,
    FOREIGN KEY (idBoutique) REFERENCES Boutique(idBoutique)
);

CREATE TABLE LigneCommande (
    idLigne        BIGINT PRIMARY KEY AUTO_INCREMENT,
    quantite       INT NOT NULL CHECK (quantite > 0),
    prixUnitaire   DECIMAL(12,2) NOT NULL,                -- figé, RG-05
    tauxCommission DECIMAL(5,4)  NOT NULL,                -- figé, RG-08
    idSousCommande BIGINT NOT NULL,
    idOffre        BIGINT NOT NULL,
    FOREIGN KEY (idSousCommande) REFERENCES SousCommande(idSousCommande) ON DELETE CASCADE,
    FOREIGN KEY (idOffre)        REFERENCES Offre(idOffre)
);

-- 6. Paiement, livraison, avis
CREATE TABLE Paiement (
    idPaiement    BIGINT PRIMARY KEY AUTO_INCREMENT,
    idTransaction VARCHAR(100) NOT NULL UNIQUE,           -- RG-10
    montant       DECIMAL(12,2) NOT NULL,
    statut        VARCHAR(20) NOT NULL,
    datePaiement  DATETIME NOT NULL,
    idCommande    BIGINT NOT NULL,
    FOREIGN KEY (idCommande) REFERENCES Commande(idCommande)
);

CREATE TABLE Remboursement (
    idRemboursement   BIGINT PRIMARY KEY AUTO_INCREMENT,
    montant           DECIMAL(12,2) NOT NULL,
    dateRemboursement DATETIME NOT NULL,
    idPaiement        BIGINT NOT NULL UNIQUE,             -- 0..1 par paiement
    FOREIGN KEY (idPaiement) REFERENCES Paiement(idPaiement)
);

CREATE TABLE Expedition (
    idExpedition   BIGINT PRIMARY KEY AUTO_INCREMENT,
    transporteur   VARCHAR(100) NOT NULL,
    numeroSuivi    VARCHAR(100) NOT NULL,
    idSousCommande BIGINT NOT NULL UNIQUE,                -- 0..1 par sous-commande
    FOREIGN KEY (idSousCommande) REFERENCES SousCommande(idSousCommande)
);

CREATE TABLE EvenementSuivi (
    idEvenement    BIGINT PRIMARY KEY AUTO_INCREMENT,
    typeEvenement  VARCHAR(20) NOT NULL,                  -- PREPAREE, EXPEDIEE, EN_TRANSIT, LIVREE
    dateHeure      DATETIME NOT NULL,
    idExpedition   BIGINT NOT NULL,
    FOREIGN KEY (idExpedition) REFERENCES Expedition(idExpedition) ON DELETE CASCADE
);

CREATE TABLE Avis (
    idAvis        BIGINT PRIMARY KEY AUTO_INCREMENT,
    note          INT NOT NULL CHECK (note BETWEEN 1 AND 5),
    commentaire   TEXT,
    dateAvis      DATE NOT NULL,
    idLigne       BIGINT NOT NULL UNIQUE,                 -- un avis par ligne, RG-14
    idUtilisateur BIGINT NOT NULL,
    FOREIGN KEY (idLigne)       REFERENCES LigneCommande(idLigne),
    FOREIGN KEY (idUtilisateur) REFERENCES Utilisateur(idUtilisateur)
);
-- Index utilisés pour accélérer la recherche et l'affichage des commandes.
CREATE INDEX idx_offre_recherche ON Offre (active, idBoutique, idProduit, etat, prix);
CREATE INDEX idx_commande_client ON Commande (idClient, statut, dateCreation);
CREATE INDEX idx_commande_expiration ON Commande (statut, dateCreation);
CREATE INDEX idx_souscommande_boutique ON SousCommande (idBoutique, statut);
CREATE INDEX idx_evenement_expedition ON EvenementSuivi (idExpedition, dateHeure);
