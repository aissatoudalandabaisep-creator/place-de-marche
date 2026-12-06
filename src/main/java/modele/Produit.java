package modele;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

public class Produit {

    private Long id;
    private Long categorieId;
    private String nom;
    private String description;
    private String marque;
    private Map<String, String> attributs = new LinkedHashMap<>();
    private LocalDateTime dateCreation;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getCategorieId() { return categorieId; }
    public void setCategorieId(Long categorieId) { this.categorieId = categorieId; }

    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getMarque() { return marque; }
    public void setMarque(String marque) { this.marque = marque; }

    public Map<String, String> getAttributs() { return attributs; }
    public void setAttributs(Map<String, String> attributs) { this.attributs = attributs; }

    public LocalDateTime getDateCreation() { return dateCreation; }
    public void setDateCreation(LocalDateTime dateCreation) { this.dateCreation = dateCreation; }

}
