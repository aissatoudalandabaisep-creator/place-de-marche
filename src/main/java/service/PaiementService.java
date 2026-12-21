package service;

import dao.CommandeDao;
import dao.MouvementStockDao;
import dao.OffreDao;
import dao.PaiementDao;
import java.sql.Connection;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Supplier;
import modele.AccesRefuseException;
import modele.Commande;
import modele.ConflitConcurrenceException;
import modele.LigneCommande;
import modele.MouvementStock;
import modele.Offre;
import modele.Paiement;
import modele.PaiementRefuseException;
import modele.RegleMetierException;
import modele.Role;
import modele.SousCommande;
import modele.StatutCommande;
import modele.StatutPaiement;
import modele.StatutSousCommande;
import modele.TypeMouvement;
import modele.Utilisateur;
import modele.ValidationException;
import util.Journal;
import util.Session;

/**
 * Module F : paiement via la passerelle (EF-20, EF-21), confirmation idempotente (RG-10),
 * stock decremente definitivement au paiement (EF-14), annulation avec remboursement total (EF-24, RG-11).
 */
public class PaiementService {

    private final Transaction tx;
    private final PasserelleDePaiement passerelle;
    private final CommandeDao commandes;
    private final PaiementDao paiements;
    private final OffreDao offres;
    private final MouvementStockDao mouvements;
    private final CommandeService commandeService;
    private final Supplier<LocalDateTime> horloge;

    public PaiementService(Transaction tx, PasserelleDePaiement passerelle, CommandeDao commandes, PaiementDao paiements,
                           OffreDao offres, MouvementStockDao mouvements, CommandeService commandeService,
                           Supplier<LocalDateTime> horloge) {
        this.tx = tx;
        this.passerelle = passerelle;
        this.commandes = commandes;
        this.paiements = paiements;
        this.offres = offres;
        this.mouvements = mouvements;
        this.commandeService = commandeService;
        this.horloge = horloge;
    }

    public PaiementService(Transaction tx, PasserelleDePaiement passerelle, CommandeDao commandes, PaiementDao paiements,
                           OffreDao offres, MouvementStockDao mouvements, CommandeService commandeService) {
        this(tx, passerelle, commandes, paiements, offres, mouvements, commandeService, LocalDateTime::now);
    }

    /** Paie la commande avec le moyen de paiement donne (numero de carte de test). Leve PaiementRefuseException en cas de refus. */
    public Paiement payer(long commandeId, String moyenPaiement) {
        Utilisateur client = Session.exigerRole(Role.CLIENT, Role.VENDEUR);
        LocalDateTime maintenant = horloge.get();
        // 1) controles, hors appel reseau
        java.math.BigDecimal montant = tx.executer(c -> {
            Commande cmd = charger(c, commandeId);
            verifierProprietaire(cmd, client);
            if (cmd.getStatut() != StatutCommande.EN_ATTENTE_PAIEMENT) {
                throw new RegleMetierException("Cette commande ne peut plus etre payee (statut " + cmd.getStatut() + ")");
            }
            if (cmd.estExpiree(maintenant)) {
                throw new RegleMetierException("Cette commande a expire (delai de 15 minutes depasse)");
            }
            return cmd.getTotal();
        });
        // 2) appel a la passerelle (en dehors de toute transaction : pas de verrou pendant l'appel reseau)
        ResultatTransaction r = passerelle.payer("CMD-" + commandeId, montant, moyenPaiement);
        // 3) verification aupres de la passerelle puis mise a jour (idempotente)
        Paiement p = confirmerPaiement(commandeId, r.idTransaction());
        if (p.getStatut() == StatutPaiement.ECHOUE) throw new PaiementRefuseException("Paiement refuse : " + r.message());
        if (p.getStatut() == StatutPaiement.REMBOURSE) {
            throw new RegleMetierException("La commande n'etait plus payable : le paiement a ete rembourse");
        }
        return p;
    }

