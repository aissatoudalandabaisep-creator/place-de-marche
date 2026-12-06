-- Place de marché multi-vendeurs — schéma MySQL 8
DROP DATABASE IF EXISTS place_marche;
CREATE DATABASE place_marche CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE place_marche;

-- Paramètres globaux (RG-08 : taux par défaut 10 %)
CREATE TABLE parametre (
  cle VARCHAR(50) PRIMARY KEY,
  valeur VARCHAR(100) NOT NULL
) ENGINE=InnoDB;
INSERT INTO parametre VALUES ('commission_defaut', '0.10');

-- EF-01, RG-15
CREATE TABLE utilisateur (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  nom VARCHAR(100) NOT NULL,
  email VARCHAR(150) NOT NULL UNIQUE,
  mot_de_passe_hash VARCHAR(255) NOT NULL,   -- PBKDF2 : sel + hash
  telephone VARCHAR(30),
  role ENUM('CLIENT','VENDEUR','ADMIN') NOT NULL DEFAULT 'CLIENT',
  date_creation DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

-- EF-04
CREATE TABLE adresse (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  utilisateur_id BIGINT NOT NULL,
  libelle VARCHAR(60),
  ligne1 VARCHAR(200) NOT NULL,
  ville VARCHAR(80) NOT NULL,
  pays VARCHAR(60) NOT NULL DEFAULT 'Sénégal',
  par_defaut BOOLEAN NOT NULL DEFAULT FALSE,
  FOREIGN KEY (utilisateur_id) REFERENCES utilisateur(id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- EF-02, EF-03, RG-01, RG-08
CREATE TABLE boutique (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  proprietaire_id BIGINT NOT NULL UNIQUE,
  nom VARCHAR(120) NOT NULL,
  description TEXT,
  coordonnees_reversement VARCHAR(200) NOT NULL,
  statut ENUM('EN_ATTENTE','VALIDEE','SUSPENDUE') NOT NULL DEFAULT 'EN_ATTENTE',
  taux_commission DECIMAL(5,4) NULL,          -- taux propre au vendeur (NULL = aucun)
  FOREIGN KEY (proprietaire_id) REFERENCES utilisateur(id)
) ENGINE=InnoDB;

-- EF-05 : arbre (auto-association)
CREATE TABLE categorie (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  parent_id BIGINT NULL,
  nom VARCHAR(100) NOT NULL,
  taux_commission DECIMAL(5,4) NULL,
  FOREIGN KEY (parent_id) REFERENCES categorie(id)
) ENGINE=InnoDB;

-- EF-06
CREATE TABLE produit (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  categorie_id BIGINT NOT NULL,
  nom VARCHAR(200) NOT NULL,
  description TEXT,
  marque VARCHAR(100),
  date_creation DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (categorie_id) REFERENCES categorie(id),
  INDEX idx_produit_cat_marque (categorie_id, marque),
  FULLTEXT INDEX ft_produit (nom, description)       -- EF-09
) ENGINE=InnoDB;

-- Attributs (couleur, taille, matière…) : clé/valeur, facettes EF-10/11
CREATE TABLE produit_attribut (
  produit_id BIGINT NOT NULL,
  nom VARCHAR(50) NOT NULL,
  valeur VARCHAR(100) NOT NULL,
  PRIMARY KEY (produit_id, nom),
  FOREIGN KEY (produit_id) REFERENCES produit(id) ON DELETE CASCADE,
  INDEX idx_attr_facette (nom, valeur, produit_id)
) ENGINE=InnoDB;

-- EF-07, EF-08, RG-02, RG-03, RG-07
CREATE TABLE offre (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  produit_id BIGINT NOT NULL,
  boutique_id BIGINT NOT NULL,
  prix DECIMAL(12,2) NOT NULL CHECK (prix >= 0),
  etat ENUM('NEUF','OCCASION') NOT NULL,
  stock_physique INT NOT NULL DEFAULT 0 CHECK (stock_physique >= 0),
  stock_reserve INT NOT NULL DEFAULT 0 CHECK (stock_reserve >= 0),
  seuil_alerte INT NOT NULL DEFAULT 5,
  active BOOLEAN NOT NULL DEFAULT TRUE,
  version INT NOT NULL DEFAULT 0,             -- verrouillage optimiste (RG-07)
  CONSTRAINT chk_stock CHECK (stock_reserve <= stock_physique),
  UNIQUE KEY uq_offre (produit_id, boutique_id, etat),   -- RG-02
  FOREIGN KEY (produit_id) REFERENCES produit(id),
  FOREIGN KEY (boutique_id) REFERENCES boutique(id),
  INDEX idx_offre_filtre (active, prix),
  INDEX idx_offre_boutique (boutique_id, active)
) ENGINE=InnoDB;

-- EF-13
CREATE TABLE mouvement_stock (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  offre_id BIGINT NOT NULL,
  type ENUM('ENTREE','SORTIE','RESERVATION','LIBERATION','AJUSTEMENT') NOT NULL,
  quantite INT NOT NULL,
  date_mouvement DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (offre_id) REFERENCES offre(id),
  INDEX idx_mvt_offre (offre_id, date_mouvement)
) ENGINE=InnoDB;

-- EF-16
CREATE TABLE panier (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  client_id BIGINT NOT NULL UNIQUE,
  FOREIGN KEY (client_id) REFERENCES utilisateur(id)
) ENGINE=InnoDB;

CREATE TABLE ligne_panier (
  panier_id BIGINT NOT NULL,
  offre_id BIGINT NOT NULL,
  quantite INT NOT NULL CHECK (quantite > 0),
  PRIMARY KEY (panier_id, offre_id),
  FOREIGN KEY (panier_id) REFERENCES panier(id) ON DELETE CASCADE,
  FOREIGN KEY (offre_id) REFERENCES offre(id)
) ENGINE=InnoDB;

-- EF-17, RG-06, RG-11, RG-12
CREATE TABLE commande (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  client_id BIGINT NOT NULL,
  adresse_livraison_id BIGINT NOT NULL,
  statut ENUM('EN_ATTENTE_PAIEMENT','PAYEE','EXPIREE','ANNULEE','LIVREE') NOT NULL DEFAULT 'EN_ATTENTE_PAIEMENT',
  total DECIMAL(12,2) NOT NULL,
  date_creation DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (client_id) REFERENCES utilisateur(id),
  FOREIGN KEY (adresse_livraison_id) REFERENCES adresse(id),
  INDEX idx_cmd_client (client_id, date_creation),
  INDEX idx_cmd_expiration (statut, date_creation)       -- RG-06
) ENGINE=InnoDB;

-- Une par vendeur (EF-17), RG-13
CREATE TABLE sous_commande (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  commande_id BIGINT NOT NULL,
  boutique_id BIGINT NOT NULL,
  statut ENUM('EN_ATTENTE','PAYEE','EN_PREPARATION','EXPEDIEE','LIVREE','ANNULEE') NOT NULL DEFAULT 'EN_ATTENTE',
  sous_total DECIMAL(12,2) NOT NULL,
  FOREIGN KEY (commande_id) REFERENCES commande(id) ON DELETE CASCADE,
  FOREIGN KEY (boutique_id) REFERENCES boutique(id),
  INDEX idx_sc_boutique (boutique_id, statut)
) ENGINE=InnoDB;

-- RG-05 (prix figé), RG-09
CREATE TABLE ligne_commande (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  sous_commande_id BIGINT NOT NULL,
  offre_id BIGINT NOT NULL,
  quantite INT NOT NULL CHECK (quantite > 0),
  prix_unitaire DECIMAL(12,2) NOT NULL,
  taux_commission DECIMAL(5,4) NOT NULL,
  commission DECIMAL(12,2) NOT NULL,
  net_vendeur DECIMAL(12,2) NOT NULL,
  FOREIGN KEY (sous_commande_id) REFERENCES sous_commande(id) ON DELETE CASCADE,
  FOREIGN KEY (offre_id) REFERENCES offre(id),
  INDEX idx_lc_offre (offre_id)
) ENGINE=InnoDB;

-- EF-20, EF-21, EF-24, RG-10
CREATE TABLE paiement (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  commande_id BIGINT NOT NULL,
  id_transaction VARCHAR(100) NOT NULL UNIQUE,           -- idempotence (RG-10)
  montant DECIMAL(12,2) NOT NULL,
  statut ENUM('INITIE','REUSSI','ECHOUE','REMBOURSE') NOT NULL,
  date_paiement DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (commande_id) REFERENCES commande(id)
) ENGINE=InnoDB;

-- EF-25, EF-26, EF-27
CREATE TABLE expedition (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  sous_commande_id BIGINT NOT NULL UNIQUE,
  transporteur VARCHAR(80) NOT NULL,
  numero_suivi VARCHAR(80) NOT NULL,
  FOREIGN KEY (sous_commande_id) REFERENCES sous_commande(id)
) ENGINE=InnoDB;

CREATE TABLE evenement_suivi (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  expedition_id BIGINT NOT NULL,
  type ENUM('PREPAREE','EXPEDIEE','EN_TRANSIT','LIVREE','ECHEC') NOT NULL,
  date_evenement DATETIME NOT NULL,
  commentaire VARCHAR(200),
  FOREIGN KEY (expedition_id) REFERENCES expedition(id) ON DELETE CASCADE,
  INDEX idx_evt_exp (expedition_id, date_evenement)
) ENGINE=InnoDB;

-- EF-28, RG-14 : un avis par ligne de commande
CREATE TABLE avis (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  ligne_commande_id BIGINT NOT NULL UNIQUE,
  offre_id BIGINT NOT NULL,
  client_id BIGINT NOT NULL,
  note TINYINT NOT NULL CHECK (note BETWEEN 1 AND 5),
  commentaire TEXT,
  date_avis DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (ligne_commande_id) REFERENCES ligne_commande(id),
  FOREIGN KEY (offre_id) REFERENCES offre(id),
  FOREIGN KEY (client_id) REFERENCES utilisateur(id),
  INDEX idx_avis_offre (offre_id)
) ENGINE=InnoDB;