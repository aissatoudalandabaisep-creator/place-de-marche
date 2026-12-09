package ui;

import dao.BoutiqueDaoJdbc;
import dao.CategorieDaoJdbc;
import dao.MouvementStockDaoJdbc;
import dao.OffreDaoJdbc;
import dao.ProduitDaoJdbc;
import dao.UtilisateurDaoJdbc;
import java.math.BigDecimal;
import java.util.Map;
import modele.Boutique;
import modele.Categorie;
import modele.EtatOffre;
import modele.IdentifiantsInvalidesException;
import modele.Offre;
import modele.Produit;
import modele.RegleMetierException;
import service.BoutiqueService;
import service.CatalogueService;
import service.CompteService;
import service.StockService;
import service.Transaction;
import service.TransactionJdbc;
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
    }
}