    /**
     * EF-21 / RG-10 : verifie le resultat aupres de la passerelle et met a jour la commande.
     * Appelable plusieurs fois avec le meme identifiant de transaction : un seul effet. Le verrou sur la commande
     * serialise deux confirmations simultanees.
     */
    public Paiement confirmerPaiement(long commandeId, String idTransaction) {
        ResultatTransaction r = passerelle.statut(idTransaction);
        LocalDateTime maintenant = horloge.get();
        List<Offre> sousSeuil = new ArrayList<>();
        Paiement resultat = tx.executer(c -> {
            Commande cmd = commandes.trouverParIdPourMiseAJour(c, commandeId)
                    .orElseThrow(() -> new ValidationException("commande", "Commande introuvable"));
            var existant = paiements.trouverParTransaction(c, idTransaction);
            if (existant.isPresent()) return existant.get();                       // RG-10 : deja traite

            Paiement p = new Paiement();
            p.setCommandeId(commandeId);
            p.setIdTransaction(idTransaction);
            p.setMontant(cmd.getTotal());
            p.setDatePaiement(maintenant);
            if (!r.reussi()) {
                p.setStatut(StatutPaiement.ECHOUE);
                paiements.creer(c, p);
                return p;
            }
            if (cmd.getStatut() != StatutCommande.EN_ATTENTE_PAIEMENT) {
                // la commande a expire ou ete annulee pendant le paiement : on rembourse automatiquement
                passerelle.rembourser(idTransaction, cmd.getTotal());
                p.setStatut(StatutPaiement.REMBOURSE);
                paiements.creer(c, p);
                return p;
            }
            p.setStatut(StatutPaiement.REUSSI);
            paiements.creer(c, p);

            for (LigneCommande l : lignesTriees(cmd)) {                             // EF-14 : sortie definitive du stock
                Offre o = offres.trouverParIdPourMiseAJour(c, l.getOffreId())
                        .orElseThrow(() -> new ValidationException("offre", "Offre introuvable"));
                o.confirmerSortie(l.getQuantite());
                majStock(c, o);
                mouvement(c, o.getId(), TypeMouvement.SORTIE, l.getQuantite());
                if (o.estSousSeuil()) sousSeuil.add(o);
            }
            for (SousCommande sc : cmd.getSousCommandes()) {
                sc.changerStatut(StatutSousCommande.PAYEE);                          // RG-13
                commandes.changerStatutSousCommande(c, sc.getId(), StatutSousCommande.PAYEE);
            }
            cmd.setStatut(StatutCommande.PAYEE);
            commandes.changerStatut(c, commandeId, StatutCommande.PAYEE);
            return p;
        });
        for (Offre o : sousSeuil) {
            Journal.alerte("Offre " + o.getId() + " sous son seuil d'alerte : " + o.stockDisponible()
                    + " disponible(s), seuil " + o.getSeuilAlerte());
        }
        return resultat;
    }

    /**
     * Annulation par le client (EF-19). Commande non payee : liberation du stock. Commande payee : remboursement total
     * (RG-11, EF-24) et retour des articles en stock. Refusee des qu'une sous-commande est expediee ou livree.
     */
    public void annuler(long commandeId) {
        Utilisateur client = Session.exigerRole(Role.CLIENT, Role.VENDEUR);
        StatutCommande statut = tx.executer(c -> {
            Commande cmd = charger(c, commandeId);
            verifierProprietaire(cmd, client);
            return cmd.getStatut();
        });
        if (statut == StatutCommande.EN_ATTENTE_PAIEMENT) {
            commandeService.annuler(commandeId);
            return;
        }
        tx.executer(c -> {
            Commande cmd = commandes.trouverParIdPourMiseAJour(c, commandeId)
                    .orElseThrow(() -> new ValidationException("commande", "Commande introuvable"));
            verifierProprietaire(cmd, client);
            if (!cmd.peutEtreAnnulee() || cmd.getStatut() != StatutCommande.PAYEE) {
                throw new RegleMetierException("Cette commande ne peut plus etre annulee");
            }
            Paiement p = paiements.trouverReussiParCommande(c, commandeId)
                    .orElseThrow(() -> new RegleMetierException("Aucun paiement a rembourser"));
            ResultatTransaction rembourse = passerelle.rembourser(p.getIdTransaction(), p.getMontant());
            if (!rembourse.reussi()) throw new RegleMetierException("Remboursement refuse par la passerelle");

            for (LigneCommande l : lignesTriees(cmd)) {                             // les articles retournent en stock
                Offre o = offres.trouverParIdPourMiseAJour(c, l.getOffreId())
                        .orElseThrow(() -> new ValidationException("offre", "Offre introuvable"));
                o.entrer(l.getQuantite());
                majStock(c, o);
                mouvement(c, o.getId(), TypeMouvement.ENTREE, l.getQuantite());
            }
            for (SousCommande sc : cmd.getSousCommandes()) sc.changerStatut(StatutSousCommande.ANNULEE);
            commandes.changerStatutSousCommandes(c, commandeId, StatutSousCommande.ANNULEE);
            cmd.setStatut(StatutCommande.ANNULEE);
            commandes.changerStatut(c, commandeId, StatutCommande.ANNULEE);
            paiements.changerStatut(c, p.getId(), StatutPaiement.REMBOURSE);
            return null;
        });
    }

    // ---- interne ----

    private Commande charger(Connection c, long id) {
        return commandes.trouverParId(c, id).orElseThrow(() -> new ValidationException("commande", "Commande introuvable"));
    }

    private void verifierProprietaire(Commande cmd, Utilisateur u) {
        if (!cmd.getClientId().equals(u.getId())) throw new AccesRefuseException("Cette commande ne vous appartient pas");
    }

    private List<LigneCommande> lignesTriees(Commande cmd) {
        List<LigneCommande> toutes = new ArrayList<>();
        for (SousCommande sc : cmd.getSousCommandes()) toutes.addAll(sc.getLignes());
        toutes.sort(Comparator.comparingLong(LigneCommande::getOffreId));          // ordre croissant : pas d'interblocage
        return toutes;
    }

    private void majStock(Connection c, Offre o) {
        if (!offres.mettreAJourStock(c, o)) throw new ConflitConcurrenceException("Stock modifie par une autre operation, reessayez");
    }

    private void mouvement(Connection c, long offreId, TypeMouvement type, int quantite) {
        MouvementStock m = new MouvementStock();
        m.setOffreId(offreId);
        m.setType(type);
        m.setQuantite(quantite);
        mouvements.enregistrer(c, m);
    }
}
