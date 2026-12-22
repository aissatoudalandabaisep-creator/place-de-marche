package service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import modele.AccesRefuseException;
import modele.Adresse;
import modele.Boutique;
import modele.Categorie;
import modele.Commande;
import modele.EtatOffre;
import modele.LigneCommande;
import modele.Offre;
import modele.Panier;
import modele.Produit;
import modele.RegleMetierException;
import modele.Role;
import modele.SousCommande;
import modele.StatutBoutique;
import modele.StatutCommande;
import modele.StatutSousCommande;
import modele.StockInsuffisantException;
import modele.TypeMouvement;
import modele.Utilisateur;
import modele.ValidationException;
import service.Fakes.AdresseDaoMem;
import service.Fakes.BoutiqueDaoMem;
import service.Fakes.CategorieDaoMem;
import service.Fakes.CommandeDaoMem;
import service.Fakes.MouvementDaoMem;
import service.Fakes.OffreDaoMem;
import service.Fakes.PanierDaoMem;
import service.Fakes.ParametreDaoMem;
import service.Fakes.ProduitDaoMem;
import util.Session;

/** EF-16 a EF-19, RG-04, RG-05, RG-06, RG-08, RG-09, RG-11, RG-12 avec des DAO en memoire. */
class CommandeServiceTest {

    private BoutiqueDaoMem boutiques;
    private OffreDaoMem offres;
    private CategorieDaoMem categories;
    private ProduitDaoMem produits;
    private AdresseDaoMem adresses;
    private PanierDaoMem paniers;
    private CommandeDaoMem commandes;
    private MouvementDaoMem mouvements;
    private PanierService panierService;
    private CommandeService commandeService;
    private LocalDateTime maintenant;

    private Utilisateur fatou, ibou;
    private Offre offreAwa, offreMoussa;
    private Adresse adresseFatou;

    private Utilisateur utilisateur(long id, String nom, Role role) {
        Utilisateur u = new Utilisateur();
        u.setId(id);
        u.setNom(nom);
        u.setRole(role);
        return u;
    }

    private Boutique boutique(long proprio, String nom, BigDecimal taux) {
        Boutique b = new Boutique();
        b.setProprietaireId(proprio);
        b.setNom(nom);
        b.setStatut(StatutBoutique.VALIDEE);
        b.setTauxCommission(taux);
        boutiques.creer(null, b);
        return b;
    }

    private Offre offre(Boutique b, long categorieId, String prix, int stock) {
        Produit p = new Produit();
        p.setCategorieId(categorieId);
        p.setNom("Produit");
        produits.creer(null, p);
        Offre o = new Offre();
        o.setProduitId(p.getId());
        o.setBoutiqueId(b.getId());
        o.setPrix(new BigDecimal(prix));
        o.setEtat(EtatOffre.NEUF);
        o.setStockPhysique(stock);
        o.setActive(true);
        offres.creer(null, o);
        return o;
    }

    private long categorie(Long parent, BigDecimal taux) {
        Categorie k = new Categorie();
        k.setNom("cat");
        k.setParentId(parent);
        k.setTauxCommission(taux);
        categories.creer(null, k);
        return k.getId();
    }

    @BeforeEach
    void init() {
        Session.fermer();
        boutiques = new BoutiqueDaoMem();
        offres = new OffreDaoMem();
        categories = new CategorieDaoMem();
        produits = new ProduitDaoMem();
        adresses = new AdresseDaoMem();
        paniers = new PanierDaoMem(offres);
        commandes = new CommandeDaoMem();
        mouvements = new MouvementDaoMem();
        maintenant = LocalDateTime.of(2026, 12, 10, 10, 0);

        panierService = new PanierService(Fakes.TX, paniers, offres);
        CommissionService commissions = new CommissionService(categories, new ParametreDaoMem());
        commandeService = new CommandeService(Fakes.TX, paniers, offres, boutiques, produits, adresses, commandes,
                mouvements, commissions, () -> maintenant);

        long cat = categorie(null, null);
        Boutique awa = boutique(3, "Awa", null);
        Boutique moussa = boutique(4, "Moussa", null);
        offreAwa = offre(awa, cat, "1000.00", 10);
        offreMoussa = offre(moussa, cat, "2500.00", 5);

        fatou = utilisateur(10, "Fatou", Role.CLIENT);
        ibou = utilisateur(11, "Ibou", Role.CLIENT);
        Session.ouvrir(fatou);
        adresseFatou = new Adresse();
        adresseFatou.setUtilisateurId(fatou.getId());
        adresseFatou.setLigne1("Rue 10");
        adresseFatou.setVille("Dakar");
        adresses.creer(null, adresseFatou);
    }

    @Test
    void ef16_panierMultiVendeurs() {
        panierService.ajouter(offreAwa.getId(), 2);
        Panier p = panierService.ajouter(offreMoussa.getId(), 1);
        assertEquals(2, p.getLignes().size());
        assertEquals(new BigDecimal("4500.00"), p.total());
    }

