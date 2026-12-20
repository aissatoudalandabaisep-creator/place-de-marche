package ui;

import dao.BoutiqueDaoJdbc;
import dao.OffreDaoJdbc;
import dao.UtilisateurDaoJdbc;
import javax.swing.*;
import java.awt.*;
import modele.Role;
import modele.Utilisateur;
import service.BoutiqueService;
import service.CompteService;
import service.TransactionJdbc;

public class FenetreConnexion extends JFrame {

    private final CompteService compteService;
    private JTextField champEmail;
    private JPasswordField champMotDePasse;

    public FenetreConnexion(CompteService compteService) {
        this.compteService = compteService;

        setTitle("Place de Marché - Connexion");
        setSize(430, 330);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setResizable(false);

        construireInterface();
    }

    private void construireInterface() {
        JPanel panneau = new JPanel(new GridBagLayout());
        panneau.setBorder(BorderFactory.createEmptyBorder(25, 35, 25, 35));
        panneau.setBackground(Color.WHITE);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(8, 5, 8, 5);
        gbc.gridx = 0;
        gbc.gridwidth = 2;

        JLabel titre = new JLabel("PLACE DE MARCHÉ", SwingConstants.CENTER);
        titre.setFont(new Font("Arial", Font.BOLD, 23));
        gbc.gridy = 0;
        panneau.add(titre, gbc);

        JLabel sousTitre = new JLabel(
                "Connectez-vous à votre compte",
                SwingConstants.CENTER
        );
        sousTitre.setForeground(Color.GRAY);
        gbc.gridy = 1;
        panneau.add(sousTitre, gbc);

        gbc.gridwidth = 1;
        gbc.gridy = 2;
        panneau.add(new JLabel("Adresse e-mail :"), gbc);

        champEmail = new JTextField(22);
        gbc.gridx = 1;
        panneau.add(champEmail, gbc);

        gbc.gridx = 0;
        gbc.gridy = 3;
        panneau.add(new JLabel("Mot de passe :"), gbc);

        champMotDePasse = new JPasswordField(22);
        gbc.gridx = 1;
        panneau.add(champMotDePasse, gbc);

        JButton boutonConnexion = new JButton("Se connecter");
        boutonConnexion.setBackground(new Color(35, 105, 180));
        boutonConnexion.setForeground(Color.WHITE);
        boutonConnexion.setFocusPainted(false);

        gbc.gridx = 0;
        gbc.gridy = 4;
        gbc.gridwidth = 2;
        gbc.insets = new Insets(18, 5, 5, 5);
        panneau.add(boutonConnexion, gbc);

        boutonConnexion.addActionListener(e -> connecter());
        getRootPane().setDefaultButton(boutonConnexion);

        add(panneau);
    }

    private void connecter() {
        String email = champEmail.getText().trim();
        String motDePasse = new String(champMotDePasse.getPassword());

        if (email.isEmpty() || motDePasse.isEmpty()) {
            JOptionPane.showMessageDialog(
                    this,
                    "Veuillez remplir tous les champs.",
                    "Champs obligatoires",
                    JOptionPane.WARNING_MESSAGE
            );
            return;
        }

        try {
            Utilisateur utilisateur =
                    compteService.connecter(email, motDePasse);

            JOptionPane.showMessageDialog(
                    this,
                    "Connexion réussie ! Bienvenue " + utilisateur.getNom()
            );

            if (utilisateur.getRole() == Role.ADMIN) {

                UtilisateurDaoJdbc utilisateurDao =
                        new UtilisateurDaoJdbc();

                BoutiqueService boutiqueService = new BoutiqueService(
                        new TransactionJdbc(),
                        new BoutiqueDaoJdbc(),
                        new OffreDaoJdbc(),
                        utilisateurDao
                );

                new FenetreAdmin(
                        utilisateur,
                        compteService,
                        boutiqueService,
                        utilisateurDao
                ).setVisible(true);

            } else {
                new FenetreAccueil(
                        utilisateur,
                        compteService
                ).setVisible(true);
            }

            dispose();

        } catch (RuntimeException e) {
            JOptionPane.showMessageDialog(
                    this,
                    e.getMessage(),
                    "Échec de connexion",
                    JOptionPane.ERROR_MESSAGE
            );
            champMotDePasse.setText("");
        }
    }
}