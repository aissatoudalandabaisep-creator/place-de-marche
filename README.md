# Place de marché

## Présentation du projet

Place de marché est une application Java destinée à la gestion d'une plateforme de vente en ligne mettant en relation des vendeurs et des acheteurs.

Le projet permet de gérer les utilisateurs, les boutiques, les produits, les offres commerciales et les stocks.

## Fonctionnalités principales

- Gestion des comptes utilisateurs.
- Gestion des boutiques et des vendeurs.
- Gestion des catégories de produits.
- Gestion des produits et des offres.
- Gestion des stocks et des mouvements de stock.
- Gestion des paniers et des commandes.
- Gestion des paiements et des expéditions.
- Gestion des avis clients.
- Gestion des rôles et des autorisations.

## Technologies utilisées

- Java 17
- Maven
- MySQL / MariaDB
- JDBC
- JUnit 5

## Structure du projet

```text
src/
 └── main/
     ├── java/
     │   ├── dao/
     │   ├── modele/
     │   ├── service/
     │   ├── ui/
     │   └── util/
     └── resources/
         └── config.properties

sql/
 ├── schema.sql
 └── data.sql
```

## Installation

1. Cloner le dépôt GitHub.
2. Créer la base de données `place_marche`.
3. Exécuter `sql/schema.sql`.
4. Exécuter `sql/data.sql`.
5. Configurer la connexion à la base dans `src/main/resources/config.properties`.
6. Compiler le projet avec Maven :

```bash
mvn clean compile
```

## Exécution

Pour lancer le scénario de démonstration :

```bash
mvn exec:java
```

## Compte administrateur de test

- Email : admin@marche.sn
- Mot de passe : admin1234

## État du projet

Le projet dispose actuellement d'une architecture Java organisée en couches. L'interface graphique reste à développer.

---

Projet réalisé dans le cadre d'un travail collaboratif.
