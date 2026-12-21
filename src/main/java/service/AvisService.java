package service;

import dao.AvisDao;
import dao.CommandeDao;
import modele.AccesRefuseException;
import modele.Avis;
import modele.Commande;
import modele.LigneCommande;
import modele.RegleMetierException;
import modele.Role;
import modele.SousCommande;
import modele.StatutSousCommande;
import modele.Utilisateur;
import modele.ValidationException;
import util.Session;

/** EF-28 / RG-14 : un avis (note 1 a 5) uniquement sur une offre recue, une seule fois par ligne de commande. */
public class AvisService {

    private final Transaction tx;
    private final CommandeDao commandes;
    private final AvisDao avis;

    public AvisService(Transaction tx, CommandeDao commandes, AvisDao avis) {
        this.tx = tx;
        this.commandes = commandes;
        this.avis = avis;
    }

    public Avis donnerAvis(long ligneCommandeId, int note, String commentaire) {
        Utilisateur u = Session.exigerRole(Role.CLIENT, Role.VENDEUR);
        if (note < 1 || note > 5) throw new ValidationException("note", "La note doit etre comprise entre 1 et 5");
        return tx.executer(c -> {
            Commande cmd = commandes.trouverParLigne(c, ligneCommandeId)
                    .orElseThrow(() -> new ValidationException("ligne", "Ligne de commande introuvable"));
            if (!cmd.getClientId().equals(u.getId())) throw new AccesRefuseException("Cette commande ne vous appartient pas");
            LigneCommande ligne = null;
            for (SousCommande sc : cmd.getSousCommandes()) {
                for (LigneCommande l : sc.getLignes()) {
                    if (l.getId() == ligneCommandeId) {
                        if (sc.getStatut() != StatutSousCommande.LIVREE) {
                            throw new RegleMetierException("Vous ne pouvez noter qu'une offre que vous avez recue");
                        }
                        ligne = l;
                    }
                }
            }
            if (ligne == null) throw new ValidationException("ligne", "Ligne de commande introuvable");
            if (avis.existePourLigne(c, ligneCommandeId)) {
                throw new ValidationException("ligne", "Vous avez deja donne votre avis sur cet article");
            }
            Avis a = new Avis();
            a.setLigneCommandeId(ligneCommandeId);
            a.setOffreId(ligne.getOffreId());
            a.setClientId(u.getId());
            a.setNote(note);
            a.setCommentaire(commentaire);
            avis.creer(c, a);
            return a;
        });
    }
}
