package service;

import dao.AdresseDao;
import dao.BoutiqueDao;
import dao.CommandeDao;
import dao.MouvementStockDao;
import dao.OffreDao;
import dao.PanierDao;
import dao.ProduitDao;
import java.math.BigDecimal;
import java.sql.Connection;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import modele.AccesRefuseException;
import modele.Adresse;
import modele.Boutique;
import modele.Commande;
import modele.ConflitConcurrenceException;
import modele.LigneCommande;
import modele.LignePanier;
import modele.MouvementStock;
import modele.Offre;
import modele.Panier;
import modele.Produit;
import modele.RegleMetierException;
import modele.Role;
import modele.SousCommande;
import modele.StatutCommande;
import modele.StatutSousCommande;
import modele.TypeMouvement;
import modele.Utilisateur;
import modele.ValidationException;
import util.Session;

/**
 * Module E : validation du panier (EF-17), historique (EF-18), annulation (EF-19), expiration (RG-06).
 * RG-05 prix fige ; RG-07 verrouillage (SELECT ... FOR UPDATE + version) ; RG-08/RG-09 commission par ligne ; RG-11.
 */
public class CommandeService {

    public static final int TAILLE_PAGE_MAX = 50;
    private static final int DELAI_EXPIRATION_MINUTES = 15;

    private final Transaction tx;
    private final PanierDao paniers;
    private final OffreDao offres;
    private final BoutiqueDao boutiques;
    private final ProduitDao produits;
    private final AdresseDao adresses;
    private final CommandeDao commandes;
    private final MouvementStockDao mouvements;
    private final CommissionService commissions;
    private final Supplier<LocalDateTime> horloge;

    public CommandeService(Transaction tx, PanierDao paniers, OffreDao offres, BoutiqueDao boutiques, ProduitDao produits,
                           AdresseDao adresses, CommandeDao commandes, MouvementStockDao mouvements,
                           CommissionService commissions, Supplier<LocalDateTime> horloge) {
        this.tx = tx;
        this.paniers = paniers;
        this.offres = offres;
        this.boutiques = boutiques;
        this.produits = produits;
        this.adresses = adresses;
        this.commandes = commandes;
        this.mouvements = mouvements;
        this.commissions = commissions;
        this.horloge = horloge;
    }

    public CommandeService(Transaction tx, PanierDao paniers, OffreDao offres, BoutiqueDao boutiques, ProduitDao produits,
                           AdresseDao adresses, CommandeDao commandes, MouvementStockDao mouvements, CommissionService commissions) {
        this(tx, paniers, offres, boutiques, produits, adresses, commandes, mouvements, commissions, LocalDateTime::now);
    }

    /**
     * EF-17 : cree la commande a partir du panier, decoupee en sous-commandes (une par vendeur).
     * Le stock est reserve (EF-14). Les offres sont verrouillees dans l'ordre croissant de leur id (pas d'interblocage).
     */
    public Commande passerCommande(long adresseId) {
        Utilisateur client = Session.exigerRole(Role.CLIENT, Role.VENDEUR);
        LocalDateTime maintenant = horloge.get();
        return tx.executer(c -> {
            Adresse adresse = adresses.trouverParId(c, adresseId)
                    .orElseThrow(() -> new ValidationException("adresse", "Adresse de livraison introuvable"));
            if (!adresse.getUtilisateurId().equals(client.getId())) {
                throw new AccesRefuseException("Cette adresse ne vous appartient pas");
            }
            Panier panier = paniers.trouverOuCreer(c, client.getId());
            if (panier.getLignes().isEmpty()) throw new ValidationException("panier", "Votre panier est vide");

            List<LignePanier> lignes = new ArrayList<>(panier.getLignes());
            lignes.sort(Comparator.comparingLong(LignePanier::getOffreId));

            Map<Long, SousCommande> parBoutique = new LinkedHashMap<>();
            for (LignePanier lp : lignes) {
                Offre o = offres.trouverParIdPourMiseAJour(c, lp.getOffreId())
                        .orElseThrow(() -> new ValidationException("panier", "Une offre de votre panier n'existe plus"));
                Boutique b = boutiques.trouverParId(c, o.getBoutiqueId())
                        .orElseThrow(() -> new ValidationException("panier", "Boutique introuvable"));
                if (!o.isActive() || !b.peutPublier()) {
                    throw new ValidationException("panier", "Une offre de votre panier n'est plus disponible");
                }
                o.reserver(lp.getQuantite());          // RG-03 / RG-04 : StockInsuffisantException si le stock manque
                if (!offres.mettreAJourStock(c, o)) {
                    throw new ConflitConcurrenceException("Stock modifie par une autre commande, reessayez");
                }
                enregistrerMouvement(c, o.getId(), TypeMouvement.RESERVATION, lp.getQuantite());

                Produit p = produits.trouverParId(c, o.getProduitId())
                        .orElseThrow(() -> new ValidationException("panier", "Produit introuvable"));
                LigneCommande lc = new LigneCommande();
                lc.setOffreId(o.getId());
                lc.setQuantite(lp.getQuantite());
                lc.setPrixUnitaire(o.getPrix());       // RG-05 : prix fige dans la ligne de commande
                lc.setTauxCommission(commissions.tauxPour(c, b, p.getCategorieId()));
                lc.calculerCommission();               // RG-09
                SousCommande sc = parBoutique.computeIfAbsent(b.getId(), id -> {
                    SousCommande nouvelle = new SousCommande();
                    nouvelle.setBoutiqueId(id);
                    nouvelle.setStatut(StatutSousCommande.EN_ATTENTE);
                    return nouvelle;
                });
                sc.getLignes().add(lc);
            }

            Commande cmd = new Commande();
            cmd.setClientId(client.getId());
            cmd.setAdresseLivraisonId(adresseId);
            cmd.setStatut(StatutCommande.EN_ATTENTE_PAIEMENT);
            cmd.setDateCreation(maintenant);
            for (SousCommande sc : parBoutique.values()) {
                sc.recalculerSousTotal();
                cmd.getSousCommandes().add(sc);
            }
            cmd.calculerTotal();
            commandes.creer(c, cmd);
            paniers.vider(c, panier.getId());
            return cmd;
        });
    }

