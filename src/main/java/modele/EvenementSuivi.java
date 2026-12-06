package modele;

import java.time.LocalDateTime;

public class EvenementSuivi {

    private Long id;
    private Long expeditionId;
    private TypeEvenement type;
    private LocalDateTime dateEvenement;
    private String commentaire;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getExpeditionId() { return expeditionId; }
    public void setExpeditionId(Long expeditionId) { this.expeditionId = expeditionId; }

    public TypeEvenement getType() { return type; }
    public void setType(TypeEvenement type) { this.type = type; }

    public LocalDateTime getDateEvenement() { return dateEvenement; }
    public void setDateEvenement(LocalDateTime dateEvenement) { this.dateEvenement = dateEvenement; }

    public String getCommentaire() { return commentaire; }
    public void setCommentaire(String commentaire) { this.commentaire = commentaire; }

}
