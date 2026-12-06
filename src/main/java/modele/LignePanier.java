package modele;

import java.math.BigDecimal;

public class LignePanier {

    private Long offreId;
    private int quantite;
    private BigDecimal prixUnitaire;

    public Long getOffreId() { return offreId; }
    public void setOffreId(Long offreId) { this.offreId = offreId; }

    public int getQuantite() { return quantite; }
    public void setQuantite(int quantite) { this.quantite = quantite; }

    public BigDecimal getPrixUnitaire() { return prixUnitaire; }
    public void setPrixUnitaire(BigDecimal prixUnitaire) { this.prixUnitaire = prixUnitaire; }

    public BigDecimal sousTotal() { return prixUnitaire.multiply(BigDecimal.valueOf(quantite)); }

}