    /** EF-18 : historique du client, pagine (taille maximale 50). */
    public List<Commande> mesCommandes(int page, int taille) {
        Utilisateur u = Session.exigerRole(Role.CLIENT, Role.VENDEUR);
        int limite = Math.min(Math.max(taille, 1), TAILLE_PAGE_MAX);
        int decalage = Math.max(page, 0) * limite;
        return tx.executer(c -> commandes.listerParClient(c, u.getId(), limite, decalage));
    }

    public Commande detail(long commandeId) {
        Utilisateur u = Session.exigerRole(Role.CLIENT, Role.VENDEUR);
        return tx.executer(c -> {
            Commande cmd = charger(c, commandeId);
            if (!cmd.getClientId().equals(u.getId())) throw new AccesRefuseException("Cette commande ne vous appartient pas");
            return cmd;
        });
    }

    /** EF-18 : le vendeur consulte ses sous-commandes (jamais celles des autres, RG-15), paginees. */
    public List<SousCommande> mesSousCommandes(int page, int taille) {
        int limite = Math.min(Math.max(taille, 1), TAILLE_PAGE_MAX);
        int decalage = Math.max(page, 0) * limite;
        return tx.executer(c -> {
            Boutique b = Autorisations.boutiqueDuVendeur(boutiques, c);
            return commandes.listerSousCommandesParBoutique(c, b.getId(), limite, decalage);
        });
    }

    /**
     * EF-19 / RG-11 : annulation tant qu'aucune sous-commande n'est expediee ; le stock reserve est libere.
     * L'annulation d'une commande payee passe par PaiementService.annuler (remboursement total).
     */
    public void annuler(long commandeId) {
        Utilisateur u = Session.exigerRole(Role.CLIENT, Role.VENDEUR);
        tx.executer(c -> {
            Commande cmd = charger(c, commandeId);
            if (!cmd.getClientId().equals(u.getId())) throw new AccesRefuseException("Cette commande ne vous appartient pas");
            if (!cmd.peutEtreAnnulee()) {
                throw new RegleMetierException("Cette commande ne peut plus etre annulee");
            }
            if (cmd.getStatut() != StatutCommande.EN_ATTENTE_PAIEMENT) {
                throw new RegleMetierException("Commande deja payee : utilisez PaiementService.annuler (remboursement total)");
            }
            cloturer(c, cmd, StatutCommande.ANNULEE);
            return null;
        });
    }

    /**
     * RG-06 : toute commande non payee 15 minutes apres sa creation passe a EXPIREE et son stock reserve est libere.
     * Renvoie le nombre de commandes expirees ; a appeler regulierement (planificateur de l'application).
     */
    public int expirerCommandesNonPayees() {
        LocalDateTime limite = horloge.get().minusMinutes(DELAI_EXPIRATION_MINUTES);
        List<Long> ids = tx.executer(c -> commandes.listerExpirees(c, limite));
        int expirees = 0;
        for (long id : ids) {
            boolean faite = tx.executer(c -> {
                Commande cmd = charger(c, id);
                if (cmd.getStatut() != StatutCommande.EN_ATTENTE_PAIEMENT) return false; // payee entre-temps
                cloturer(c, cmd, StatutCommande.EXPIREE);
                return true;
            });
            if (faite) expirees++;
        }
        return expirees;
    }

    // ---- interne ----

    private Commande charger(Connection c, long id) {
        return commandes.trouverParId(c, id).orElseThrow(() -> new ValidationException("commande", "Commande introuvable"));
    }

    /** Libere le stock reserve, annule les sous-commandes et fixe le statut final de la commande. */
    private void cloturer(Connection c, Commande cmd, StatutCommande statutFinal) {
        List<LigneCommande> toutes = new ArrayList<>();
        for (SousCommande sc : cmd.getSousCommandes()) toutes.addAll(sc.getLignes());
        toutes.sort(Comparator.comparingLong(LigneCommande::getOffreId));
        for (LigneCommande l : toutes) {
            Offre o = offres.trouverParIdPourMiseAJour(c, l.getOffreId())
                    .orElseThrow(() -> new ValidationException("offre", "Offre introuvable"));
            o.liberer(l.getQuantite());
            if (!offres.mettreAJourStock(c, o)) {
                throw new ConflitConcurrenceException("Stock modifie par une autre operation, reessayez");
            }
            enregistrerMouvement(c, o.getId(), TypeMouvement.LIBERATION, l.getQuantite());
        }
        for (SousCommande sc : cmd.getSousCommandes()) sc.changerStatut(StatutSousCommande.ANNULEE);
        cmd.setStatut(statutFinal);
        commandes.changerStatutSousCommandes(c, cmd.getId(), StatutSousCommande.ANNULEE);
        commandes.changerStatut(c, cmd.getId(), statutFinal);
    }

    private void enregistrerMouvement(Connection c, long offreId, TypeMouvement type, int quantite) {
        MouvementStock m = new MouvementStock();
        m.setOffreId(offreId);
        m.setType(type);
        m.setQuantite(quantite);
        mouvements.enregistrer(c, m);
    }

    /** Total de la commande, utile a l'affichage. */
    public static BigDecimal total(Commande c) { return c.getTotal(); }
}
