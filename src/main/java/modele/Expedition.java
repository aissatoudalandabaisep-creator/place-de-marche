package modele;

import java.util.ArrayList;
import java.util.List;

public class Expedition {

    private Long id;
    private Long sousCommandeId;
    private String transporteur;
    private String numeroSuivi;
    private List<EvenementSuivi> evenements = new ArrayList<>();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getSousCommandeId() { return sousCommandeId; }
    public void setSousCommandeId(Long sousCommandeId) { this.sousCommandeId = sousCommandeId; }

    public String getTransporteur() { return transporteur; }
    public void setTransporteur(String transporteur) { this.transporteur = transporteur; }

    public String getNumeroSuivi() { return numeroSuivi; }
    public void setNumeroSuivi(String numeroSuivi) { this.numeroSuivi = numeroSuivi; }

    public List<EvenementSuivi> getEvenements() { return evenements; }
    public void setEvenements(List<EvenementSuivi> evenements) { this.evenements = evenements; }

}
