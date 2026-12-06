package modele;

/** E-mail ou mot de passe incorrect. */
public class IdentifiantsInvalidesException extends RegleMetierException {
    public IdentifiantsInvalidesException(String message) { super(message); }
}
