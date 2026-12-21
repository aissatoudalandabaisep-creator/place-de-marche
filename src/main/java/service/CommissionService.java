package service;

import dao.CategorieDao;
import dao.ParametreDao;
import java.math.BigDecimal;
import java.sql.Connection;
import modele.Boutique;
import modele.Categorie;

/**
 * RG-08 : taux de commission applique, par ordre de priorite : taux propre au vendeur, sinon taux de la categorie
 * (en remontant l'arbre des categories parentes), sinon taux par defaut de la plateforme (10 %).
 */
public class CommissionService {

    static final BigDecimal DEFAUT_PLATEFORME = new BigDecimal("0.10");

    private final CategorieDao categories;
    private final ParametreDao parametres;

    public CommissionService(CategorieDao categories, ParametreDao parametres) {
        this.categories = categories;
        this.parametres = parametres;
    }

    public BigDecimal tauxPour(Connection c, Boutique boutique, long categorieId) {
        if (boutique.getTauxCommission() != null) return boutique.getTauxCommission();
        Long id = categorieId;
        while (id != null) {
            Categorie k = categories.trouverParId(c, id).orElse(null);
            if (k == null) break;
            if (k.getTauxCommission() != null) return k.getTauxCommission();
            id = k.getParentId();
        }
        return parametres.valeur(c, "commission_defaut").map(BigDecimal::new).orElse(DEFAUT_PLATEFORME);
    }
}
