package service;

import dao.OffreDao;
import dao.PanierDao;
import modele.Offre;
import modele.Panier;
import modele.Role;
import modele.StockInsuffisantException;
import modele.Utilisateur;
import modele.ValidationException;
import util.Session;

/** EF-16 : le client gere son panier, qui peut contenir des offres de plusieurs vendeurs. RG-04. */
public class PanierService {

    private final Transaction tx;
    private final PanierDao paniers;
    private final OffreDao offres;

    public PanierService(Transaction tx, PanierDao paniers, OffreDao offres) {
        this.tx = tx;
        this.paniers = paniers;
        this.offres = offres;
    }

    public Panier voir() {
        Utilisateur u = client();
        return tx.executer(c -> paniers.trouverOuCreer(c, u.getId()));
    }

    /** RG-04 : la quantite totale d'une offre dans le panier ne peut pas depasser son stock disponible. */
    public Panier ajouter(long offreId, int quantite) {
        if (quantite <= 0) throw new ValidationException("quantite", "La quantite doit etre positive");
        Utilisateur u = client();
        return tx.executer(c -> {
            Offre o = offreDisponible(c, offreId);
            Panier p = paniers.trouverOuCreer(c, u.getId());
            int total = quantiteDans(p, offreId) + quantite;
            verifierStock(o, total);
            paniers.definirQuantite(c, p.getId(), offreId, total);
            return paniers.trouverOuCreer(c, u.getId());
        });
    }

    /** Remplace la quantite ; 0 retire la ligne. */
    public Panier modifier(long offreId, int quantite) {
        if (quantite < 0) throw new ValidationException("quantite", "La quantite ne peut pas etre negative");
        if (quantite == 0) return retirer(offreId);
        Utilisateur u = client();
        return tx.executer(c -> {
            Offre o = offreDisponible(c, offreId);
            verifierStock(o, quantite);
            Panier p = paniers.trouverOuCreer(c, u.getId());
            paniers.definirQuantite(c, p.getId(), offreId, quantite);
            return paniers.trouverOuCreer(c, u.getId());
        });
    }

    public Panier retirer(long offreId) {
        Utilisateur u = client();
        return tx.executer(c -> {
            Panier p = paniers.trouverOuCreer(c, u.getId());
            paniers.retirer(c, p.getId(), offreId);
            return paniers.trouverOuCreer(c, u.getId());
        });
    }

    private Utilisateur client() { return Session.exigerRole(Role.CLIENT, Role.VENDEUR); }

    private Offre offreDisponible(java.sql.Connection c, long offreId) {
        Offre o = offres.trouverParId(c, offreId).orElseThrow(() -> new ValidationException("offre", "Offre introuvable"));
        if (!o.isActive()) throw new ValidationException("offre", "Cette offre n'est plus disponible");
        return o;
    }

    private void verifierStock(Offre o, int quantiteDemandee) {
        if (quantiteDemandee > o.stockDisponible()) {
            throw new StockInsuffisantException("Stock insuffisant : " + o.stockDisponible() + " disponible(s)");
        }
    }

    private int quantiteDans(Panier p, long offreId) {
        return p.getLignes().stream().filter(l -> l.getOffreId() == offreId).mapToInt(l -> l.getQuantite()).sum();
    }
}
