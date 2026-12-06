package modele;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class SousCommande {

    private Long id;
    private Long commandeId;
    private Long boutiqueId;
    private StatutSousCommande statut = StatutSousCommande.EN_ATTENTE;
    private BigDecimal sousTotal = BigDecimal.ZERO;
    private List<LigneCommande> lignes = new ArrayList<>();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getCommandeId() { return commandeId; }
    public void setCommandeId(Long commandeId) { this.commandeId = commandeId; }

    public Long getBoutiqueId() { return boutiqueId; }
    public void setBoutiqueId(Long boutiqueId) { this.boutiqueId = boutiqueId; }

    public StatutSousCommande getStatut() { return statut; }
    public void setStatut(StatutSousCommande statut) { this.statut = statut; }

    public BigDecimal getSousTotal() { return sousTotal; }
    public void setSousTotal(BigDecimal sousTotal) { this.sousTotal = sousTotal; }

    public List<LigneCommande> getLignes() { return lignes; }
    public void setLignes(List<LigneCommande> lignes) { this.lignes = lignes; }

    /** RG-13 : refuse toute transition hors de l'ordre autorise. */
    public void changerStatut(StatutSousCommande cible) {
        if (!statut.peutPasserA(cible)) {
            throw new TransitionInvalideException("Transition refusee : " + statut + " -> " + cible);
        }
        statut = cible;
    }

    public void recalculerSousTotal() {
        sousTotal = BigDecimal.ZERO;
        for (LigneCommande l : lignes) sousTotal = sousTotal.add(l.sousTotal());
    }

}
