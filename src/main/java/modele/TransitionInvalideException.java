package modele;

/** Transition de statut refusee (RG-13). */
public class TransitionInvalideException extends RegleMetierException {
    public TransitionInvalideException(String message) { super(message); }
}
