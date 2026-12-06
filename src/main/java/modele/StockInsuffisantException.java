package modele;

/** Stock disponible insuffisant (RG-03, RG-04). */
public class StockInsuffisantException extends RegleMetierException {
    public StockInsuffisantException(String message) { super(message); }
}
