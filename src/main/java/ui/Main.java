package ui;

import dao.AdresseDaoJdbc;
import dao.AvisDaoJdbc;
import dao.BoutiqueDaoJdbc;
import dao.CategorieDaoJdbc;
import dao.CommandeDaoJdbc;
import dao.ExpeditionDaoJdbc;
import dao.MouvementStockDaoJdbc;
import dao.OffreDaoJdbc;
import dao.PanierDaoJdbc;
import dao.PaiementDaoJdbc;
import dao.ParametreDaoJdbc;
import dao.ProduitDaoJdbc;
import dao.UtilisateurDaoJdbc;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import modele.Adresse;
import modele.Boutique;
import modele.Categorie;
import modele.Commande;
import modele.EtatOffre;
import modele.EvenementSuivi;
import modele.Expedition;
import modele.IdentifiantsInvalidesException;
import modele.LigneCommande;
import modele.Offre;
import modele.Paiement;
import modele.Produit;
import modele.RegleMetierException;
import modele.Releve;
import service.AdresseService;
import service.AvisService;
import service.BoutiqueService;
import service.CatalogueService;
import service.CommandeService;
import service.CommissionService;
import service.CompteService;
import service.LivraisonService;
import service.PaiementService;
import service.PanierService;
import service.PasserelleSimulee;
import service.ReleveService;
import service.StockService;
import service.Transaction;
import service.TransactionJdbc;
import service.TransporteurSimule;
import util.ConnectionPool;

/** Point d'entree provisoire : scenario catalogue complet en console, en attendant l'interface graphique. */
public class Main {

