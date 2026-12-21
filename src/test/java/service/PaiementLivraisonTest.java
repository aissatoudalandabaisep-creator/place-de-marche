package service;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import modele.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import service.Fakes.*;
import util.Session;

/** EF-20 a EF-28, RG-10 a RG-15 (modules F et G) avec des DAO en memoire. */
class PaiementLivraisonTest {

    private static final String CARTE_OK = "4242424242424242";
    private static final String CARTE_REFUSEE = "4000000000000002";

    private BoutiqueDaoMem boutiques;
    private OffreDaoMem offres;
    private CommandeDaoMem commandes;
    private PaiementDaoMem paiements;
    private MouvementDaoMem mouvements;
    private PasserelleSimulee passerelle;
    private TransporteurSimule transporteur;
    private PanierService panierService;
    private CommandeService commandeService;
    private PaiementService paiementService;
    private LivraisonService livraison;
    private AvisService avisService;
    private ReleveService releveService;
    private LocalDateTime maintenant;

    private Utilisateur fatou, ibou, awa, moussa, admin;
    private Offre offreAwa, offreMoussa;
    private Adresse adresseFatou;

    private Utilisateur utilisateur(long id, String nom, Role role) {
        Utilisateur u = new Utilisateur();
        u.setId(id);
        u.setNom(nom);
        u.setRole(role);
        return u;
    }

    private Offre offre(Boutique b, long produitId, String prix, int stock) {
        Offre o = new Offre();
        o.setProduitId(produitId);
        o.setBoutiqueId(b.getId());
        o.setPrix(new BigDecimal(prix));
        o.setEtat(EtatOffre.NEUF);
        o.setStockPhysique(stock);
        o.setActive(true);
        offres.creer(null, o);
        return o;
    }

    @BeforeEach
    void init() {
        Session.fermer();
        boutiques = new BoutiqueDaoMem();
        offres = new OffreDaoMem();
        commandes = new CommandeDaoMem();
        paiements = new PaiementDaoMem();
        mouvements = new MouvementDaoMem();
        ExpeditionDaoMem expeditions = new ExpeditionDaoMem(commandes);
        CategorieDaoMem categories = new CategorieDaoMem();
        ProduitDaoMem produits = new ProduitDaoMem();
        AdresseDaoMem adresses = new AdresseDaoMem();
        PanierDaoMem paniers = new PanierDaoMem(offres);
        passerelle = new PasserelleSimulee();
        transporteur = new TransporteurSimule();
        maintenant = LocalDateTime.of(2026, 12, 10, 10, 0);

        panierService = new PanierService(Fakes.TX, paniers, offres);
        commandeService = new CommandeService(Fakes.TX, paniers, offres, boutiques, produits, adresses, commandes, mouvements,
                new CommissionService(categories, new ParametreDaoMem()), () -> maintenant);
        paiementService = new PaiementService(Fakes.TX, passerelle, commandes, paiements, offres, mouvements,
                commandeService, () -> maintenant);
        livraison = new LivraisonService(Fakes.TX, boutiques, commandes, expeditions, transporteur, () -> maintenant);
        avisService = new AvisService(Fakes.TX, commandes, new AvisDaoMem());
        releveService = new ReleveService(Fakes.TX, boutiques, commandes);

        Categorie cat = new Categorie();
        cat.setNom("cat");
        categories.creer(null, cat);
        Produit prod = new Produit();
        prod.setCategorieId(cat.getId());
        prod.setNom("Produit");
        produits.creer(null, prod);

        Boutique bAwa = new Boutique();
        bAwa.setProprietaireId(3L);
        bAwa.setNom("Awa");
        bAwa.setStatut(StatutBoutique.VALIDEE);
        boutiques.creer(null, bAwa);
        Boutique bMoussa = new Boutique();
        bMoussa.setProprietaireId(4L);
        bMoussa.setNom("Moussa");
        bMoussa.setStatut(StatutBoutique.VALIDEE);
        boutiques.creer(null, bMoussa);
        offreAwa = offre(bAwa, prod.getId(), "1000.00", 10);
        offreMoussa = offre(bMoussa, prod.getId(), "2500.00", 5);

        fatou = utilisateur(10, "Fatou", Role.CLIENT);
        ibou = utilisateur(11, "Ibou", Role.CLIENT);
        awa = utilisateur(3, "Awa", Role.VENDEUR);
        moussa = utilisateur(4, "Moussa", Role.VENDEUR);
        admin = utilisateur(1, "Admin", Role.ADMIN);
        Session.ouvrir(fatou);
        adresseFatou = new Adresse();
        adresseFatou.setUtilisateurId(fatou.getId());
        adresseFatou.setLigne1("Rue 10");
        adresseFatou.setVille("Dakar");
        adresses.creer(null, adresseFatou);
    }

