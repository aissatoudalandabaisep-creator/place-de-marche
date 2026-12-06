package modele;

import java.math.BigDecimal;

public class LigneCommande {

    private Long id;
    private Long sousCommandeId;
    private Long offreId;
    private int quantite;
    private BigDecimal prixUnitaire;
    private BigDecimal tauxCommission;
    private BigDecimal commission;
    private BigDecimal netVendeur;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getSousCommandeId() { return sousCommandeId; }
    public void setSousCommandeId(Long sousCommandeId) { this.sousCommandeId = sousCommandeId; }

    public Long getOffreId() { return offreId; }
    public void setOffreId(Long offreId) { this.offreId = offreId; }

    public int getQuantite() { return quantite; }
    public void setQuantite(int quantite) { this.quantite = quantite; }

    public BigDecimal getPrixUnitaire() { return prixUnitaire; }
    public void setPrixUnitaire(BigDecimal prixUnitaire) { this.prixUnitaire = prixUnitaire; }

    public BigDecimal getTauxCommission() { return tauxCommission; }
    public void setTauxCommission(BigDecimal tauxCommission) { this.tauxCommission = tauxCommission; }

    public BigDecimal getCommission() { return commission; }
    public void setCommission(BigDecimal commission) { this.commission = commission; }

    public BigDecimal getNetVendeur() { return netVendeur; }
    public void setNetVendeur(BigDecimal netVendeur) { this.netVendeur = netVendeur; }

    public BigDecimal sousTotal() { return prixUnitaire.multiply(BigDecimal.valueOf(quantite)); }

    /** RG-09 : commission = prix x quantite x taux ; net vendeur = sous-total - commission (BigDecimal, 2 decimales). */
    public void calculerCommission() {
        commission = sousTotal().multiply(tauxCommission).setScale(2, java.math.RoundingMode.HALF_UP);
        netVendeur = sousTotal().subtract(commission);
    }

}
