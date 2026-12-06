package modele;

/** Erreur de regle de gestion (base de toutes les erreurs metier). */
public class RegleMetierException extends RuntimeException {
    public RegleMetierException(String message) { super(message); }
    public RegleMetierException(String message, Throwable cause) { super(message, cause); }
}
