package service;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.util.Map;
import modele.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import service.Fakes.*;
import util.Session;

/** EF-02, EF-03, EF-13, EF-15, RG-01, RG-02, RG-03, RG-07 (conflit), RG-15 avec des DAO en memoire. */
class CatalogueStockServiceTest {

    private UtilisateurDaoMem utilisateurs;
    private BoutiqueDaoMem boutiques;
    private OffreDaoMem offres;
    private MouvementDaoMem mouvements;
    private BoutiqueService boutiqueService;
    private CatalogueService catalogue;
    private StockService stock;

    private Utilisateur admin, awa, moussa;
    private long produitId;

    private Utilisateur utilisateur(long id, String nom, Role role) {
        Utilisateur u = new Utilisateur();
        u.setId(id);
        u.setNom(nom);
        u.setEmail(nom.toLowerCase() + "@exemple.sn");
        u.setRole(role);
        utilisateurs.parId.put(id, u);
        return u;
    }

    @BeforeEach
    void init() {
        Session.fermer();
        utilisateurs = new UtilisateurDaoMem();
        boutiques = new BoutiqueDaoMem();
        offres = new OffreDaoMem();
        mouvements = new MouvementDaoMem();
        CategorieDaoMem categories = new CategorieDaoMem();
        ProduitDaoMem produits = new ProduitDaoMem();
        boutiqueService = new BoutiqueService(Fakes.TX, boutiques, offres, utilisateurs);
        catalogue = new CatalogueService(Fakes.TX, boutiques, categories, produits, offres, mouvements);
        stock = new StockService(Fakes.TX, boutiques, offres, mouvements);

        admin = utilisateur(1, "Admin", Role.ADMIN);
        awa = utilisateur(2, "Awa", Role.CLIENT);
        moussa = utilisateur(3, "Moussa", Role.CLIENT);

        Session.ouvrir(admin);
        Categorie cat = catalogue.creerCategorie("Mode", null, null);
        Produit p = catalogue.creerProduit(cat.getId(), "Pagne wax", "Coton", "Vlisco", Map.of("couleur", "bleu"));
        produitId = p.getId();
    }

    /** Awa ouvre une boutique, l'admin la valide, Awa se reconnecte comme vendeuse. */
    private Boutique boutiqueValidee(Utilisateur proprietaire, String nom) {
        Session.ouvrir(proprietaire);
        Boutique b = boutiqueService.demanderOuverture(nom, "desc", "Wave 77");
        Session.ouvrir(admin);
        boutiqueService.valider(b.getId());
        Session.ouvrir(proprietaire);   // role mis a jour : VENDEUR
        return b;
    }

    @Test
    void ef02_demandeOuvertureEnAttenteEtUnique() {
        Session.ouvrir(awa);
        Boutique b = boutiqueService.demanderOuverture("Boutique Awa", "desc", "Wave 77");
        assertEquals(StatutBoutique.EN_ATTENTE, b.getStatut());
        assertThrows(ValidationException.class, () -> boutiqueService.demanderOuverture("Autre", "d", "Wave"));
    }

    @Test
    void ef03_seulAdminValide() {
        Session.ouvrir(awa);
        Boutique b = boutiqueService.demanderOuverture("Boutique Awa", "desc", "Wave 77");
        assertThrows(AccesRefuseException.class, () -> boutiqueService.valider(b.getId()));
        Session.ouvrir(admin);
        boutiqueService.valider(b.getId());
        assertEquals(StatutBoutique.VALIDEE, boutiques.parId.get(b.getId()).getStatut());
        assertEquals(Role.VENDEUR, awa.getRole());
    }

    @Test
    void rg01_boutiqueNonValideeNePublieJamais() {
        Session.ouvrir(awa);
        boutiqueService.demanderOuverture("Boutique Awa", "desc", "Wave 77");
        awa.setRole(Role.VENDEUR); // meme avec le role, la boutique n'est pas VALIDEE
        assertThrows(AccesRefuseException.class,
                () -> catalogue.publierOffre(produitId, new BigDecimal("1000"), EtatOffre.NEUF, 5, 1));
    }

    @Test
    void rg01_suspensionDesactiveToutesLesOffres() {
        Boutique b = boutiqueValidee(awa, "Boutique Awa");
        Offre o1 = catalogue.publierOffre(produitId, new BigDecimal("1000"), EtatOffre.NEUF, 5, 1);
        Offre o2 = catalogue.publierOffre(produitId, new BigDecimal("700"), EtatOffre.OCCASION, 2, 1);
        Session.ouvrir(admin);
        boutiqueService.suspendre(b.getId());
        assertEquals(StatutBoutique.SUSPENDUE, boutiques.parId.get(b.getId()).getStatut());
        assertFalse(o1.isActive());
        assertFalse(o2.isActive());
        Session.ouvrir(awa);
        assertThrows(AccesRefuseException.class, () -> catalogue.activerOffre(o1.getId()));
    }

