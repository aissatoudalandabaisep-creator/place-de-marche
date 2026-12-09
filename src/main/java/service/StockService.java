package service;

import dao.BoutiqueDao;
import dao.MouvementStockDao;
import dao.OffreDao;
import java.util.List;
import java.util.function.Consumer;
import modele.Boutique;
import modele.ConflitConcurrenceException;
import modele.MouvementStock;
import modele.Offre;
import modele.TypeMouvement;
import util.Journal;

/**
 * Module D : stock par vendeur. EF-13 : chaque mouvement est historise ; EF-15 : alerte sous le seuil ;
 * RG-03 : jamais de stock negatif ; RG-07 : verrouillage optimiste (colonne version).
 */
public class StockService {

    private final Transaction tx;
    private final BoutiqueDao boutiques;
    private final OffreDao offres;
    private final MouvementStockDao mouvements;

    public StockService(Transaction tx, BoutiqueDao boutiques, OffreDao offres, MouvementStockDao mouvements) {
        this.tx = tx;
        this.boutiques = boutiques;
        this.offres = offres;
        this.mouvements = mouvements;
    }

    public Offre entrer(long offreId, int quantite) {
        return appliquer(offreId, TypeMouvement.ENTREE, o -> o.entrer(quantite));
    }

    public Offre sortir(long offreId, int quantite) {
        return appliquer(offreId, TypeMouvement.SORTIE, o -> o.sortir(quantite));
    }

    /** Inventaire : fixe le stock physique a une valeur donnee. */
    public Offre ajuster(long offreId, int nouveauStock) {
        return appliquer(offreId, TypeMouvement.AJUSTEMENT, o -> o.ajusterA(nouveauStock));
    }

    public List<MouvementStock> historique(long offreId) {
        return tx.executer(c -> {
            Boutique b = Autorisations.boutiqueDuVendeur(boutiques, c);
            Autorisations.offreDuVendeur(offres, b, c, offreId);
            return mouvements.listerParOffre(c, offreId);
        });
    }

    private Offre appliquer(long offreId, TypeMouvement type, Consumer<Offre> operation) {
        Offre resultat = tx.executer(c -> {
            Boutique b = Autorisations.boutiqueDuVendeur(boutiques, c);
            Offre o = Autorisations.offreDuVendeur(offres, b, c, offreId);
            int avant = o.getStockPhysique();
            operation.accept(o);
            int delta = o.getStockPhysique() - avant;
            if (!offres.mettreAJourStock(c, o)) {
                throw new ConflitConcurrenceException("Cette offre vient d'etre modifiee par un autre utilisateur, reessayez");
            }
            MouvementStock m = new MouvementStock();
            m.setOffreId(o.getId());
            m.setType(type);
            m.setQuantite(type == TypeMouvement.AJUSTEMENT ? delta : Math.abs(delta));
            mouvements.enregistrer(c, m);
            return o;
        });
        if (resultat.estSousSeuil()) {
            Journal.alerte("Offre " + resultat.getId() + " sous son seuil d'alerte : "
                    + resultat.stockDisponible() + " disponible(s), seuil " + resultat.getSeuilAlerte());
        }
        return resultat;
    }
}
