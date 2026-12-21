package modele;

/** La passerelle de paiement a refuse la transaction (carte refusee, fonds insuffisants...). */
public class PaiementRefuseException extends RegleMetierException {
    public PaiementRefuseException(String message) { super(message); }
}
