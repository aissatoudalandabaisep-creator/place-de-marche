package service;

import dao.BoutiqueDao;
import dao.CommandeDao;
import java.time.LocalDate;
import modele.Releve;
import modele.Role;
import modele.ValidationException;
import util.Session;

/** EF-23 : releve vendeur par periode (brut, commissions, net a reverser) ; EF-31 : commissions percues par la plateforme. */
public class ReleveService {

    private final Transaction tx;
    private final BoutiqueDao boutiques;
    private final CommandeDao commandes;

    public ReleveService(Transaction tx, BoutiqueDao boutiques, CommandeDao commandes) {
        this.tx = tx;
        this.boutiques = boutiques;
        this.commandes = commandes;
    }

    /** Releve de la boutique du vendeur connecte, du debut au fin inclus. */
    public Releve releveVendeur(LocalDate debut, LocalDate fin) {
        verifierPeriode(debut, fin);
        return tx.executer(c -> {
            long boutiqueId = Autorisations.boutiqueDuVendeur(boutiques, c).getId();
            return commandes.releve(c, boutiqueId, debut.atStartOfDay(), fin.plusDays(1).atStartOfDay());
        });
    }

    /** Commissions percues sur toute la plateforme (administrateur). */
    public Releve commissionsPercues(LocalDate debut, LocalDate fin) {
        Session.exigerRole(Role.ADMIN);
        verifierPeriode(debut, fin);
        return tx.executer(c -> commandes.releve(c, null, debut.atStartOfDay(), fin.plusDays(1).atStartOfDay()));
    }

    private void verifierPeriode(LocalDate debut, LocalDate fin) {
        if (debut == null || fin == null || fin.isBefore(debut)) {
            throw new ValidationException("periode", "La date de fin doit etre posterieure a la date de debut");
        }
    }
}
