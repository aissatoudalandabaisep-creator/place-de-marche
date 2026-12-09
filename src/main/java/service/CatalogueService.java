package service;

import dao.BoutiqueDao;
import dao.CategorieDao;
import dao.MouvementStockDao;
import dao.OffreDao;
import dao.ProduitDao;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import modele.AccesRefuseException;
import modele.Boutique;
import modele.Categorie;
import modele.EtatOffre;
import modele.MouvementStock;
import modele.Offre;
import modele.Produit;
import modele.Role;
import modele.TypeMouvement;
import modele.ValidationException;
import util.Session;

/** Modules B : categories (EF-05), produits (EF-06), offres (EF-07, EF-08), avec RG-01, RG-02, RG-15. */
public class CatalogueService {

    private final Transaction tx;
    private final BoutiqueDao boutiques;
    private final CategorieDao categories;
    private final ProduitDao produits;
    private final OffreDao offres;
    private final MouvementStockDao mouvements;

    public CatalogueService(Transaction tx, BoutiqueDao boutiques, CategorieDao categories,
                            ProduitDao produits, OffreDao offres, MouvementStockDao mouvements) {
        this.tx = tx;
        this.boutiques = boutiques;
        this.categories = categories;
        this.produits = produits;
        this.offres = offres;
        this.mouvements = mouvements;
    }

    /** EF-05 : arbre de categories gere par l'administrateur. taux : taux de commission propre, ou null. */
    public Categorie creerCategorie(String nom, Long parentId, BigDecimal taux) {
        Session.exigerRole(Role.ADMIN);
        if (nom == null || nom.isBlank()) throw new ValidationException("nom", "Le nom de la categorie est obligatoire");
        if (taux != null && (taux.signum() < 0 || taux.compareTo(BigDecimal.ONE) > 0)) {
            throw new ValidationException("taux", "Le taux doit etre compris entre 0 et 1");
        }
        return tx.executer(c -> {
            if (parentId != null && categories.trouverParId(c, parentId).isEmpty()) {
                throw new ValidationException("parent", "Categorie parente introuvable");
            }
            Categorie cat = new Categorie();
            cat.setNom(nom.trim());
            cat.setParentId(parentId);
            cat.setTauxCommission(taux);
            categories.creer(c, cat);
            return cat;
        });
    }

    public List<Categorie> categories() {
        return tx.executer(c -> categories.toutes(c));
    }

    /** EF-06 : fiche produit (nom, description, marque, categorie, attributs). */
    public Produit creerProduit(long categorieId, String nom, String description, String marque, Map<String, String> attributs) {
        Session.exigerRole(Role.VENDEUR, Role.ADMIN);
        if (nom == null || nom.isBlank()) throw new ValidationException("nom", "Le nom du produit est obligatoire");
        return tx.executer(c -> {
            if (categories.trouverParId(c, categorieId).isEmpty()) {
                throw new ValidationException("categorie", "Categorie introuvable");
            }
            Produit p = new Produit();
            p.setCategorieId(categorieId);
            p.setNom(nom.trim());
            p.setDescription(description);
            p.setMarque(marque);
            if (attributs != null) p.getAttributs().putAll(attributs);
            produits.creer(c, p);
            return p;
        });
    }

    /**
     * EF-07 : le vendeur publie son offre sur un produit existant.
     * RG-01 : boutique VALIDEE obligatoire. RG-02 : une seule offre par produit, vendeur et etat.
     */
    public Offre publierOffre(long produitId, BigDecimal prix, EtatOffre etat, int stockInitial, int seuilAlerte) {
        if (prix == null || prix.signum() <= 0) throw new ValidationException("prix", "Le prix doit etre superieur a zero");
        if (etat == null) throw new ValidationException("etat", "L'etat est obligatoire");
        if (stockInitial < 0) throw new ValidationException("stock", "Le stock ne peut pas etre negatif");
        if (seuilAlerte < 0) throw new ValidationException("seuil", "Le seuil d'alerte ne peut pas etre negatif");
        return tx.executer(c -> {
            Boutique b = Autorisations.boutiqueDuVendeur(boutiques, c);
            if (!b.peutPublier()) throw new AccesRefuseException("Votre boutique n'est pas validee : publication impossible");
            if (produits.trouverParId(c, produitId).isEmpty()) throw new ValidationException("produit", "Produit introuvable");
            if (offres.trouverParProduitBoutiqueEtat(c, produitId, b.getId(), etat).isPresent()) {
                throw new ValidationException("etat", "Vous avez deja une offre " + etat + " pour ce produit");
            }
            Offre o = new Offre();
            o.setProduitId(produitId);
            o.setBoutiqueId(b.getId());
            o.setPrix(prix);
            o.setEtat(etat);
            o.setStockPhysique(stockInitial);
            o.setSeuilAlerte(seuilAlerte);
            o.setActive(true);
            offres.creer(c, o);
            if (stockInitial > 0) {
                MouvementStock m = new MouvementStock();
                m.setOffreId(o.getId());
                m.setType(TypeMouvement.ENTREE);
                m.setQuantite(stockInitial);
                mouvements.enregistrer(c, m);
            }
            return o;
        });
    }

    /** EF-08 : activation ; une boutique non validee ne peut pas reactiver ses offres (RG-01). */
    public void activerOffre(long offreId) {
        tx.executer(c -> {
            Boutique b = Autorisations.boutiqueDuVendeur(boutiques, c);
            Offre o = Autorisations.offreDuVendeur(offres, b, c, offreId);
            if (!b.peutPublier()) throw new AccesRefuseException("Votre boutique n'est pas validee : activation impossible");
            offres.changerActive(c, o.getId(), true);
            return null;
        });
    }

    public void desactiverOffre(long offreId) {
        tx.executer(c -> {
            Boutique b = Autorisations.boutiqueDuVendeur(boutiques, c);
            Offre o = Autorisations.offreDuVendeur(offres, b, c, offreId);
            offres.changerActive(c, o.getId(), false);
            return null;
        });
    }

    /** Modification du prix : n'affecte pas les commandes deja passees (RG-05, prix fige dans la ligne de commande). */
    public void modifierPrix(long offreId, BigDecimal nouveauPrix) {
        if (nouveauPrix == null || nouveauPrix.signum() <= 0) {
            throw new ValidationException("prix", "Le prix doit etre superieur a zero");
        }
        tx.executer(c -> {
            Boutique b = Autorisations.boutiqueDuVendeur(boutiques, c);
            Offre o = Autorisations.offreDuVendeur(offres, b, c, offreId);
            offres.changerPrix(c, o.getId(), nouveauPrix);
            return null;
        });
    }

    public List<Offre> mesOffres() {
        return tx.executer(c -> {
            Boutique b = Autorisations.boutiqueDuVendeur(boutiques, c);
            return offres.listerParBoutique(c, b.getId());
        });
    }
}
