package modele;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class Commande {

    private Long id;
    private Long clientId;
    private Long adresseLivraisonId;
    private StatutCommande statut = StatutCommande.EN_ATTENTE_PAIEMENT;
    private BigDecimal total = BigDecimal.ZERO;
    private LocalDateTime dateCreation;
    private List<SousCommande> sousCommandes = new ArrayList<>();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getClientId() { return clientId; }
    public void setClientId(Long clientId) { this.clientId = clientId; }

    public Long getAdresseLivraisonId() { return adresseLivraisonId; }
    public void setAdresseLivraisonId(Long adresseLivraisonId) { this.adresseLivraisonId = adresseLivraisonId; }

    public StatutCommande getStatut() { return statut; }
    public void setStatut(StatutCommande statut) { this.statut = statut; }

    public BigDecimal getTotal() { return total; }
    public void setTotal(BigDecimal total) { this.total = total; }

    public LocalDateTime getDateCreation() { return dateCreation; }
    public void setDateCreation(LocalDateTime dateCreation) { this.dateCreation = dateCreation; }

    public List<SousCommande> getSousCommandes() { return sousCommandes; }
    public void setSousCommandes(List<SousCommande> sousCommandes) { this.sousCommandes = sousCommandes; }

    /** RG-06 : une commande non payee 15 minutes apres sa creation expire. */
    public boolean estExpiree(LocalDateTime maintenant) {
        return statut == StatutCommande.EN_ATTENTE_PAIEMENT
                && dateCreation.plusMinutes(15).isBefore(maintenant);
    }

    /** RG-11 : annulable tant qu'aucune sous-commande n'est EXPEDIEE ou LIVREE. */
    public boolean peutEtreAnnulee() {
        if (statut == StatutCommande.ANNULEE || statut == StatutCommande.EXPIREE) return false;
        for (SousCommande sc : sousCommandes) {
            if (sc.getStatut() == StatutSousCommande.EXPEDIEE || sc.getStatut() == StatutSousCommande.LIVREE) return false;
        }
        return true;
    }

    public void calculerTotal() {
        total = BigDecimal.ZERO;
        for (SousCommande sc : sousCommandes) total = total.add(sc.getSousTotal());
    }

    /** RG-12 : la commande est LIVREE quand toutes ses sous-commandes le sont. */
    public void recalculerStatut() {
        if (sousCommandes.isEmpty()) return;
        for (SousCommande sc : sousCommandes) {
            if (sc.getStatut() != StatutSousCommande.LIVREE) return;
        }
        statut = StatutCommande.LIVREE;
    }

}
