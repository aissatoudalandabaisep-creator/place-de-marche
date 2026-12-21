package ui;

import javax.swing.*;
import java.awt.*;

public class FenetreConnexion extends JFrame {

    public FenetreConnexion() {
        setTitle("Place de marché - Connexion");
        setSize(400, 300);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null); // Centre la fenêtre

        // Le panneau principal
        JPanel panneau = new JPanel();
        panneau.setLayout(new GridLayout(4, 2, 10, 10));
        panneau.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        // Les champs
        JLabel labelEmail = new JLabel("Email :");
        JTextField champEmail = new JTextField("admin@marche.sn");

        JLabel labelMdp = new JLabel("Mot de passe :");
        JPasswordField champMdp = new JPasswordField("admin123");

        JButton boutonConnecter = new JButton("Se connecter");
        JLabel message = new JLabel("");

        // Quand on clique sur le bouton
        boutonConnecter.addActionListener(e -> {
            String email = champEmail.getText();
            String mdp = new String(champMdp.getPassword());
            if (email.equals("admin@marche.sn") && mdp.equals("admin123")) {
                message.setText("Connexion réussie ! Bienvenue Admin");
            } else {
                message.setText("Email ou mot de passe incorrect");
            }
        });

        panneau.add(labelEmail);
        panneau.add(champEmail);
        panneau.add(labelMdp);
        panneau.add(champMdp);
        panneau.add(boutonConnecter);
        panneau.add(message);

        add(panneau);
    }
}


    

