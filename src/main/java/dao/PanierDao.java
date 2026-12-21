package dao;

import java.sql.Connection;
import modele.Panier;

public interface PanierDao {
    /** Panier du client (cree s'il n'existe pas) ; les prix des lignes viennent d'une jointure avec l'offre (une seule requete). */
    Panier trouverOuCreer(Connection c, long clientId);
    /** Ajoute la ligne ou remplace sa quantite. */
    void definirQuantite(Connection c, long panierId, long offreId, int quantite);
    void retirer(Connection c, long panierId, long offreId);
    void vider(Connection c, long panierId);
}
