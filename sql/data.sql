-- Donnees de test : a charger APRES schema.sql
USE place_marche;

-- Compte administrateur : admin@marche.sn / mot de passe : admin1234
INSERT INTO utilisateur (nom, email, mot_de_passe_hash, telephone, role)
VALUES ('Administrateur', 'admin@marche.sn',
        '120000:1ChTF5lH9LUbMbZYQeMbMA==:Gk7U+BaPsK1+uoDofT/CA10JjOA6qLoAeyeu8lD0KEE=',
        '770000001', 'ADMIN');

-- Arbre de categories (EF-05)
INSERT INTO categorie (id, parent_id, nom, taux_commission) VALUES
  (1, NULL, 'Mode et textile', NULL),
  (2, 1, 'Tissus', NULL),
  (3, 1, 'Accessoires', 0.0800),
  (4, NULL, 'Electronique', 0.0500),
  (5, 4, 'Telephones', NULL),
  (6, NULL, 'Maison', NULL);
