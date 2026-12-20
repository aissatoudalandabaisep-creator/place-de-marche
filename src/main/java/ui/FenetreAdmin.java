package ui;

import dao.UtilisateurDao;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import modele.Boutique;
import modele.Utilisateur;
import service.BoutiqueService;
import service.CompteService;

public class FenetreAdmin extends JFrame {

    private final BoutiqueService boutiqueService;
    private final UtilisateurDao utilisateurDao;
    private final CompteService compteService;

    private final DefaultTableModel modele = new DefaultTableModel(
        new Object[]{"ID", "Boutique", "Proprietaire", "E-mail"}, 0
    ) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };

    private final JTable tableau = new JTable(modele);

    public FenetreAdmin(
            Utilisateur utilisateur,
            CompteService compteService,
            BoutiqueService boutiqueService,
            UtilisateurDao utilisateurDao) {

        this.compteService = compteService;
        this.boutiqueService = boutiqueService;
        this.utilisateurDao = utilisateurDao;

        setTitle("Place de Marche - Administration");
        setSize(850, 500);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        construireInterface(utilisateur);
        chargerDemandes();
    }

    private void construireInterface(Utilisateur utilisateur) {

        JPanel principal = new JPanel(new BorderLayout(10, 15));
        principal.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        JLabel titre = new JLabel(
            "Tableau de bord administrateur - " + utilisateur.getNom()
        );
        titre.setFont(new java.awt.Font("Arial", java.awt.Font.BOLD, 20));

        principal.add(titre, BorderLayout.NORTH);

        tableau.setRowHeight(28);
        tableau.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        principal.add(new JScrollPane(tableau), BorderLayout.CENTER);

        JPanel boutons = new JPanel(new FlowLayout(FlowLayout.RIGHT));

        JButton actualiser = new JButton("Actualiser");
        JButton valider = new JButton("Valider la boutique");
        JButton deconnexion = new JButton("Se deconnecter");

        boutons.add(actualiser);
        boutons.add(valider);
        boutons.add(deconnexion);

        principal.add(boutons, BorderLayout.SOUTH);

        actualiser.addActionListener(e -> chargerDemandes());
        valider.addActionListener(e -> validerBoutique());

        deconnexion.addActionListener(e -> {
            compteService.deconnecter();
            new FenetreConnexion(compteService).setVisible(true);
            dispose();
        });

        add(principal);
    }

    private void chargerDemandes() {

        modele.setRowCount(0);

        try {
            for (Boutique boutique : boutiqueService.boutiquesEnAttente()) {

                Utilisateur proprietaire = utilisateurDao
                    .trouverParId(boutique.getProprietaireId())
                    .orElse(null);

                modele.addRow(new Object[]{
                    boutique.getId(),
                    boutique.getNom(),
                    proprietaire == null ? "Inconnu" : proprietaire.getNom(),
                    proprietaire == null ? "" : proprietaire.getEmail()
                });
            }

            if (modele.getRowCount() == 0) {
                JOptionPane.showMessageDialog(
                    this,
                    "Aucune boutique en attente de validation."
                );
            }

        } catch (RuntimeException e) {
            JOptionPane.showMessageDialog(
                this,
                e.getMessage(),
                "Erreur",
                JOptionPane.ERROR_MESSAGE
            );
        }
    }

    private void validerBoutique() {

        int ligne = tableau.getSelectedRow();

        if (ligne == -1) {
            JOptionPane.showMessageDialog(
                this,
                "Selectionnez une boutique dans la liste."
            );
            return;
        }

        long boutiqueId = ((Number) modele.getValueAt(ligne, 0)).longValue();

        int choix = JOptionPane.showConfirmDialog(
            this,
            "Voulez-vous vraiment valider cette boutique ?",
            "Confirmation",
            JOptionPane.YES_NO_OPTION
        );

        if (choix != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            boutiqueService.valider(boutiqueId);

            JOptionPane.showMessageDialog(
                this,
                "Boutique validee avec succes !"
            );

            chargerDemandes();

        } catch (RuntimeException e) {
            JOptionPane.showMessageDialog(
                this,
                e.getMessage(),
                "Erreur de validation",
                JOptionPane.ERROR_MESSAGE
            );
        }
    }
}