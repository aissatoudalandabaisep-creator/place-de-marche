package ui;

import dao.UtilisateurDaoJdbc;
import modele.IdentifiantsInvalidesException;
import modele.RegleMetierException;
import modele.Utilisateur;
import service.CompteService;
import util.ConnectionPool;

/** Point d'entree provisoire : demonstration inscription / connexion (EF-01) en attendant l'interface graphique. */
public class Main {

    public static void main(String[] args) {
        CompteService comptes = new CompteService(new UtilisateurDaoJdbc());
        String email = "test" + System.currentTimeMillis() + "@exemple.sn";
        try {
            Utilisateur u = comptes.inscrire("Awa Diop", email, "motdepasse1", "770000000");
            System.out.println("Inscription OK : id=" + u.getId() + ", role=" + u.getRole());

            Utilisateur connecte = comptes.connecter(email, "motdepasse1");
            System.out.println("Connexion OK : " + connecte.getNom());

            try {
                comptes.connecter(email, "mauvais");
            } catch (IdentifiantsInvalidesException e) {
                System.out.println("Mauvais mot de passe refuse : " + e.getMessage());
            }
            try {
                comptes.inscrire("Awa Diop", email, "motdepasse1", null);
            } catch (RegleMetierException e) {
                System.out.println("Doublon refuse : " + e.getMessage());
            }
        } finally {
            ConnectionPool.getInstance().fermer();
        }
    }
}
