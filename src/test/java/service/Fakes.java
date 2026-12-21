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
        public Optional<Offre> trouverParIdPourMiseAJour(Connection c, long id) { return trouverParId(c, id); }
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

    static class AdresseDaoMem implements AdresseDao {
        final Map<Long, Adresse> parId = new HashMap<>();
        long seq = 0;
        public long creer(Connection c, Adresse a) { a.setId(++seq); parId.put(a.getId(), a); return seq; }
        public Optional<Adresse> trouverParId(Connection c, long id) { return Optional.ofNullable(parId.get(id)); }
        public List<Adresse> listerParClient(Connection c, long uid) {
            return parId.values().stream().filter(a -> a.getUtilisateurId() == uid).collect(Collectors.toList());
        }
        public void retirerDefaut(Connection c, long uid) {
            parId.values().stream().filter(a -> a.getUtilisateurId() == uid).forEach(a -> a.setParDefaut(false));
        }
    }

    static class PanierDaoMem implements PanierDao {
        final Map<Long, Panier> parClient = new HashMap<>();
        final OffreDaoMem offres;
        long seq = 0;
        PanierDaoMem(OffreDaoMem offres) { this.offres = offres; }
        public Panier trouverOuCreer(Connection c, long clientId) {
            Panier p = parClient.computeIfAbsent(clientId, id -> {
                Panier n = new Panier();
                n.setId(++seq);
                n.setClientId(id);
                return n;
            });
            for (LignePanier l : p.getLignes()) l.setPrixUnitaire(offres.parId.get(l.getOffreId()).getPrix());
            return p;
        }
        public void definirQuantite(Connection c, long panierId, long offreId, int q) {
            Panier p = parClient.values().stream().filter(x -> x.getId() == panierId).findFirst().get();
            p.getLignes().removeIf(l -> l.getOffreId() == offreId);
            LignePanier l = new LignePanier();
            l.setOffreId(offreId);
            l.setQuantite(q);
            l.setPrixUnitaire(offres.parId.get(offreId).getPrix());
            p.getLignes().add(l);
        }
        public void retirer(Connection c, long panierId, long offreId) {
            parClient.values().stream().filter(x -> x.getId() == panierId)
                    .forEach(p -> p.getLignes().removeIf(l -> l.getOffreId() == offreId));
        }
        public void vider(Connection c, long panierId) {
            parClient.values().stream().filter(x -> x.getId() == panierId).forEach(p -> p.getLignes().clear());
        }
    }

    static class ParametreDaoMem implements ParametreDao {
        public Optional<String> valeur(Connection c, String cle) { return Optional.of("0.10"); }
    }

    static class CommandeDaoMem implements CommandeDao {
        final Map<Long, Commande> parId = new HashMap<>();
        long seq = 0, seqSc = 0, seqLc = 0;
        public long creer(Connection c, Commande cmd) {
            cmd.setId(++seq);
            for (SousCommande sc : cmd.getSousCommandes()) {
                sc.setId(++seqSc);
                sc.setCommandeId(cmd.getId());
                for (LigneCommande l : sc.getLignes()) { l.setId(++seqLc); l.setSousCommandeId(sc.getId()); }
            }
            parId.put(cmd.getId(), cmd);
            return seq;
        }
        public Optional<Commande> trouverParId(Connection c, long id) { return Optional.ofNullable(parId.get(id)); }
        public List<Commande> listerParClient(Connection c, long clientId, int limite, int decalage) {
            return parId.values().stream().filter(x -> x.getClientId() == clientId)
                    .sorted(Comparator.comparing(Commande::getId).reversed())
                    .skip(decalage).limit(limite).collect(Collectors.toList());
        }
        public List<SousCommande> listerSousCommandesParBoutique(Connection c, long boutiqueId, int limite, int decalage) {
            return parId.values().stream().flatMap(x -> x.getSousCommandes().stream())
                    .filter(sc -> sc.getBoutiqueId() == boutiqueId)
                    .skip(decalage).limit(limite).collect(Collectors.toList());
        }
        public List<Long> listerExpirees(Connection c, java.time.LocalDateTime avant) {
            return parId.values().stream()
                    .filter(x -> x.getStatut() == StatutCommande.EN_ATTENTE_PAIEMENT && x.getDateCreation().isBefore(avant))
                    .map(Commande::getId).collect(Collectors.toList());
        }
        public void changerStatut(Connection c, long id, StatutCommande s) { parId.get(id).setStatut(s); }
        public Optional<Commande> trouverParIdPourMiseAJour(Connection c, long id) { return trouverParId(c, id); }
        public Optional<Commande> trouverParSousCommande(Connection c, long scId) {
            return parId.values().stream().filter(x -> x.getSousCommandes().stream().anyMatch(sc -> sc.getId() == scId)).findFirst();
        }
        public Optional<Commande> trouverParLigne(Connection c, long ligneId) {
            return parId.values().stream().filter(x -> x.getSousCommandes().stream()
                    .anyMatch(sc -> sc.getLignes().stream().anyMatch(l -> l.getId() == ligneId))).findFirst();
        }
        public void changerStatutSousCommande(Connection c, long scId, StatutSousCommande s) {
            parId.values().forEach(x -> x.getSousCommandes().stream().filter(sc -> sc.getId() == scId).forEach(sc -> sc.setStatut(s)));
        }
        public Releve releve(Connection c, Long boutiqueId, java.time.LocalDateTime debut, java.time.LocalDateTime fin) {
            Set<StatutSousCommande> comptes = EnumSet.of(StatutSousCommande.PAYEE, StatutSousCommande.EN_PREPARATION,
                    StatutSousCommande.EXPEDIEE, StatutSousCommande.LIVREE);
            int n = 0;
            BigDecimal brut = BigDecimal.ZERO, com = BigDecimal.ZERO, net = BigDecimal.ZERO;
            for (Commande cmd : parId.values()) {
                if (cmd.getDateCreation().isBefore(debut) || !cmd.getDateCreation().isBefore(fin)) continue;
                for (SousCommande sc : cmd.getSousCommandes()) {
                    if (!comptes.contains(sc.getStatut())) continue;
                    if (boutiqueId != null && !sc.getBoutiqueId().equals(boutiqueId)) continue;
                    n++;
                    for (LigneCommande l : sc.getLignes()) {
                        brut = brut.add(l.sousTotal());
                        com = com.add(l.getCommission());
                        net = net.add(l.getNetVendeur());
                    }
                }
            }
            return new Releve(n, brut, com, net);
        }
        public void changerStatutSousCommandes(Connection c, long id, StatutSousCommande s) {
            parId.get(id).getSousCommandes().forEach(sc -> sc.setStatut(s));
        }
    }

    static class PaiementDaoMem implements PaiementDao {
        final Map<String, Paiement> parTransaction = new LinkedHashMap<>();
        long seq = 0;
        public long creer(Connection c, Paiement p) { p.setId(++seq); parTransaction.put(p.getIdTransaction(), p); return seq; }
        public Optional<Paiement> trouverParTransaction(Connection c, String id) { return Optional.ofNullable(parTransaction.get(id)); }
        public Optional<Paiement> trouverReussiParCommande(Connection c, long cmdId) {
            return parTransaction.values().stream()
                    .filter(p -> p.getCommandeId() == cmdId && p.getStatut() == StatutPaiement.REUSSI).findFirst();
        }
        public void changerStatut(Connection c, long id, StatutPaiement s) {
            parTransaction.values().stream().filter(p -> p.getId() == id).forEach(p -> p.setStatut(s));
        }
    }

    static class ExpeditionDaoMem implements ExpeditionDao {
        final Map<Long, Expedition> parSousCommande = new LinkedHashMap<>();
        final CommandeDaoMem commandes;
        long seq = 0, seqEv = 0;
        ExpeditionDaoMem(CommandeDaoMem commandes) { this.commandes = commandes; }
        public long creer(Connection c, Expedition e) {
            e.setId(++seq);
            for (EvenementSuivi ev : e.getEvenements()) { ev.setId(++seqEv); ev.setExpeditionId(e.getId()); }
            parSousCommande.put(e.getSousCommandeId(), e);
            return seq;
        }
        public Optional<Expedition> trouverParSousCommande(Connection c, long scId) { return Optional.ofNullable(parSousCommande.get(scId)); }
        public void ajouterEvenement(Connection c, EvenementSuivi ev) {
            ev.setId(++seqEv);
            parSousCommande.values().stream().filter(e -> e.getId().equals(ev.getExpeditionId())).forEach(e -> e.getEvenements().add(ev));
        }
        public List<Expedition> listerEnCours(Connection c) {
            return parSousCommande.values().stream().filter(e -> commandes.trouverParSousCommande(null, e.getSousCommandeId())
                    .flatMap(cmd -> cmd.getSousCommandes().stream().filter(sc -> sc.getId().equals(e.getSousCommandeId())).findFirst())
                    .map(sc -> sc.getStatut() == StatutSousCommande.EXPEDIEE).orElse(false)).collect(Collectors.toList());
        }
    }

    static class AvisDaoMem implements AvisDao {
        final List<Avis> liste = new ArrayList<>();
        public long creer(Connection c, Avis a) { a.setId((long) liste.size() + 1); liste.add(a); return a.getId(); }
        public boolean existePourLigne(Connection c, long ligneId) { return liste.stream().anyMatch(a -> a.getLigneCommandeId() == ligneId); }
        public Optional<BigDecimal> noteMoyenne(Connection c, long offreId) {
            return liste.stream().filter(a -> a.getOffreId() == offreId).mapToInt(Avis::getNote).average()
                    .stream().mapToObj(BigDecimal::valueOf).findFirst();
        }
    }
}
