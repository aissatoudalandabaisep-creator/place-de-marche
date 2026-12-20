package ui;

import dao.UtilisateurDao;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import modele.Boutique;
import modele.StatutBoutique;
import modele.Utilisateur;
import service.BoutiqueService;
import service.CompteService;

public class FenetreAdmin extends JFrame {

    private final BoutiqueService boutiqueService;
    private final UtilisateurDao utilisateurDao;
    private final CompteService compteService;

    private final JComboBox<String> filtreStatut = new JComboBox<>(
        new String[]{
            "Toutes les boutiques",
            "En attente",
            "Validées",
            "Suspendues"
        }
    );

    private final DefaultTableModel modele = new DefaultTableModel(
        new Object[]{"ID", "Boutique", "Propriétaire", "E-mail", "Statut"}, 0
    ) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };

    private final JTable tableau = new JTable(modele);

    private final JButton boutonValider = new JButton("Valider");
    private final JButton boutonSuspendre = new JButton("Suspendre");
    private final JButton boutonReactiver = new JButton("Réactiver");

    public FenetreAdmin(
            Utilisateur utilisateur,
            CompteService compteService,
            BoutiqueService boutiqueService,
            UtilisateurDao utilisateurDao) {

        this.compteService = compteService;
        this.boutiqueService = boutiqueService;
        this.utilisateurDao = utilisateurDao;

        setTitle("Place de Marché - Administration");
        setSize(1000, 570);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        construireInterface(utilisateur);
        chargerBoutiques();
    }

    private void construireInterface(Utilisateur utilisateur) {

        JPanel principal = new JPanel(new BorderLayout(10, 15));
        principal.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        JLabel titre = new JLabel(
            "Tableau de bord administrateur - " + utilisateur.getNom()
        );
        titre.setFont(new Font("Arial", Font.BOLD, 20));

        JPanel haut = new JPanel(new BorderLayout(10, 10));
        haut.add(titre, BorderLayout.NORTH);

        JPanel filtre = new JPanel(new FlowLayout(FlowLayout.LEFT));
        filtre.add(new JLabel("Filtrer par statut :"));
        filtre.add(filtreStatut);

        haut.add(filtre, BorderLayout.SOUTH);
        principal.add(haut, BorderLayout.NORTH);

        tableau.setRowHeight(28);
        tableau.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tableau.setAutoCreateRowSorter(true);

        principal.add(new JScrollPane(tableau), BorderLayout.CENTER);

        JPanel boutons = new JPanel(new FlowLayout(FlowLayout.RIGHT));

        JButton actualiser = new JButton("Actualiser");
        JButton deconnexion = new JButton("Se déconnecter");

        boutons.add(boutonValider);
        boutons.add(boutonSuspendre);
        boutons.add(boutonReactiver);
        boutons.add(actualiser);
        boutons.add(deconnexion);

        principal.add(boutons, BorderLayout.SOUTH);

        filtreStatut.addActionListener(e -> chargerBoutiques());
        actualiser.addActionListener(e -> chargerBoutiques());

        tableau.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                adapterBoutons();
            }
        });

        boutonValider.addActionListener(e -> validerBoutique());
        boutonSuspendre.addActionListener(e -> suspendreBoutique());
        boutonReactiver.addActionListener(e -> reactiverBoutique());

        deconnexion.addActionListener(e -> {
            compteService.deconnecter();
            new FenetreConnexion(compteService).setVisible(true);
            dispose();
        });

        add(principal);
        adapterBoutons();
    }

    private void chargerBoutiques() {

        modele.setRowCount(0);

        try {
            String choix = (String) filtreStatut.getSelectedItem();

            java.util.List<Boutique> boutiques;

            if ("En attente".equals(choix)) {
                boutiques = boutiqueService.boutiquesParStatut(
                    StatutBoutique.EN_ATTENTE
                );
            } else if ("Validées".equals(choix)) {
                boutiques = boutiqueService.boutiquesParStatut(
                    StatutBoutique.VALIDEE
                );
            } else if ("Suspendues".equals(choix)) {
                boutiques = boutiqueService.boutiquesParStatut(
                    StatutBoutique.SUSPENDUE
                );
            } else {
                boutiques = boutiqueService.toutesLesBoutiques();
            }

            for (Boutique boutique : boutiques) {

                Utilisateur proprietaire = utilisateurDao
                    .trouverParId(boutique.getProprietaireId())
                    .orElse(null);

                modele.addRow(new Object[]{
                    boutique.getId(),
                    boutique.getNom(),
                    proprietaire == null
                        ? "Inconnu" : proprietaire.getNom(),
                    proprietaire == null
                        ? "" : proprietaire.getEmail(),
                    boutique.getStatut()
                });
            }

            adapterBoutons();

        } catch (RuntimeException e) {
            JOptionPane.showMessageDialog(
                this,
                e.getMessage(),
                "Erreur de chargement",
                JOptionPane.ERROR_MESSAGE
            );
        }
    }

    private void adapterBoutons() {

        int ligne = tableau.getSelectedRow();

        boutonValider.setEnabled(false);
        boutonSuspendre.setEnabled(false);
        boutonReactiver.setEnabled(false);

        if (ligne == -1) {
            return;
        }

        int ligneModele = tableau.convertRowIndexToModel(ligne);
        String statut = String.valueOf(
            modele.getValueAt(ligneModele, 4)
        );

        if (StatutBoutique.EN_ATTENTE.toString().equals(statut)) {
            boutonValider.setEnabled(true);
        } else if (StatutBoutique.VALIDEE.toString().equals(statut)) {
            boutonSuspendre.setEnabled(true);
        } else if (StatutBoutique.SUSPENDUE.toString().equals(statut)) {
            boutonReactiver.setEnabled(true);
        }
    }

    private Long boutiqueSelectionnee() {

        int ligne = tableau.getSelectedRow();

        if (ligne == -1) {
            JOptionPane.showMessageDialog(
                this,
                "Sélectionnez une boutique dans le tableau."
            );
            return null;
        }

        int ligneModele = tableau.convertRowIndexToModel(ligne);

        return ((Number) modele.getValueAt(ligneModele, 0)).longValue();
    }

    private boolean confirmer(String message) {

        return JOptionPane.showConfirmDialog(
            this,
            message,
            "Confirmation",
            JOptionPane.YES_NO_OPTION
        ) == JOptionPane.YES_OPTION;
    }

    private void validerBoutique() {

        Long id = boutiqueSelectionnee();

        if (id == null || !confirmer(
            "Voulez-vous vraiment valider cette boutique ?")) {
            return;
        }

        try {
            boutiqueService.valider(id);

            JOptionPane.showMessageDialog(
                this,
                "Boutique validée avec succès !"
            );

            chargerBoutiques();

        } catch (RuntimeException e) {
            afficherErreur(e);
        }
    }

    private void suspendreBoutique() {

        Long id = boutiqueSelectionnee();

        if (id == null || !confirmer(
            "Voulez-vous vraiment suspendre cette boutique ?\n"
            + "Toutes ses offres seront désactivées.")) {
            return;
        }

        try {
            boutiqueService.suspendre(id);

            JOptionPane.showMessageDialog(
                this,
                "Boutique suspendue avec succès !"
            );

            chargerBoutiques();

        } catch (RuntimeException e) {
            afficherErreur(e);
        }
    }

    private void reactiverBoutique() {

        Long id = boutiqueSelectionnee();

        if (id == null || !confirmer(
            "Voulez-vous vraiment réactiver cette boutique ?")) {
            return;
        }

        try {
            boutiqueService.reactiver(id);

            JOptionPane.showMessageDialog(
                this,
                "Boutique réactivée avec succès !"
            );

            chargerBoutiques();

        } catch (RuntimeException e) {
            afficherErreur(e);
        }
    }

    private void afficherErreur(RuntimeException e) {

        JOptionPane.showMessageDialog(
            this,
            e.getMessage(),
            "Erreur",
            JOptionPane.ERROR_MESSAGE
        );
    }
}