    @Test
    void rg04_quantiteAuPanierLimiteeAuStockDisponible() {
        assertThrows(StockInsuffisantException.class, () -> panierService.ajouter(offreMoussa.getId(), 6));
        panierService.ajouter(offreMoussa.getId(), 3);
        // le cumul compte aussi
        assertThrows(StockInsuffisantException.class, () -> panierService.ajouter(offreMoussa.getId(), 3));
    }

    @Test
    void rg04_offreInactiveRefusee() {
        offreAwa.setActive(false);
        assertThrows(ValidationException.class, () -> panierService.ajouter(offreAwa.getId(), 1));
    }

    @Test
    void ef16_modifierEtRetirer() {
        panierService.ajouter(offreAwa.getId(), 2);
        assertEquals(5, panierService.modifier(offreAwa.getId(), 5).getLignes().get(0).getQuantite());
        assertTrue(panierService.modifier(offreAwa.getId(), 0).getLignes().isEmpty());
    }

    @Test
    void ef17_commandeDecoupeeParVendeur() {
        panierService.ajouter(offreAwa.getId(), 2);
        panierService.ajouter(offreMoussa.getId(), 1);
        Commande cmd = commandeService.passerCommande(adresseFatou.getId());
        assertEquals(StatutCommande.EN_ATTENTE_PAIEMENT, cmd.getStatut());
        assertEquals(2, cmd.getSousCommandes().size());
        assertEquals(new BigDecimal("4500.00"), cmd.getTotal());
        BigDecimal somme = cmd.getSousCommandes().stream().map(SousCommande::getSousTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        assertEquals(cmd.getTotal(), somme);
        assertTrue(panierService.voir().getLignes().isEmpty(), "le panier est vide apres la commande");
    }

    @Test
    void ef14_stockReserveALaCommande() {
        panierService.ajouter(offreAwa.getId(), 4);
        commandeService.passerCommande(adresseFatou.getId());
        assertEquals(4, offreAwa.getStockReserve());
        assertEquals(6, offreAwa.stockDisponible());
        assertEquals(10, offreAwa.getStockPhysique());
        assertEquals(TypeMouvement.RESERVATION, mouvements.liste.get(0).getType());
    }

    @Test
    void rg05_prixFigeDansLaLigneDeCommande() {
        panierService.ajouter(offreAwa.getId(), 1);
        Commande cmd = commandeService.passerCommande(adresseFatou.getId());
        offreAwa.setPrix(new BigDecimal("9999.00"));
        Commande relue = commandeService.detail(cmd.getId());
        assertEquals(new BigDecimal("1000.00"), relue.getSousCommandes().get(0).getLignes().get(0).getPrixUnitaire());
        assertEquals(new BigDecimal("1000.00"), relue.getTotal());
    }

    @Test
    void rg03_commandeRefuseeSiLeStockADisparuEntreTemps() {
        panierService.ajouter(offreMoussa.getId(), 5);
        offreMoussa.reserver(1); // une autre commande a pris une unite
        assertThrows(StockInsuffisantException.class, () -> commandeService.passerCommande(adresseFatou.getId()));
    }

    @Test
    void panierVideRefuse() {
        assertThrows(ValidationException.class, () -> commandeService.passerCommande(adresseFatou.getId()));
    }

    @Test
    void adresseDUnAutreClientRefusee() {
        Session.ouvrir(ibou);
        panierService.ajouter(offreAwa.getId(), 1);
        assertThrows(AccesRefuseException.class, () -> commandeService.passerCommande(adresseFatou.getId()));
    }

    @Test
    void rg08_tauxDuVendeurPrioritaire() {
        Boutique b = boutique(5, "Boutique 12 %", new BigDecimal("0.12"));
        long catAvecTaux = categorie(null, new BigDecimal("0.05"));
        Offre o = offre(b, catAvecTaux, "1000.00", 5);
        panierService.ajouter(o.getId(), 1);
        LigneCommande l = commandeService.passerCommande(adresseFatou.getId()).getSousCommandes().get(0).getLignes().get(0);
        assertEquals(new BigDecimal("0.12"), l.getTauxCommission());
    }

    @Test
    void rg08_tauxDeLaCategorieSinonDuParentSinonDefaut() {
        Boutique b = boutique(5, "Sans taux", null);
        long parent = categorie(null, new BigDecimal("0.05"));
        long enfant = categorie(parent, null);          // herite du taux du parent
        long sansTaux = categorie(null, null);          // taux par defaut de la plateforme
        Offre oEnfant = offre(b, enfant, "1000.00", 5);
        Offre oDefaut = offre(b, sansTaux, "1000.00", 5);
        panierService.ajouter(oEnfant.getId(), 1);
        panierService.ajouter(oDefaut.getId(), 1);
        Commande cmd = commandeService.passerCommande(adresseFatou.getId());
        List<LigneCommande> lignes = cmd.getSousCommandes().get(0).getLignes();
        assertEquals(new BigDecimal("0.05"), lignes.get(0).getTauxCommission());
        assertEquals(new BigDecimal("0.10"), lignes.get(1).getTauxCommission());
    }

    @Test
    void rg09_commissionEtNetCalculesParLigne() {
        panierService.ajouter(offreAwa.getId(), 3);
        LigneCommande l = commandeService.passerCommande(adresseFatou.getId()).getSousCommandes().get(0).getLignes().get(0);
        assertEquals(new BigDecimal("300.00"), l.getCommission());
        assertEquals(new BigDecimal("2700.00"), l.getNetVendeur());
    }

    @Test
    void rg06_commandeNonPayeeExpireEtLibereLeStock() {
        panierService.ajouter(offreAwa.getId(), 4);
        Commande cmd = commandeService.passerCommande(adresseFatou.getId());
        maintenant = maintenant.plusMinutes(14);
        assertEquals(0, commandeService.expirerCommandesNonPayees());
        maintenant = maintenant.plusMinutes(2);
        assertEquals(1, commandeService.expirerCommandesNonPayees());
        assertEquals(StatutCommande.EXPIREE, commandes.parId.get(cmd.getId()).getStatut());
        assertEquals(0, offreAwa.getStockReserve());
        assertEquals(10, offreAwa.stockDisponible());
    }

    @Test
    void ef19_annulationLibereLeStock() {
        panierService.ajouter(offreAwa.getId(), 4);
        Commande cmd = commandeService.passerCommande(adresseFatou.getId());
        commandeService.annuler(cmd.getId());
        assertEquals(StatutCommande.ANNULEE, commandes.parId.get(cmd.getId()).getStatut());
        assertEquals(0, offreAwa.getStockReserve());
        assertEquals(StatutSousCommande.ANNULEE, cmd.getSousCommandes().get(0).getStatut());
    }

    @Test
    void rg11_annulationRefuseeSiUneSousCommandeEstExpediee() {
        panierService.ajouter(offreAwa.getId(), 1);
        panierService.ajouter(offreMoussa.getId(), 1);
        Commande cmd = commandeService.passerCommande(adresseFatou.getId());
        cmd.getSousCommandes().get(0).setStatut(StatutSousCommande.EXPEDIEE);
        assertThrows(RegleMetierException.class, () -> commandeService.annuler(cmd.getId()));
        assertEquals(1, offreAwa.getStockReserve(), "rien n'est libere si l'annulation est refusee");
    }

    @Test
    void ef18_historiqueDuClientSeulementEtPagine() {
        for (int i = 0; i < 3; i++) {
            panierService.ajouter(offreAwa.getId(), 1);
            commandeService.passerCommande(adresseFatou.getId());
        }
        assertEquals(3, commandeService.mesCommandes(0, 50).size());
        assertEquals(2, commandeService.mesCommandes(0, 2).size());
        assertEquals(1, commandeService.mesCommandes(1, 2).size());
        Session.ouvrir(ibou);
        assertTrue(commandeService.mesCommandes(0, 50).isEmpty());
    }

    @Test
    void ef18_detailRefuseAUnAutreClient() {
        panierService.ajouter(offreAwa.getId(), 1);
        Commande cmd = commandeService.passerCommande(adresseFatou.getId());
        Session.ouvrir(ibou);
        assertThrows(AccesRefuseException.class, () -> commandeService.detail(cmd.getId()));
    }

    @Test
    void ef18_leVendeurNeVoitQueSesSousCommandes() {
        panierService.ajouter(offreAwa.getId(), 1);
        panierService.ajouter(offreMoussa.getId(), 1);
        commandeService.passerCommande(adresseFatou.getId());
        Utilisateur awa = utilisateur(3, "Awa", Role.VENDEUR);
        Session.ouvrir(awa);
        List<SousCommande> vues = commandeService.mesSousCommandes(0, 50);
        assertEquals(1, vues.size());
        assertEquals(offreAwa.getBoutiqueId(), vues.get(0).getBoutiqueId());
    }

    @Test
    void taillePageMaximale50() {
        assertEquals(50, CommandeService.TAILLE_PAGE_MAX);
    }

    @Test
    void rg12_commandeLivreeQuandToutesSesSousCommandesLe_sont() {
        panierService.ajouter(offreAwa.getId(), 1);
        panierService.ajouter(offreMoussa.getId(), 1);
        Commande cmd = commandeService.passerCommande(adresseFatou.getId());
        cmd.getSousCommandes().forEach(sc -> sc.setStatut(StatutSousCommande.LIVREE));
        cmd.recalculerStatut();
        assertEquals(StatutCommande.LIVREE, cmd.getStatut());
    }
}
