package modele;

/** Donnee de saisie invalide ; le champ designe la saisie fautive. */
public class ValidationException extends RegleMetierException {
    private final String champ;

    public ValidationException(String champ, String message) {
        super(message);
        this.champ = champ;
    }

    public String getChamp() { return champ; }
}