    /** Fatou commande 4 offres Awa + 1 offre Moussa (deux sous-commandes). */
    private Commande commandeNonPayee() {
        Session.ouvrir(fatou);
        panierService.ajouter(offreAwa.getId(), 4);
        panierService.ajouter(offreMoussa.getId(), 1);
        return commandeService.passerCommande(adresseFatou.getId());
    }

    private Commande commandePayee() {
        Commande cmd = commandeNonPayee();
        paiementService.payer(cmd.getId(), CARTE_OK);
        return cmd;
    }

    private SousCommande sousCommandeDe(Commande cmd, Offre o) {
        return cmd.getSousCommandes().stream().filter(sc -> sc.getBoutiqueId().equals(o.getBoutiqueId())).findFirst().get();
    }

    private void expedier(Commande cmd, Utilisateur vendeur, Offre o) {
        Session.ouvrir(vendeur);
        long scId = sousCommandeDe(cmd, o).getId();
        livraison.commencerPreparation(scId);
        livraison.creerExpedition(scId);
    }

    // ---------------- Module F ----------------

    @Test
    void ef20_paiementReussiMetLaCommandeAPayee() {
        Commande cmd = commandeNonPayee();
        Paiement p = paiementService.payer(cmd.getId(), CARTE_OK);
        assertEquals(StatutPaiement.REUSSI, p.getStatut());
        assertEquals(StatutCommande.PAYEE, cmd.getStatut());
        cmd.getSousCommandes().forEach(sc -> assertEquals(StatutSousCommande.PAYEE, sc.getStatut()));
    }

    @Test
    void ef14_stockDefinitivementDecrementeAuPaiement() {
        commandePayee();
        assertEquals(6, offreAwa.getStockPhysique());
        assertEquals(0, offreAwa.getStockReserve());
        assertTrue(mouvements.liste.stream().anyMatch(m -> m.getType() == TypeMouvement.SORTIE));
    }

    @Test
    void ef21_carteRefuseeLaisseLaCommandeEnAttente() {
        Commande cmd = commandeNonPayee();
        assertThrows(PaiementRefuseException.class, () -> paiementService.payer(cmd.getId(), CARTE_REFUSEE));
        assertEquals(StatutCommande.EN_ATTENTE_PAIEMENT, cmd.getStatut());
        assertEquals(4, offreAwa.getStockReserve(), "le stock reste reserve pour un nouvel essai");
        assertEquals(10, offreAwa.getStockPhysique());
        assertEquals(StatutPaiement.ECHOUE, paiements.parTransaction.values().iterator().next().getStatut());
        // un nouvel essai avec une bonne carte reussit
        assertEquals(StatutPaiement.REUSSI, paiementService.payer(cmd.getId(), CARTE_OK).getStatut());
    }

