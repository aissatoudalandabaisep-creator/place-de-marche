package dao;

import java.sql.Connection;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.math.BigDecimal;
import modele.Commande;
import modele.Releve;
import modele.SousCommande;
import modele.StatutCommande;
import modele.StatutSousCommande;

public interface CommandeDao {
    /** Insere la commande, ses sous-commandes et leurs lignes (ecritures groupees) ; renseigne les identifiants. */
    long creer(Connection c, Commande commande);
    /** Commande complete (sous-commandes et lignes) en 3 requetes, sans N+1. */
    Optional<Commande> trouverParId(Connection c, long id);
    /** Historique du client, plus recent d'abord, pagine en SQL (LIMIT/OFFSET). Sans le detail des lignes. */
    List<Commande> listerParClient(Connection c, long clientId, int limite, int decalage);
    /** Sous-commandes d'une boutique avec leurs lignes, plus recent d'abord, paginees en SQL. */
    List<SousCommande> listerSousCommandesParBoutique(Connection c, long boutiqueId, int limite, int decalage);
    /** RG-06 : identifiants des commandes non payees creees avant la date donnee. */
    List<Long> listerExpirees(Connection c, LocalDateTime avant);
    /** Meme chose que trouverParId mais avec SELECT ... FOR UPDATE sur la commande (serialise les operations concurrentes). */
    Optional<Commande> trouverParIdPourMiseAJour(Connection c, long id);
    Optional<Commande> trouverParSousCommande(Connection c, long sousCommandeId);
    Optional<Commande> trouverParLigne(Connection c, long ligneCommandeId);
    void changerStatutSousCommande(Connection c, long sousCommandeId, StatutSousCommande statut);
    /** EF-23 : agregats sur les sous-commandes payees, en preparation, expediees ou livrees ; boutiqueId null = toute la plateforme. */
    Releve releve(Connection c, Long boutiqueId, LocalDateTime debut, LocalDateTime finExclue);
    void changerStatut(Connection c, long commandeId, StatutCommande statut);
    void changerStatutSousCommandes(Connection c, long commandeId, StatutSousCommande statut);
}
