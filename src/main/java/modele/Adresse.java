package modele;

public class Adresse {

    private Long id;
    private Long utilisateurId;
    private String libelle;
    private String ligne1;
    private String ville;
    private String pays;
    private boolean parDefaut;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getUtilisateurId() { return utilisateurId; }
    public void setUtilisateurId(Long utilisateurId) { this.utilisateurId = utilisateurId; }

    public String getLibelle() { return libelle; }
    public void setLibelle(String libelle) { this.libelle = libelle; }

    public String getLigne1() { return ligne1; }
    public void setLigne1(String ligne1) { this.ligne1 = ligne1; }

    public String getVille() { return ville; }
    public void setVille(String ville) { this.ville = ville; }

    public String getPays() { return pays; }
    public void setPays(String pays) { this.pays = pays; }

    public boolean isParDefaut() { return parDefaut; }
    public void setParDefaut(boolean parDefaut) { this.parDefaut = parDefaut; }

}