    @Test
    void rg10_confirmationIdempotente() {
        Commande cmd = commandeNonPayee();
        Paiement p = paiementService.payer(cmd.getId(), CARTE_OK);
        paiementService.confirmerPaiement(cmd.getId(), p.getIdTransaction());
        paiementService.confirmerPaiement(cmd.getId(), p.getIdTransaction());
        assertEquals(1, paiements.parTransaction.size(), "un seul paiement enregistre");
        assertEquals(6, offreAwa.getStockPhysique(), "le stock n'est decremente qu'une fois");
    }

    @Test
    void commandeExpireeNePeutPlusEtrePayee() {
        Commande cmd = commandeNonPayee();
        maintenant = maintenant.plusMinutes(16);
        assertThrows(RegleMetierException.class, () -> paiementService.payer(cmd.getId(), CARTE_OK));
    }

    @Test
    void paiementArriveApresExpirationEstRembourse() {
        Commande cmd = commandeNonPayee();
        maintenant = maintenant.plusMinutes(16);
        commandeService.expirerCommandesNonPayees();
        ResultatTransaction tardif = passerelle.payer("CMD-" + cmd.getId(), cmd.getTotal(), CARTE_OK);
        Paiement p = paiementService.confirmerPaiement(cmd.getId(), tardif.idTransaction());
        assertEquals(StatutPaiement.REMBOURSE, p.getStatut());
        assertTrue(passerelle.estRembourse(tardif.idTransaction()));
        assertEquals(StatutCommande.EXPIREE, cmd.getStatut());
        assertEquals(10, offreAwa.getStockPhysique());
    }

    @Test
    void rg15_unAutreClientNePeutPasPayer() {
        Commande cmd = commandeNonPayee();
        Session.ouvrir(ibou);
        assertThrows(AccesRefuseException.class, () -> paiementService.payer(cmd.getId(), CARTE_OK));
    }

    @Test
    void ef24_annulationCommandePayeeRembourseEtRemetEnStock() {
        Commande cmd = commandePayee();
        String transaction = paiements.parTransaction.keySet().iterator().next();
        paiementService.annuler(cmd.getId());
        assertEquals(StatutCommande.ANNULEE, cmd.getStatut());
        assertTrue(passerelle.estRembourse(transaction));
        assertEquals(StatutPaiement.REMBOURSE, paiements.parTransaction.get(transaction).getStatut());
        assertEquals(10, offreAwa.getStockPhysique(), "les articles retournent en stock");
        cmd.getSousCommandes().forEach(sc -> assertEquals(StatutSousCommande.ANNULEE, sc.getStatut()));
    }

    @Test
    void ef19_annulationCommandeNonPayeeLibereLeStock() {
        Commande cmd = commandeNonPayee();
        paiementService.annuler(cmd.getId());
        assertEquals(StatutCommande.ANNULEE, cmd.getStatut());
        assertEquals(0, offreAwa.getStockReserve());
    }

    @Test
    void rg11_annulationRefuseeSiUneSousCommandeEstExpediee() {
        Commande cmd = commandePayee();
        expedier(cmd, awa, offreAwa);
        Session.ouvrir(fatou);
        assertThrows(RegleMetierException.class, () -> paiementService.annuler(cmd.getId()));
        assertEquals(StatutCommande.PAYEE, cmd.getStatut());
        assertEquals(6, offreAwa.getStockPhysique(), "rien n'est remis en stock si l'annulation est refusee");
    }

    // ---------------- Module G ----------------

    @Test
    void rg13_expeditionImpossibleAvantLaPreparation() {
        Commande cmd = commandePayee();
        Session.ouvrir(awa);
        long scId = sousCommandeDe(cmd, offreAwa).getId();
        assertThrows(TransitionInvalideException.class, () -> livraison.creerExpedition(scId));
        livraison.commencerPreparation(scId);
        assertNotNull(livraison.creerExpedition(scId));
    }

