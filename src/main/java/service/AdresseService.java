package service;

import dao.AdresseDao;
import java.util.List;
import modele.Adresse;
import modele.Role;
import modele.Utilisateur;
import modele.ValidationException;
import util.Session;

/** EF-04 : plusieurs adresses de livraison par client, dont une par defaut. */
public class AdresseService {

    private final Transaction tx;
    private final AdresseDao adresses;

    public AdresseService(Transaction tx, AdresseDao adresses) {
        this.tx = tx;
        this.adresses = adresses;
    }

    public Adresse ajouter(String libelle, String ligne1, String ville, String pays, boolean parDefaut) {
        Utilisateur u = Session.exigerRole(Role.CLIENT, Role.VENDEUR);
        if (ligne1 == null || ligne1.isBlank()) throw new ValidationException("ligne1", "L'adresse est obligatoire");
        if (ville == null || ville.isBlank()) throw new ValidationException("ville", "La ville est obligatoire");
        return tx.executer(c -> {
            Adresse a = new Adresse();
            a.setUtilisateurId(u.getId());
            a.setLibelle(libelle);
            a.setLigne1(ligne1.trim());
            a.setVille(ville.trim());
            a.setPays(pays == null || pays.isBlank() ? "Senegal" : pays.trim());
            // la premiere adresse est toujours celle par defaut
            boolean premiere = adresses.listerParClient(c, u.getId()).isEmpty();
            a.setParDefaut(parDefaut || premiere);
            if (a.isParDefaut()) adresses.retirerDefaut(c, u.getId());
            adresses.creer(c, a);
            return a;
        });
    }

    public List<Adresse> mesAdresses() {
        Utilisateur u = Session.exigerRole(Role.CLIENT, Role.VENDEUR);
        return tx.executer(c -> adresses.listerParClient(c, u.getId()));
    }
}
