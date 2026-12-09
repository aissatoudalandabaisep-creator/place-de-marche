package service;

import dao.*;
import java.math.BigDecimal;
import java.sql.Connection;
import java.util.*;
import java.util.stream.Collectors;
import modele.*;

/** Faux DAO en memoire pour tester les services sans base de donnees. */
final class Fakes {

    private Fakes() { }

    static final Transaction TX = new Transaction() {
        public <T> T executer(Travail<T> t) { return t.executer(null); }
    };

    static class UtilisateurDaoMem implements UtilisateurDao {
        final Map<Long, Utilisateur> parId = new HashMap<>();
        public long creer(Utilisateur u) { parId.put(u.getId(), u); return u.getId(); }
        public Optional<Utilisateur> trouverParEmail(String e) {
            return parId.values().stream().filter(u -> e.equals(u.getEmail())).findFirst();
        }
        public Optional<Utilisateur> trouverParId(long id) { return Optional.ofNullable(parId.get(id)); }
        public void changerRole(Connection c, long id, Role r) { parId.get(id).setRole(r); }
    }

    static class BoutiqueDaoMem implements BoutiqueDao {
        final Map<Long, Boutique> parId = new HashMap<>();
        long seq = 0;
        public long creer(Connection c, Boutique b) { b.setId(++seq); parId.put(b.getId(), b); return seq; }
        public Optional<Boutique> trouverParId(Connection c, long id) { return Optional.ofNullable(parId.get(id)); }
        public Optional<Boutique> trouverParProprietaire(Connection c, long uid) {
            return parId.values().stream().filter(b -> b.getProprietaireId() == uid).findFirst();
        }
        public List<Boutique> listerParStatut(Connection c, StatutBoutique s) {
            return parId.values().stream().filter(b -> b.getStatut() == s).collect(Collectors.toList());
        }
        public void changerStatut(Connection c, long id, StatutBoutique s) { parId.get(id).setStatut(s); }
    }

    static class CategorieDaoMem implements CategorieDao {
        final Map<Long, Categorie> parId = new HashMap<>();
        long seq = 0;
        public long creer(Connection c, Categorie k) { k.setId(++seq); parId.put(k.getId(), k); return seq; }
        public Optional<Categorie> trouverParId(Connection c, long id) { return Optional.ofNullable(parId.get(id)); }
        public List<Categorie> toutes(Connection c) { return new ArrayList<>(parId.values()); }
    }

    static class ProduitDaoMem implements ProduitDao {
        final Map<Long, Produit> parId = new HashMap<>();
        long seq = 0;
        public long creer(Connection c, Produit p) { p.setId(++seq); parId.put(p.getId(), p); return seq; }
        public Optional<Produit> trouverParId(Connection c, long id) { return Optional.ofNullable(parId.get(id)); }
    }

    static class OffreDaoMem implements OffreDao {
        final Map<Long, Offre> parId = new HashMap<>();
        long seq = 0;
        boolean forcerConflit = false;
        public long creer(Connection c, Offre o) { o.setId(++seq); parId.put(o.getId(), o); return seq; }
        public Optional<Offre> trouverParId(Connection c, long id) { return Optional.ofNullable(parId.get(id)); }
        public Optional<Offre> trouverParProduitBoutiqueEtat(Connection c, long p, long b, EtatOffre e) {
            return parId.values().stream()
                    .filter(o -> o.getProduitId() == p && o.getBoutiqueId() == b && o.getEtat() == e).findFirst();
        }
        public List<Offre> listerParBoutique(Connection c, long b) {
            return parId.values().stream().filter(o -> o.getBoutiqueId() == b).collect(Collectors.toList());
        }
        public void changerPrix(Connection c, long id, BigDecimal prix) { parId.get(id).setPrix(prix); }
        public void changerActive(Connection c, long id, boolean a) { parId.get(id).setActive(a); }
        public int desactiverToutesDeBoutique(Connection c, long b) {
            int n = 0;
            for (Offre o : parId.values()) if (o.getBoutiqueId() == b && o.isActive()) { o.setActive(false); n++; }
            return n;
        }
        public boolean mettreAJourStock(Connection c, Offre o) {
            if (forcerConflit) return false;
            o.setVersion(o.getVersion() + 1);
            return true;
        }
    }

    static class MouvementDaoMem implements MouvementStockDao {
        final List<MouvementStock> liste = new ArrayList<>();
        public void enregistrer(Connection c, MouvementStock m) { liste.add(m); }
        public List<MouvementStock> listerParOffre(Connection c, long id) {
            return liste.stream().filter(m -> m.getOffreId() == id).collect(Collectors.toList());
        }
    }
}
