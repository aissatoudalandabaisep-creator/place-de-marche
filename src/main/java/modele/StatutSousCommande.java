package modele;

/**
 * Statuts d'une sous-commande. RG-13 : EN_ATTENTE -> PAYEE -> EN_PREPARATION -> EXPEDIEE -> LIVREE.
 * Choix de conception : ANNULEE est atteignable depuis EN_ATTENTE, PAYEE et EN_PREPARATION
 * (annulation d'une commande tant que rien n'est expedie, RG-11).
 */
public enum StatutSousCommande {
    EN_ATTENTE, PAYEE, EN_PREPARATION, EXPEDIEE, LIVREE, ANNULEE;

    public boolean peutPasserA(StatutSousCommande cible) {
        switch (this) {
            case EN_ATTENTE:     return cible == PAYEE || cible == ANNULEE;
            case PAYEE:          return cible == EN_PREPARATION || cible == ANNULEE;
            case EN_PREPARATION: return cible == EXPEDIEE || cible == ANNULEE;
            case EXPEDIEE:       return cible == LIVREE;
            default:             return false;
        }
    }
}
