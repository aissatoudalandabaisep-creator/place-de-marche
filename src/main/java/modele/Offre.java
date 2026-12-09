package modele;

import java.math.BigDecimal;

public class Offre {

    private Long id;
    private Long produitId;
    private Long boutiqueId;
    private BigDecimal prix;
    private EtatOffre etat;
    private int stockPhysique;
    private int stockReserve;
    private int seuilAlerte = 5;
    private boolean active = true;
    private int version;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getProduitId() { return produitId; }
    public void setProduitId(Long produitId) { this.produitId = produitId; }

    public Long getBoutiqueId() { return boutiqueId; }
    public void setBoutiqueId(Long boutiqueId) { this.boutiqueId = boutiqueId; }

    public BigDecimal getPrix() { return prix; }
    public void setPrix(BigDecimal prix) { this.prix = prix; }

    public EtatOffre getEtat() { return etat; }
    public void setEtat(EtatOffre etat) { this.etat = etat; }

    public int getStockPhysique() { return stockPhysique; }
    public void setStockPhysique(int stockPhysique) { this.stockPhysique = stockPhysique; }

    public int getStockReserve() { return stockReserve; }
    public void setStockReserve(int stockReserve) { this.stockReserve = stockReserve; }

    public int getSeuilAlerte() { return seuilAlerte; }
    public void setSeuilAlerte(int seuilAlerte) { this.seuilAlerte = seuilAlerte; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    public int getVersion() { return version; }
    public void setVersion(int version) { this.version = version; }

    /** RG-03 : stock disponible = stock physique - stock reserve. */
    public int stockDisponible() { return stockPhysique - stockReserve; }

    /** RG-03/RG-04 : reserve q unites ; refuse si le stock disponible est insuffisant. */
    public void reserver(int q) {
        if (q <= 0) throw new IllegalArgumentException("La quantite doit etre positive");
        if (q > stockDisponible()) {
            throw new StockInsuffisantException("Stock insuffisant : " + stockDisponible() + " disponible(s), " + q + " demande(s)");
        }
        stockReserve += q;
    }

    /** Libere q unites reservees (commande expiree ou annulee). */
    public void liberer(int q) {
        if (q <= 0 || q > stockReserve) throw new IllegalArgumentException("Liberation incoherente : " + q);
        stockReserve -= q;
    }

    /** EF-14 : au paiement, le stock reserve est definitivement decremente. */
    public void confirmerSortie(int q) {
        if (q <= 0 || q > stockReserve) throw new IllegalArgumentException("Sortie incoherente : " + q);
        stockReserve -= q;
        stockPhysique -= q;
    }

    /** EF-15 : l'offre est sous son seuil d'alerte. */
    public boolean estSousSeuil() { return stockDisponible() <= seuilAlerte; }

    /** EF-13 : entree de stock (reapprovisionnement). */
    public void entrer(int q) {
        if (q <= 0) throw new ValidationException("quantite", "La quantite doit etre positive");
        stockPhysique += q;
    }

    /** EF-13 : sortie de stock ; ne peut pas depasser le stock disponible (RG-03). */
    public void sortir(int q) {
        if (q <= 0) throw new ValidationException("quantite", "La quantite doit etre positive");
        if (q > stockDisponible()) {
            throw new StockInsuffisantException("Stock disponible insuffisant : " + stockDisponible() + " unite(s)");
        }
        stockPhysique -= q;
    }

    /** EF-13 : ajustement (inventaire) ; le stock physique ne peut pas passer sous le stock reserve (RG-03). */
    public void ajusterA(int nouveauStock) {
        if (nouveauStock < 0) throw new ValidationException("quantite", "Le stock ne peut pas etre negatif");
        if (nouveauStock < stockReserve) {
            throw new StockInsuffisantException("Le stock ne peut pas etre inferieur au stock reserve (" + stockReserve + ")");
        }
        stockPhysique = nouveauStock;
    }
}
