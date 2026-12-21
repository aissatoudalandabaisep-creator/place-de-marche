package util;

import modele.AccesRefuseException;
import modele.Role;
import modele.Utilisateur;

/**
 * Session de l'application : conserve l'utilisateur connecte ; le role est verifie par les services (RG-15).
 * Une session par thread est possible (tests de concurrence, injecteur de charge) ; elle prime sur la session globale.
 */
public final class Session {

    private static volatile Utilisateur courant;
    private static final ThreadLocal<Utilisateur> PAR_THREAD = new ThreadLocal<>();

    private Session() { }

    public static void ouvrir(Utilisateur u) { courant = u; }
    public static void fermer() { courant = null; PAR_THREAD.remove(); }

    public static void ouvrirPourThread(Utilisateur u) { PAR_THREAD.set(u); }
    public static void fermerPourThread() { PAR_THREAD.remove(); }

    public static Utilisateur getCourant() {
        Utilisateur local = PAR_THREAD.get();
        return local != null ? local : courant;
    }

    /** Leve AccesRefuseException si personne n'est connecte ou si le role n'est pas autorise. */
    public static Utilisateur exigerRole(Role... autorises) {
        Utilisateur u = getCourant();
        if (u == null) throw new AccesRefuseException("Vous devez etre connecte");
        for (Role r : autorises) {
            if (u.getRole() == r) return u;
        }
        throw new AccesRefuseException("Action reservee a un autre role (votre role : " + u.getRole() + ")");
    }
}