    @Test
    void rg02_uneOffreParProduitEtParEtat() {
        boutiqueValidee(awa, "Boutique Awa");
        catalogue.publierOffre(produitId, new BigDecimal("1000"), EtatOffre.NEUF, 5, 1);
        assertThrows(ValidationException.class,
                () -> catalogue.publierOffre(produitId, new BigDecimal("900"), EtatOffre.NEUF, 1, 1));
        assertNotNull(catalogue.publierOffre(produitId, new BigDecimal("500"), EtatOffre.OCCASION, 1, 1));
    }

    @Test
    void rg02_deuxVendeursPeuventVendreLeMemeProduit() {
        boutiqueValidee(awa, "Boutique Awa");
        catalogue.publierOffre(produitId, new BigDecimal("1000"), EtatOffre.NEUF, 5, 1);
        boutiqueValidee(moussa, "Boutique Moussa");
        assertNotNull(catalogue.publierOffre(produitId, new BigDecimal("950"), EtatOffre.NEUF, 3, 1));
    }

    @Test
    void rg15_unVendeurNAccedeQuAuxSiennes() {
        boutiqueValidee(awa, "Boutique Awa");
        Offre offreAwa = catalogue.publierOffre(produitId, new BigDecimal("1000"), EtatOffre.NEUF, 5, 1);
        boutiqueValidee(moussa, "Boutique Moussa");
        assertThrows(AccesRefuseException.class, () -> catalogue.modifierPrix(offreAwa.getId(), new BigDecimal("1")));
        assertThrows(AccesRefuseException.class, () -> stock.entrer(offreAwa.getId(), 5));
        assertThrows(AccesRefuseException.class, () -> stock.historique(offreAwa.getId()));
    }

    @Test
    void rg15_unClientNePublieRien() {
        Session.ouvrir(awa);
        assertThrows(AccesRefuseException.class,
                () -> catalogue.publierOffre(produitId, new BigDecimal("1000"), EtatOffre.NEUF, 5, 1));
    }

    @Test
    void ef13_chaqueMouvementEstHistorise() {
        boutiqueValidee(awa, "Boutique Awa");
        Offre o = catalogue.publierOffre(produitId, new BigDecimal("1000"), EtatOffre.NEUF, 10, 2);
        stock.entrer(o.getId(), 5);
        stock.sortir(o.getId(), 3);
        stock.ajuster(o.getId(), 20);
        assertEquals(20, o.getStockPhysique());
        var histo = stock.historique(o.getId());
        assertEquals(4, histo.size()); // entree initiale + 3 mouvements
        assertEquals(TypeMouvement.ENTREE, histo.get(0).getType());
        assertEquals(TypeMouvement.AJUSTEMENT, histo.get(3).getType());
        assertEquals(8, histo.get(3).getQuantite()); // 20 - (10 + 5 - 3)
    }

    @Test
    void rg03_stockNeDevientJamaisNegatif() {
        boutiqueValidee(awa, "Boutique Awa");
        Offre o = catalogue.publierOffre(produitId, new BigDecimal("1000"), EtatOffre.NEUF, 3, 1);
        assertThrows(StockInsuffisantException.class, () -> stock.sortir(o.getId(), 4));
        assertEquals(3, o.getStockPhysique());
    }

    @Test
    void rg03_ajustementSousLeStockReserveRefuse() {
        boutiqueValidee(awa, "Boutique Awa");
        Offre o = catalogue.publierOffre(produitId, new BigDecimal("1000"), EtatOffre.NEUF, 10, 1);
        o.reserver(4);
        assertThrows(StockInsuffisantException.class, () -> stock.ajuster(o.getId(), 3));
    }

    @Test
    void rg07_conflitDeVersionDetecte() {
        boutiqueValidee(awa, "Boutique Awa");
        Offre o = catalogue.publierOffre(produitId, new BigDecimal("1000"), EtatOffre.NEUF, 10, 1);
        offres.forcerConflit = true;
        assertThrows(ConflitConcurrenceException.class, () -> stock.entrer(o.getId(), 1));
    }

    @Test
    void validationDuPrixEtDuStock() {
        boutiqueValidee(awa, "Boutique Awa");
        assertThrows(ValidationException.class, () -> catalogue.publierOffre(produitId, BigDecimal.ZERO, EtatOffre.NEUF, 1, 1));
        assertThrows(ValidationException.class, () -> catalogue.publierOffre(produitId, new BigDecimal("10"), EtatOffre.NEUF, -1, 1));
    }
}
