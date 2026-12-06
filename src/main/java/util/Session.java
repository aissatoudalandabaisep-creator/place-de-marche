package util;

import modele.AccesRefuseException;
import modele.Role;
import modele.Utilisateur;

/** Session de l'application : conserve l'utilisateur connecte ; le role est verifie par les services (RG-15). */
public final class Session {

    private static volatile Utilisateur courant;

    private Session() { }

    public static void ouvrir(Utilisateur u) { courant = u; }
    public static void fermer() { courant = null; }
    public static Utilisateur getCourant() { return courant; }

    /** Leve AccesRefuseException si personne n'est connecte ou si le role n'est pas autorise. */
    public static Utilisateur exigerRole(Role... autorises) {
        Utilisateur u = courant;
        if (u == null) throw new AccesRefuseException("Vous devez etre connecte");
        for (Role r : autorises) {
            if (u.getRole() == r) return u;
        }
        throw new AccesRefuseException("Action reservee a un autre role (votre role : " + u.getRole() + ")");
    }
}
