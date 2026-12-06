package modele;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class Paiement {

    private Long id;
    private Long commandeId;
    private String idTransaction;
    private BigDecimal montant;
    private StatutPaiement statut;
    private LocalDateTime datePaiement;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getCommandeId() { return commandeId; }
    public void setCommandeId(Long commandeId) { this.commandeId = commandeId; }

    public String getIdTransaction() { return idTransaction; }
    public void setIdTransaction(String idTransaction) { this.idTransaction = idTransaction; }

    public BigDecimal getMontant() { return montant; }
    public void setMontant(BigDecimal montant) { this.montant = montant; }

    public StatutPaiement getStatut() { return statut; }
    public void setStatut(StatutPaiement statut) { this.statut = statut; }

    public LocalDateTime getDatePaiement() { return datePaiement; }
    public void setDatePaiement(LocalDateTime datePaiement) { this.datePaiement = datePaiement; }

}