    @Test
    void rg13_preparationImpossibleSiLaCommandeNEstPasPayee() {
        Commande cmd = commandeNonPayee();
        Session.ouvrir(awa);
        assertThrows(TransitionInvalideException.class,
                () -> livraison.commencerPreparation(sousCommandeDe(cmd, offreAwa).getId()));
    }

    @Test
    void ef25_expeditionAvecTransporteurEtNumeroDeSuivi() {
        Commande cmd = commandePayee();
        Session.ouvrir(awa);
        long scId = sousCommandeDe(cmd, offreAwa).getId();
        livraison.commencerPreparation(scId);
        Expedition e = livraison.creerExpedition(scId);
        assertEquals("TransSimule Express", e.getTransporteur());
        assertTrue(e.getNumeroSuivi().startsWith("TS"));
        assertEquals(TypeEvenement.EXPEDIEE, e.getEvenements().get(1).getType());
        assertEquals(StatutSousCommande.EXPEDIEE, sousCommandeDe(cmd, offreAwa).getStatut());
    }

    @Test
    void rg15_unVendeurNeTraiteQueSesSousCommandes() {
        Commande cmd = commandePayee();
        Session.ouvrir(awa);
        assertThrows(AccesRefuseException.class,
                () -> livraison.commencerPreparation(sousCommandeDe(cmd, offreMoussa).getId()));
    }

    @Test
    void ef26_suiviParEvenementsEtRg12() {
        Commande cmd = commandePayee();
        expedier(cmd, awa, offreAwa);
        assertEquals(1, livraison.synchroniserSuivi());          // EN_TRANSIT
        assertEquals(StatutSousCommande.EXPEDIEE, sousCommandeDe(cmd, offreAwa).getStatut());
        assertEquals(1, livraison.synchroniserSuivi());          // LIVREE
        assertEquals(StatutSousCommande.LIVREE, sousCommandeDe(cmd, offreAwa).getStatut());
        assertEquals(0, livraison.synchroniserSuivi(), "plus rien a suivre");
        assertNotEquals(StatutCommande.LIVREE, cmd.getStatut(), "l'autre sous-commande n'est pas livree");

        expedier(cmd, moussa, offreMoussa);
        livraison.synchroniserSuivi();
        livraison.synchroniserSuivi();
        assertEquals(StatutCommande.LIVREE, cmd.getStatut());     // RG-12
    }

    @Test
    void ef26_echecDeLivraison() {
        Commande cmd = commandePayee();
        expedier(cmd, awa, offreAwa);
        Session.ouvrir(fatou);
        String numero = livraison.suivi(cmd.getId()).get(0).getNumeroSuivi();
        transporteur.marquerEnEchec(numero);
        livraison.synchroniserSuivi();
        livraison.synchroniserSuivi();
        List<EvenementSuivi> evts = livraison.suivi(cmd.getId()).get(0).getEvenements();
        assertEquals(TypeEvenement.ECHEC, evts.get(evts.size() - 1).getType());
        assertEquals(StatutSousCommande.EXPEDIEE, sousCommandeDe(cmd, offreAwa).getStatut());
        assertEquals(0, livraison.synchroniserSuivi());
    }

    @Test
    void ef27_leClientVoitLeSuiviDeSesColisSeulement() {
        Commande cmd = commandePayee();
        expedier(cmd, awa, offreAwa);
        Session.ouvrir(fatou);
        List<Expedition> suivi = livraison.suivi(cmd.getId());
        assertEquals(1, suivi.size());
        assertEquals(2, suivi.get(0).getEvenements().size());
        Session.ouvrir(ibou);
        assertThrows(AccesRefuseException.class, () -> livraison.suivi(cmd.getId()));
    }

    // ---------------- Avis ----------------

    private long ligneId(Commande cmd, Offre o) {
        return sousCommandeDe(cmd, o).getLignes().get(0).getId();
    }

