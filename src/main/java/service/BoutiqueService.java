package service;

import dao.BoutiqueDao;
import dao.OffreDao;
import dao.UtilisateurDao;
import java.util.ArrayList;
import java.util.List;
import modele.Boutique;
import modele.Role;
import modele.StatutBoutique;
import modele.TransitionInvalideException;
import modele.Utilisateur;
import modele.ValidationException;
import util.Session;

/** EF-02 : demande d'ouverture ; EF-03 : gestion des boutiques par l'administrateur ; RG-01. */
public class BoutiqueService {

    private final Transaction tx;
    private final BoutiqueDao boutiques;
    private final OffreDao offres;
    private final UtilisateurDao utilisateurs;

    public BoutiqueService(
            Transaction tx,
            BoutiqueDao boutiques,
            OffreDao offres,
            UtilisateurDao utilisateurs) {
        this.tx = tx;
        this.boutiques = boutiques;
        this.offres = offres;
        this.utilisateurs = utilisateurs;
    }

    public Boutique demanderOuverture(
            String nom,
            String description,
            String coordonneesReversement) {

        Utilisateur u = Session.exigerRole(Role.CLIENT);

        if (nom == null || nom.isBlank()) {
            throw new ValidationException(
                    "nom", "Le nom de la boutique est obligatoire");
        }

        if (coordonneesReversement == null
                || coordonneesReversement.isBlank()) {
            throw new ValidationException(
                    "coordonneesReversement",
                    "Les coordonnees de reversement sont obligatoires");
        }

        return tx.executer(c -> {
            if (boutiques.trouverParProprietaire(c, u.getId()).isPresent()) {
                throw new ValidationException(
                        "nom",
                        "Vous avez deja une boutique ou une demande en cours");
            }

            Boutique b = new Boutique();
            b.setProprietaireId(u.getId());
            b.setNom(nom.trim());
            b.setDescription(description);
            b.setCoordonneesReversement(coordonneesReversement.trim());
            b.setStatut(StatutBoutique.EN_ATTENTE);

            boutiques.creer(c, b);
            return b;
        });
    }

    public List<Boutique> boutiquesEnAttente() {
        return boutiquesParStatut(StatutBoutique.EN_ATTENTE);
    }

    public List<Boutique> boutiquesParStatut(StatutBoutique statut) {
        Session.exigerRole(Role.ADMIN);

        return tx.executer(c -> boutiques.listerParStatut(c, statut));
    }

    public List<Boutique> toutesLesBoutiques() {
        Session.exigerRole(Role.ADMIN);

        return tx.executer(c -> {
            List<Boutique> resultat = new ArrayList<>();

            for (StatutBoutique statut : StatutBoutique.values()) {
                resultat.addAll(boutiques.listerParStatut(c, statut));
            }

            return resultat;
        });
    }

    public void valider(long boutiqueId) {
        Session.exigerRole(Role.ADMIN);

        tx.executer(c -> {
            Boutique b = charger(c, boutiqueId);
            exigerStatut(
                    b, StatutBoutique.EN_ATTENTE, StatutBoutique.VALIDEE);

            boutiques.changerStatut(
                    c, boutiqueId, StatutBoutique.VALIDEE);

            utilisateurs.changerRole(
                    c, b.getProprietaireId(), Role.VENDEUR);

            return null;
        });
    }

    public void suspendre(long boutiqueId) {
        Session.exigerRole(Role.ADMIN);

        tx.executer(c -> {
            Boutique b = charger(c, boutiqueId);
            exigerStatut(
                    b, StatutBoutique.VALIDEE, StatutBoutique.SUSPENDUE);

            boutiques.changerStatut(
                    c, boutiqueId, StatutBoutique.SUSPENDUE);

            offres.desactiverToutesDeBoutique(c, boutiqueId);

            return null;
        });
    }

    public void reactiver(long boutiqueId) {
        Session.exigerRole(Role.ADMIN);

        tx.executer(c -> {
            Boutique b = charger(c, boutiqueId);
            exigerStatut(
                    b, StatutBoutique.SUSPENDUE, StatutBoutique.VALIDEE);

            boutiques.changerStatut(
                    c, boutiqueId, StatutBoutique.VALIDEE);

            return null;
        });
    }

    private Boutique charger(java.sql.Connection c, long id) {
        return boutiques.trouverParId(c, id).orElseThrow(
                () -> new ValidationException(
                        "boutique", "Boutique introuvable"));
    }

    private void exigerStatut(
            Boutique b,
            StatutBoutique attendu,
            StatutBoutique cible) {

        if (b.getStatut() != attendu) {
            throw new TransitionInvalideException(
                    "Transition refusee : "
                    + b.getStatut() + " -> " + cible);
        }
    }
}