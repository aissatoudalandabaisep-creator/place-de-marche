package modele;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class Panier {

    private Long id;
    private Long clientId;
    private List<LignePanier> lignes = new ArrayList<>();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getClientId() { return clientId; }
    public void setClientId(Long clientId) { this.clientId = clientId; }

    public List<LignePanier> getLignes() { return lignes; }
    public void setLignes(List<LignePanier> lignes) { this.lignes = lignes; }

    public BigDecimal total() {
        BigDecimal t = BigDecimal.ZERO;
        for (LignePanier l : lignes) t = t.add(l.sousTotal());
        return t;
    }

}
