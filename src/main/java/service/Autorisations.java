package service;

import dao.BoutiqueDao;
import dao.OffreDao;
import java.sql.Connection;
import modele.AccesRefuseException;
import modele.Boutique;
import modele.Offre;
import modele.Role;
import modele.Utilisateur;
import modele.ValidationException;
import util.Session;

/** Controles de role et de propriete communs aux services (RG-15 : un vendeur n'acces qu'a ses propres offres). */
final class Autorisations {

    private Autorisations() { }

    static Boutique boutiqueDuVendeur(BoutiqueDao boutiques, Connection c) {
        Utilisateur u = Session.exigerRole(Role.VENDEUR);
        return boutiques.trouverParProprietaire(c, u.getId())
                .orElseThrow(() -> new AccesRefuseException("Aucune boutique associee a ce compte"));
    }

    static Offre offreDuVendeur(OffreDao offres, Boutique boutique, Connection c, long offreId) {
        Offre o = offres.trouverParId(c, offreId)
                .orElseThrow(() -> new ValidationException("offre", "Offre introuvable"));
        if (!boutique.getId().equals(o.getBoutiqueId())) {
            throw new AccesRefuseException("Cette offre ne vous appartient pas");
        }
        return o;
    }
}
