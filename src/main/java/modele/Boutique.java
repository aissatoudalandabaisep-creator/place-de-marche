package modele;

import java.math.BigDecimal;

public class Boutique {

    private Long id;
    private Long proprietaireId;
    private String nom;
    private String description;
    private String coordonneesReversement;
    private StatutBoutique statut = StatutBoutique.EN_ATTENTE;
    private BigDecimal tauxCommission;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getProprietaireId() { return proprietaireId; }
    public void setProprietaireId(Long proprietaireId) { this.proprietaireId = proprietaireId; }

    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getCoordonneesReversement() { return coordonneesReversement; }
    public void setCoordonneesReversement(String coordonneesReversement) { this.coordonneesReversement = coordonneesReversement; }

    public StatutBoutique getStatut() { return statut; }
    public void setStatut(StatutBoutique statut) { this.statut = statut; }

    public BigDecimal getTauxCommission() { return tauxCommission; }
    public void setTauxCommission(BigDecimal tauxCommission) { this.tauxCommission = tauxCommission; }

    /** RG-01 : seule une boutique VALIDEE peut publier des offres. */
    public boolean peutPublier() { return statut == StatutBoutique.VALIDEE; }

    public void valider()   { statut = StatutBoutique.VALIDEE; }
    public void suspendre() { statut = StatutBoutique.SUSPENDUE; }
    public void reactiver() { statut = StatutBoutique.VALIDEE; }

}
