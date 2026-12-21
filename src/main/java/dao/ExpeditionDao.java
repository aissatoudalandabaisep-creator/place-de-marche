package dao;

import java.sql.Connection;
import java.util.List;
import java.util.Optional;
import modele.EvenementSuivi;
import modele.Expedition;

public interface ExpeditionDao {
    /** Insere l'expedition et ses evenements de depart. */
    long creer(Connection c, Expedition e);
    /** Expedition d'une sous-commande avec son historique de suivi (2 requetes). */
    Optional<Expedition> trouverParSousCommande(Connection c, long sousCommandeId);
    void ajouterEvenement(Connection c, EvenementSuivi ev);
    /** Expeditions dont la sous-commande est EXPEDIEE (colis encore en route). */
    List<Expedition> listerEnCours(Connection c);
}
