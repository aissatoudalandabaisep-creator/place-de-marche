package dao;

import java.math.BigDecimal;
import java.sql.Connection;
import java.util.List;
import java.util.Optional;
import modele.EtatOffre;
import modele.Offre;

public interface OffreDao {
    long creer(Connection c, Offre offre);
    Optional<Offre> trouverParId(Connection c, long id);
    /** RG-07 (verrouillage pessimiste) : SELECT ... FOR UPDATE, a utiliser dans une transaction. */
    Optional<Offre> trouverParIdPourMiseAJour(Connection c, long id);
    Optional<Offre> trouverParProduitBoutiqueEtat(Connection c, long produitId, long boutiqueId, EtatOffre etat);
    List<Offre> listerParBoutique(Connection c, long boutiqueId);
    void changerPrix(Connection c, long id, BigDecimal prix);
    void changerActive(Connection c, long id, boolean active);
    /** RG-01 : desactive toutes les offres d'une boutique ; renvoie le nombre d'offres touchees. */
    int desactiverToutesDeBoutique(Connection c, long boutiqueId);
    /**
     * Verrouillage optimiste (RG-07) : UPDATE ... WHERE id = ? AND version = ?.
     * Renvoie false si l'offre a ete modifiee entre-temps ; incremente offre.version en cas de succes.
     */
    boolean mettreAJourStock(Connection c, Offre offre);
}
