package modele;

/** Verrouillage optimiste : la ligne a ete modifiee par quelqu'un d'autre entre la lecture et l'ecriture (RG-07). */
public class ConflitConcurrenceException extends RegleMetierException {
    public ConflitConcurrenceException(String message) { super(message); }
}
