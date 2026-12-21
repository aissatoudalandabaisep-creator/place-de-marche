package service;

import dao.BoutiqueDao;
import dao.CommandeDao;
import dao.ExpeditionDao;
import java.sql.Connection;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import modele.AccesRefuseException;
import modele.Boutique;
import modele.Commande;
import modele.EvenementSuivi;
import modele.Expedition;
import modele.Role;
import modele.SousCommande;
import modele.StatutCommande;
import modele.StatutSousCommande;
import modele.TypeEvenement;
import modele.Utilisateur;
import modele.ValidationException;
import util.Session;

/** Module G : preparation et expedition par le vendeur (EF-25), suivi par evenements (EF-26, EF-27), RG-12, RG-13. */
public class LivraisonService {

    private final Transaction tx;
    private final BoutiqueDao boutiques;
    private final CommandeDao commandes;
    private final ExpeditionDao expeditions;
    private final Transporteur transporteur;
    private final Supplier<LocalDateTime> horloge;

    public LivraisonService(Transaction tx, BoutiqueDao boutiques, CommandeDao commandes, ExpeditionDao expeditions,
                            Transporteur transporteur, Supplier<LocalDateTime> horloge) {
        this.tx = tx;
        this.boutiques = boutiques;
        this.commandes = commandes;
        this.expeditions = expeditions;
        this.transporteur = transporteur;
        this.horloge = horloge;
    }

    public LivraisonService(Transaction tx, BoutiqueDao boutiques, CommandeDao commandes, ExpeditionDao expeditions,
                            Transporteur transporteur) {
        this(tx, boutiques, commandes, expeditions, transporteur, LocalDateTime::now);
    }

    /** PAYEE -> EN_PREPARATION (RG-13). */
    public void commencerPreparation(long sousCommandeId) {
        tx.executer(c -> {
            SousCommande sc = sousCommandeDuVendeur(c, sousCommandeId);
            sc.changerStatut(StatutSousCommande.EN_PREPARATION);
            commandes.changerStatutSousCommande(c, sc.getId(), StatutSousCommande.EN_PREPARATION);
            return null;
        });
    }

    /** EF-25 : le vendeur cree l'expedition (transporteur, numero de suivi) ; EN_PREPARATION -> EXPEDIEE (RG-13). */
    public Expedition creerExpedition(long sousCommandeId) {
        LocalDateTime maintenant = horloge.get();
        return tx.executer(c -> {
            SousCommande sc = sousCommandeDuVendeur(c, sousCommandeId);
            sc.changerStatut(StatutSousCommande.EXPEDIEE);
            Expedition e = new Expedition();
            e.setSousCommandeId(sc.getId());
            e.setTransporteur(transporteur.nom());
            e.setNumeroSuivi(transporteur.genererNumeroSuivi());
            e.getEvenements().add(evenement(TypeEvenement.PREPAREE, maintenant, "Colis prepare"));
            e.getEvenements().add(evenement(TypeEvenement.EXPEDIEE, maintenant, "Colis remis au transporteur"));
            expeditions.creer(c, e);
            commandes.changerStatutSousCommande(c, sc.getId(), StatutSousCommande.EXPEDIEE);
            return e;
        });
    }

    /** EF-27 : le client consulte l'historique de suivi de chacun de ses colis. */
    public List<Expedition> suivi(long commandeId) {
        Utilisateur u = Session.exigerRole(Role.CLIENT, Role.VENDEUR);
        return tx.executer(c -> {
            Commande cmd = commandes.trouverParId(c, commandeId)
                    .orElseThrow(() -> new ValidationException("commande", "Commande introuvable"));
            if (!cmd.getClientId().equals(u.getId())) throw new AccesRefuseException("Cette commande ne vous appartient pas");
            List<Expedition> resultat = new ArrayList<>();
            for (SousCommande sc : cmd.getSousCommandes()) {
                expeditions.trouverParSousCommande(c, sc.getId()).ifPresent(resultat::add);
            }
            return resultat;
        });
    }

    /**
     * EF-26 : interroge le transporteur (acteur systeme, sans session) et enregistre les nouveaux evenements.
     * Une sous-commande LIVREE peut faire passer la commande a LIVREE (RG-12). Renvoie le nombre d'evenements ajoutes.
     */
    public int synchroniserSuivi() {
        LocalDateTime maintenant = horloge.get();
        List<Expedition> enCours = tx.executer(c -> expeditions.listerEnCours(c));
        int ajoutes = 0;
        for (Expedition e : enCours) {
            boolean ajoute = tx.executer(c -> {
                Expedition complete = expeditions.trouverParSousCommande(c, e.getSousCommandeId()).orElseThrow();
                TypeEvenement dernier = complete.getEvenements().get(complete.getEvenements().size() - 1).getType();
                Optional<TypeEvenement> suivant = transporteur.evenementSuivant(complete.getNumeroSuivi(), dernier);
                if (suivant.isEmpty()) return false;
                EvenementSuivi ev = evenement(suivant.get(), maintenant, libelle(suivant.get()));
                ev.setExpeditionId(complete.getId());
                expeditions.ajouterEvenement(c, ev);
                if (suivant.get() == TypeEvenement.LIVREE) marquerLivree(c, complete.getSousCommandeId());
                return true;
            });
            if (ajoute) ajoutes++;
        }
        return ajoutes;
    }

    // ---- interne ----

    private void marquerLivree(Connection c, long sousCommandeId) {
        Commande cmd = commandes.trouverParSousCommande(c, sousCommandeId).orElseThrow();
        for (SousCommande sc : cmd.getSousCommandes()) {
            if (sc.getId() == sousCommandeId) sc.changerStatut(StatutSousCommande.LIVREE);
        }
        commandes.changerStatutSousCommande(c, sousCommandeId, StatutSousCommande.LIVREE);
        cmd.recalculerStatut();                                                       // RG-12
        if (cmd.getStatut() == StatutCommande.LIVREE) commandes.changerStatut(c, cmd.getId(), StatutCommande.LIVREE);
    }

    /** RG-15 : un vendeur ne traite que les sous-commandes de sa propre boutique. */
    private SousCommande sousCommandeDuVendeur(Connection c, long sousCommandeId) {
        Boutique b = Autorisations.boutiqueDuVendeur(boutiques, c);
        Commande cmd = commandes.trouverParSousCommande(c, sousCommandeId)
                .orElseThrow(() -> new ValidationException("sousCommande", "Sous-commande introuvable"));
        for (SousCommande sc : cmd.getSousCommandes()) {
            if (sc.getId() == sousCommandeId) {
                if (!sc.getBoutiqueId().equals(b.getId())) throw new AccesRefuseException("Cette sous-commande ne vous appartient pas");
                return sc;
            }
        }
        throw new ValidationException("sousCommande", "Sous-commande introuvable");
    }

    private EvenementSuivi evenement(TypeEvenement type, LocalDateTime date, String commentaire) {
        EvenementSuivi ev = new EvenementSuivi();
        ev.setType(type);
        ev.setDateEvenement(date);
        ev.setCommentaire(commentaire);
        return ev;
    }

    private String libelle(TypeEvenement t) {
        switch (t) {
            case EN_TRANSIT: return "Colis en transit";
            case LIVREE:     return "Colis livre";
            case ECHEC:      return "Echec de livraison";
            default:         return t.name();
        }
    }
}
