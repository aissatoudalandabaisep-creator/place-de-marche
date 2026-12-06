package modele;

/** Adresse e-mail deja inscrite. */
public class EmailDejaUtiliseException extends RegleMetierException {
    public EmailDejaUtiliseException(String message) { super(message); }
}
