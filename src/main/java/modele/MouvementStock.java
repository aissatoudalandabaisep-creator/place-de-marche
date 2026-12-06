package modele;

import java.time.LocalDateTime;

public class MouvementStock {

    private Long id;
    private Long offreId;
    private TypeMouvement type;
    private int quantite;
    private LocalDateTime dateMouvement;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getOffreId() { return offreId; }
    public void setOffreId(Long offreId) { this.offreId = offreId; }

    public TypeMouvement getType() { return type; }
    public void setType(TypeMouvement type) { this.type = type; }

    public int getQuantite() { return quantite; }
    public void setQuantite(int quantite) { this.quantite = quantite; }

    public LocalDateTime getDateMouvement() { return dateMouvement; }
    public void setDateMouvement(LocalDateTime dateMouvement) { this.dateMouvement = dateMouvement; }

}
