package service;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import dao.*;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import modele.*;
import org.junit.jupiter.api.Test;
import util.ConnectionPool;
import util.MotDePasse;
import util.Session;

/**
 * RG-07 : plusieurs clients commandent en meme temps la derniere unite d'une offre ; un seul l'obtient.
 * Test d'integration sur la vraie base MySQL ; il est ignore si la base n'est pas joignable.
 */
class ConcurrenceCommandeTest {

    private static final int NB_CLIENTS = 20;

    private final Transaction tx = new TransactionJdbc();
    private final UtilisateurDaoJdbc utilisateurs = new UtilisateurDaoJdbc();
    private final BoutiqueDaoJdbc boutiques = new BoutiqueDaoJdbc();
    private final CategorieDaoJdbc categories = new CategorieDaoJdbc();
    private final ProduitDaoJdbc produits = new ProduitDaoJdbc();
    private final OffreDaoJdbc offres = new OffreDaoJdbc();
    private final AdresseDaoJdbc adresses = new AdresseDaoJdbc();
    private final PanierDaoJdbc paniers = new PanierDaoJdbc();
    private final MouvementStockDaoJdbc mouvements = new MouvementStockDaoJdbc();
    private final CommandeDaoJdbc commandes = new CommandeDaoJdbc();

    private boolean baseDisponible() {
        try (Connection c = ConnectionPool.getInstance().obtenir()) {
            return c.isValid(2);
        } catch (Throwable e) {
            return false;
        }
    }

    private Utilisateur creerUtilisateur(String prefixe, Role role) {
        Utilisateur u = new Utilisateur();
        u.setNom(prefixe);
        u.setEmail(prefixe + "-" + System.nanoTime() + "@test.sn");
        u.setMotDePasseHash(MotDePasse.hacher("motdepasse1"));
        u.setRole(role);
        utilisateurs.creer(u);
        return u;
    }

    @Test
    void rg07_laDerniereUniteNEstVendueQuUneFois() throws Exception {
        assumeTrue(baseDisponible(), "Base MySQL indisponible : test ignore");

        // --- preparation : une offre avec 1 seule unite, 20 clients qui l'ont dans leur panier ---
        Utilisateur vendeur = creerUtilisateur("vendeur", Role.VENDEUR);
        long[] offreId = new long[1];
        tx.executer(c -> {
            Boutique b = new Boutique();
            b.setProprietaireId(vendeur.getId());
            b.setNom("Boutique concurrence");
            b.setCoordonneesReversement("Wave");
            b.setStatut(StatutBoutique.VALIDEE);
            boutiques.creer(c, b);
            Categorie k = new Categorie();
            k.setNom("cat-concurrence");
            categories.creer(c, k);
            Produit p = new Produit();
            p.setCategorieId(k.getId());
            p.setNom("Derniere unite");
            produits.creer(c, p);
            Offre o = new Offre();
            o.setProduitId(p.getId());
            o.setBoutiqueId(b.getId());
            o.setPrix(new BigDecimal("5000.00"));
            o.setEtat(EtatOffre.NEUF);
            o.setStockPhysique(1);
            offres.creer(c, o);
            offreId[0] = o.getId();
            return null;
        });

        List<Utilisateur> clients = new ArrayList<>();
        List<Long> adresseIds = new ArrayList<>();
        for (int i = 0; i < NB_CLIENTS; i++) {
            Utilisateur cl = creerUtilisateur("client" + i, Role.CLIENT);
            clients.add(cl);
            tx.executer(c -> {
                Adresse a = new Adresse();
                a.setUtilisateurId(cl.getId());
                a.setLigne1("Rue test");
                a.setVille("Dakar");
                a.setPays("Senegal");
                a.setParDefaut(true);
                adresses.creer(c, a);
                adresseIds.add(a.getId());
                Panier panier = paniers.trouverOuCreer(c, cl.getId());
                paniers.definirQuantite(c, panier.getId(), offreId[0], 1);
                return null;
            });
        }

        CommissionService commissions = new CommissionService(categories, new ParametreDaoJdbc());
        CommandeService service = new CommandeService(tx, paniers, offres, boutiques, produits, adresses, commandes, mouvements, commissions);

        // --- les 20 clients commandent exactement en meme temps ---
        ExecutorService pool = Executors.newFixedThreadPool(NB_CLIENTS);
        CountDownLatch depart = new CountDownLatch(1);
        AtomicInteger succes = new AtomicInteger();
        AtomicInteger refus = new AtomicInteger();
        List<Throwable> erreurs = new CopyOnWriteArrayList<>();
        List<Future<?>> taches = new ArrayList<>();
        for (int i = 0; i < NB_CLIENTS; i++) {
            final Utilisateur client = clients.get(i);
            final long adresseId = adresseIds.get(i);
            taches.add(pool.submit(() -> {
                Session.ouvrirPourThread(client);
                try {
                    depart.await();
                    service.passerCommande(adresseId);
                    succes.incrementAndGet();
                } catch (StockInsuffisantException e) {
                    refus.incrementAndGet();
                } catch (Throwable e) {
                    erreurs.add(e);
                } finally {
                    Session.fermerPourThread();
                }
            }));
        }
        depart.countDown();
        for (Future<?> f : taches) f.get(60, TimeUnit.SECONDS);
        pool.shutdown();

        // --- verifications ---
        assertTrue(erreurs.isEmpty(), "erreurs inattendues : " + erreurs);
        assertEquals(1, succes.get(), "un seul client doit obtenir la derniere unite");
        assertEquals(NB_CLIENTS - 1, refus.get());

        int[] etat = new int[2];
        tx.executer(c -> {
            try (PreparedStatement ps = c.prepareStatement("SELECT stock_physique, stock_reserve FROM offre WHERE id = ?")) {
                ps.setLong(1, offreId[0]);
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    etat[0] = rs.getInt(1);
                    etat[1] = rs.getInt(2);
                }
            } catch (java.sql.SQLException e) {
                throw new RuntimeException(e);
            }
            return null;
        });
        assertEquals(1, etat[0]);
        assertEquals(1, etat[1], "l'unite est reservee une seule fois");
        assertTrue(etat[0] - etat[1] >= 0, "aucune survente : stock disponible >= 0");
    }
}
