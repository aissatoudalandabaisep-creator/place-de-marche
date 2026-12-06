package modele;

/** Action interdite pour le role de l utilisateur (RG-15). */
public class AccesRefuseException extends RegleMetierException {
    public AccesRefuseException(String message) { super(message); }
}