    public static void main(String[] args) {
        UtilisateurDaoJdbc utilisateurs = new UtilisateurDaoJdbc();
        BoutiqueDaoJdbc boutiques = new BoutiqueDaoJdbc();
        OffreDaoJdbc offres = new OffreDaoJdbc();
        MouvementStockDaoJdbc mouvements = new MouvementStockDaoJdbc();
        Transaction tx = new TransactionJdbc();

        CompteService comptes = new CompteService(utilisateurs);
        BoutiqueService boutiqueService = new BoutiqueService(tx, boutiques, offres, utilisateurs);
        CatalogueService catalogue = new CatalogueService(tx, boutiques, new CategorieDaoJdbc(), new ProduitDaoJdbc(), offres, mouvements);
        StockService stock = new StockService(tx, boutiques, offres, mouvements);
        CategorieDaoJdbc categories = new CategorieDaoJdbc();
        ProduitDaoJdbc produits = new ProduitDaoJdbc();
        PanierDaoJdbc paniers = new PanierDaoJdbc();
        AdresseDaoJdbc adresses = new AdresseDaoJdbc();
        AdresseService adresseService = new AdresseService(tx, adresses);
        PanierService panierService = new PanierService(tx, paniers, offres);
        CommandeDaoJdbc commandes = new CommandeDaoJdbc();
        CommandeService commandeService = new CommandeService(tx, paniers, offres, boutiques, produits, adresses,
                commandes, mouvements, new CommissionService(categories, new ParametreDaoJdbc()));
        PaiementService paiementService = new PaiementService(tx, new PasserelleSimulee(), commandes, new PaiementDaoJdbc(),
                offres, mouvements, commandeService);
        LivraisonService livraison = new LivraisonService(tx, boutiques, commandes, new ExpeditionDaoJdbc(), new TransporteurSimule());
        AvisService avisService = new AvisService(tx, commandes, new AvisDaoJdbc());
        ReleveService releveService = new ReleveService(tx, boutiques, commandes);

        String email = "vendeur" + System.currentTimeMillis() + "@exemple.sn";
        try {
            // 1. Un client s'inscrit et demande l'ouverture d'une boutique (EF-01, EF-02)
            comptes.inscrire("Awa Diop", email, "motdepasse1", "770000000");
            comptes.connecter(email, "motdepasse1");
            Boutique b = boutiqueService.demanderOuverture("Boutique Awa", "Tissus et accessoires", "Wave 77 000 00 00");
            System.out.println("Demande d'ouverture : boutique " + b.getId() + " (" + b.getStatut() + ")");

            // 2. L'administrateur valide (EF-03) -- compte cree par sql/data.sql
            comptes.connecter("admin@marche.sn", "admin1234");
            boutiqueService.valider(b.getId());
            System.out.println("Boutique validee par l'administrateur");

            // 3. Le vendeur se reconnecte (son role est maintenant VENDEUR), cree un produit et publie une offre (EF-06, EF-07)
            comptes.connecter(email, "motdepasse1");
            Categorie cat = catalogue.categories().get(0);
            Produit p = catalogue.creerProduit(cat.getId(), "Pagne wax 6 yards", "Coton imprime", "Vlisco",
                    Map.of("couleur", "bleu", "matiere", "coton"));
            Offre o = catalogue.publierOffre(p.getId(), new BigDecimal("12500.00"), EtatOffre.NEUF, 10, 5);
            System.out.println("Offre " + o.getId() + " publiee, stock " + o.getStockPhysique());

            // 4. RG-02 : une seconde offre NEUF sur le meme produit est refusee
            try {
                catalogue.publierOffre(p.getId(), new BigDecimal("11000.00"), EtatOffre.NEUF, 1, 1);
            } catch (RegleMetierException e) {
                System.out.println("RG-02 respectee : " + e.getMessage());
            }

            // 5. Mouvements de stock et alerte (EF-13, EF-15)
            stock.entrer(o.getId(), 5);
            Offre apres = stock.sortir(o.getId(), 12);
            System.out.println("Stock apres mouvements : " + apres.getStockPhysique() + " (version " + apres.getVersion() + ")");
            System.out.println("Historique : " + stock.historique(o.getId()).size() + " mouvements");

            // 6. RG-03 : sortie superieure au stock refusee
            try {
                stock.sortir(o.getId(), 99);
            } catch (RegleMetierException e) {
                System.out.println("RG-03 respectee : " + e.getMessage());
            }

            // 6b. Un client remplit son panier, passe commande (EF-16, EF-17, RG-05, RG-08, RG-09), puis annule (EF-19)
            String emailClient = "client" + System.currentTimeMillis() + "@exemple.sn";
            comptes.inscrire("Moussa Fall", emailClient, "motdepasse2", null);
            comptes.connecter(emailClient, "motdepasse2");
            Adresse adresse = adresseService.ajouter("Maison", "Rue 10 Medina", "Dakar", "Senegal", true);
            panierService.ajouter(o.getId(), 2);
            Commande cmd = commandeService.passerCommande(adresse.getId());
            System.out.println("Commande " + cmd.getId() + " : total " + cmd.getTotal() + " (" + cmd.getStatut()
                    + "), " + cmd.getSousCommandes().size() + " sous-commande(s)");
            LigneCommande ligne = cmd.getSousCommandes().get(0).getLignes().get(0);
            System.out.println("Commission au taux " + ligne.getTauxCommission() + " : " + ligne.getCommission()
                    + ", net vendeur " + ligne.getNetVendeur());

            // 6c. Paiement avec une carte de test (EF-20, EF-21) : le stock reserve est decremente (EF-14)
            Paiement paiement = paiementService.payer(cmd.getId(), "4242424242424242");
            System.out.println("Paiement " + paiement.getStatut() + " (transaction " + paiement.getIdTransaction() + ")");

            // 6d. Le vendeur prepare et expedie (EF-25, RG-13) ; le transporteur simule le suivi (EF-26)
            comptes.connecter(email, "motdepasse1");
            long sousCommandeId = cmd.getSousCommandes().get(0).getId();
            livraison.commencerPreparation(sousCommandeId);
            Expedition exp = livraison.creerExpedition(sousCommandeId);
            System.out.println("Expedition " + exp.getNumeroSuivi() + " (" + exp.getTransporteur() + ")");
            livraison.synchroniserSuivi();
            livraison.synchroniserSuivi();

            // 6e. Le client consulte le suivi (EF-27) et donne un avis apres livraison (EF-28, RG-14)
            comptes.connecter(emailClient, "motdepasse2");
            StringBuilder etapes = new StringBuilder();
            for (EvenementSuivi ev : livraison.suivi(cmd.getId()).get(0).getEvenements()) etapes.append(ev.getType()).append(" > ");
            System.out.println("Suivi : " + etapes);
            Commande livree = commandeService.detail(cmd.getId());
            System.out.println("Commande " + livree.getStatut() + " (RG-12)");
            long ligneId = livree.getSousCommandes().get(0).getLignes().get(0).getId();
            System.out.println("Avis enregistre, note " + avisService.donnerAvis(ligneId, 5, "Tres beau tissu").getNote());

            // 6f. Releve du vendeur (EF-23)
            comptes.connecter(email, "motdepasse1");
            Releve releve = releveService.releveVendeur(LocalDate.now(), LocalDate.now());
            System.out.println("Releve : brut " + releve.getBrut() + ", commissions " + releve.getCommissions()
                    + ", net a reverser " + releve.getNet());

            // 6g. Une seconde commande, non payee, est annulee : le stock reserve est libere (EF-19)
            comptes.connecter(emailClient, "motdepasse2");
            panierService.ajouter(o.getId(), 1);
            Commande cmd2 = commandeService.passerCommande(adresse.getId());
            paiementService.annuler(cmd2.getId());
            System.out.println("Seconde commande annulee, stock reserve libere");

            // 7. RG-01 : la suspension desactive toutes les offres
            comptes.connecter("admin@marche.sn", "admin1234");
            boutiqueService.suspendre(b.getId());
            comptes.connecter(email, "motdepasse1");
            System.out.println("Apres suspension, offre active ? " + catalogue.mesOffres().get(0).isActive());
        } catch (IdentifiantsInvalidesException e) {
            System.out.println("Connexion refusee : " + e.getMessage() + " (avez-vous charge sql/data.sql ?)");
        } finally {
            ConnectionPool.getInstance().fermer();
        

        }
        javax.swing.SwingUtilities.invokeLater(() -> {
    new ui.FenetreConnexion().setVisible(true);
});
    }
}
