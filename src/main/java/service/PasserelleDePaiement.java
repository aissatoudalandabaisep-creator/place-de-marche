package service;

import java.math.BigDecimal;

/**
 * Passerelle de paiement (EF-20, EF-21). L'application ne depend que de cette interface :
 * on peut brancher Stripe (mode test), PayPal Sandbox ou PayDunya avec java.net.http.HttpClient,
 * ou utiliser PasserelleSimulee, comme dans les tests.
 */
public interface PasserelleDePaiement {

    /** Debite le moyen de paiement ; renvoie l'identifiant de la transaction et son resultat. */
    ResultatTransaction payer(String reference, BigDecimal montant, String moyenPaiement);

    /** EF-21 : interroge la passerelle sur le statut reel d'une transaction. */
    ResultatTransaction statut(String idTransaction);

    /** EF-24 : rembourse (totalement) une transaction. */
    ResultatTransaction rembourser(String idTransaction, BigDecimal montant);
}