    private Commande commandeLivree() {
        Commande cmd = commandePayee();
        expedier(cmd, awa, offreAwa);
        livraison.synchroniserSuivi();
        livraison.synchroniserSuivi();
        Session.ouvrir(fatou);
        return cmd;
    }

    @Test
    void rg14_pasDAvisAvantLaLivraison() {
        Commande cmd = commandePayee();
        assertThrows(RegleMetierException.class, () -> avisService.donnerAvis(ligneId(cmd, offreAwa), 5, "Super"));
    }

    @Test
    void rg14_avisApresLivraisonUneSeuleFoisParLigne() {
        Commande cmd = commandeLivree();
        Avis a = avisService.donnerAvis(ligneId(cmd, offreAwa), 4, "Bien");
        assertEquals(4, a.getNote());
        assertEquals(offreAwa.getId(), a.getOffreId());
        assertThrows(ValidationException.class, () -> avisService.donnerAvis(ligneId(cmd, offreAwa), 5, "Encore"));
        // l'autre ligne n'est pas livree : refusee
        assertThrows(RegleMetierException.class, () -> avisService.donnerAvis(ligneId(cmd, offreMoussa), 5, "Non"));
    }

    @Test
    void ef28_noteEntre1Et5() {
        Commande cmd = commandeLivree();
        assertThrows(ValidationException.class, () -> avisService.donnerAvis(ligneId(cmd, offreAwa), 0, "x"));
        assertThrows(ValidationException.class, () -> avisService.donnerAvis(ligneId(cmd, offreAwa), 6, "x"));
    }

    @Test
    void rg14_unAutreClientNePeutPasDonnerDAvis() {
        Commande cmd = commandeLivree();
        Session.ouvrir(ibou);
        assertThrows(AccesRefuseException.class, () -> avisService.donnerAvis(ligneId(cmd, offreAwa), 5, "x"));
    }

    // ---------------- Releve ----------------

    private final LocalDate jour = LocalDate.of(2026, 12, 10);

    @Test
    void ef23_releveVendeurBrutCommissionsNet() {
        commandePayee();                                    // Awa : 4 x 1000 ; Moussa : 1 x 2500
        Session.ouvrir(awa);
        Releve r = releveService.releveVendeur(jour, jour);
        assertEquals(1, r.getNombreSousCommandes());
        assertEquals(new BigDecimal("4000.00"), r.getBrut());
        assertEquals(new BigDecimal("400.00"), r.getCommissions());
        assertEquals(new BigDecimal("3600.00"), r.getNet());
        Session.ouvrir(moussa);
        assertEquals(new BigDecimal("2250.00"), releveService.releveVendeur(jour, jour).getNet());
    }

    @Test
    void ef23_lesCommandesNonPayeesOuAnnuleesNeCompentPas() {
        Commande payee = commandePayee();
        commandeNonPayee();
        Session.ouvrir(fatou);
        paiementService.annuler(payee.getId());
        Session.ouvrir(awa);
        Releve r = releveService.releveVendeur(jour, jour);
        assertEquals(0, r.getNombreSousCommandes());
        assertEquals(0, r.getBrut().signum());
    }

    @Test
    void ef23_periodeHorsCommande() {
        commandePayee();
        Session.ouvrir(awa);
        assertEquals(0, releveService.releveVendeur(jour.plusDays(1), jour.plusDays(5)).getNombreSousCommandes());
        assertThrows(ValidationException.class, () -> releveService.releveVendeur(jour, jour.minusDays(1)));
    }

    @Test
    void ef31_commissionsPercuesParLaPlateforme() {
        commandePayee();
        Session.ouvrir(admin);
        Releve r = releveService.commissionsPercues(jour, jour);
        assertEquals(new BigDecimal("650.00"), r.getCommissions());   // 400 + 250
        assertEquals(2, r.getNombreSousCommandes());
        Session.ouvrir(awa);
        assertThrows(AccesRefuseException.class, () -> releveService.commissionsPercues(jour, jour));
    }
}
