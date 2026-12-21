package service;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Simulateur de passerelle (meme interface que la vraie). Cartes de test :
 * tout numero commencant par 4000 est refuse ; les autres (ex. 4242424242424242) sont acceptes.
 */
public class PasserelleSimulee implements PasserelleDePaiement {

    private enum Etat { REUSSI, REFUSE, REMBOURSE }

    private final Map<String, Etat> transactions = new ConcurrentHashMap<>();

    @Override
    public ResultatTransaction payer(String reference, BigDecimal montant, String moyenPaiement) {
        String id = "SIM-" + UUID.randomUUID();
        boolean accepte = moyenPaiement != null && !moyenPaiement.isBlank() && !moyenPaiement.startsWith("4000");
        transactions.put(id, accepte ? Etat.REUSSI : Etat.REFUSE);
        return new ResultatTransaction(id, accepte, accepte ? "Paiement accepte" : "Carte refusee");
    }

    @Override
    public ResultatTransaction statut(String idTransaction) {
        Etat e = transactions.get(idTransaction);
        if (e == null) return new ResultatTransaction(idTransaction, false, "Transaction inconnue");
        return new ResultatTransaction(idTransaction, e == Etat.REUSSI, e.name());
    }

    @Override
    public ResultatTransaction rembourser(String idTransaction, BigDecimal montant) {
        Etat e = transactions.get(idTransaction);
        if (e != Etat.REUSSI) return new ResultatTransaction(idTransaction, false, "Remboursement impossible");
        transactions.put(idTransaction, Etat.REMBOURSE);
        return new ResultatTransaction(idTransaction, true, "Rembourse");
    }

    public boolean estRembourse(String idTransaction) { return transactions.get(idTransaction) == Etat.REMBOURSE; }
}
