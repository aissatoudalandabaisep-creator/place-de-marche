package ui;

import javax.swing.*;
import java.awt.*;
import modele.Utilisateur;
import service.CompteService;

public class FenetreAccueil extends JFrame {

    private final Utilisateur utilisateur;
    private final CompteService compteService;

    public FenetreAccueil(Utilisateur utilisateur,
                          CompteService compteService) {
        this.utilisateur = utilisateur;
        this.compteService = compteService;

        setTitle("Place de Marché - Accueil");
        setSize(550, 350);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        construireInterface();
    }

    private void construireInterface() {
        JPanel panneau = new JPanel(new GridBagLayout());
        panneau.setBackground(Color.WHITE);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.insets = new Insets(12, 10, 12, 10);

        JLabel titre = new JLabel("Bienvenue sur Place de Marché !");
        titre.setFont(new Font("Arial", Font.BOLD, 22));
        gbc.gridy = 0;
        panneau.add(titre, gbc);

        JLabel nom = new JLabel("Nom : " + utilisateur.getNom());
        nom.setFont(new Font("Arial", Font.PLAIN, 16));
        gbc.gridy = 1;
        panneau.add(nom, gbc);

        JLabel email = new JLabel("E-mail : " + utilisateur.getEmail());
        email.setFont(new Font("Arial", Font.PLAIN, 16));
        gbc.gridy = 2;
        panneau.add(email, gbc);

        JLabel role = new JLabel("Rôle : " + utilisateur.getRole());
        role.setFont(new Font("Arial", Font.BOLD, 16));
        gbc.gridy = 3;
        panneau.add(role, gbc);

        JButton boutonDeconnexion = new JButton("Se déconnecter");
        gbc.gridy = 4;
        panneau.add(boutonDeconnexion, gbc);

        boutonDeconnexion.addActionListener(e -> {
            compteService.deconnecter();
            new FenetreConnexion(compteService).setVisible(true);
            dispose();
        });

        add(panneau);
    }
}