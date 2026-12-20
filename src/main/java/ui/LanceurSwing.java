package ui;

import javax.swing.SwingUtilities;
import service.CompteService;
import dao.UtilisateurDaoJdbc;

public class LanceurSwing {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            CompteService compteService =
                    new CompteService(new UtilisateurDaoJdbc());

            FenetreConnexion fenetre =
                    new FenetreConnexion(compteService);

            fenetre.setVisible(true);
        });
    }
}