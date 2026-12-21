package modele;

import java.math.BigDecimal;

/** EF-23 : chiffre d'affaires brut, commissions et net a reverser sur une periode. */
public class Releve {
    private final int nombreSousCommandes;
    private final BigDecimal brut;
    private final BigDecimal commissions;
    private final BigDecimal net;

    public Releve(int nombreSousCommandes, BigDecimal brut, BigDecimal commissions, BigDecimal net) {
        this.nombreSousCommandes = nombreSousCommandes;
        this.brut = brut;
        this.commissions = commissions;
        this.net = net;
    }

    public int getNombreSousCommandes() { return nombreSousCommandes; }
    public BigDecimal getBrut() { return brut; }
    public BigDecimal getCommissions() { return commissions; }
    public BigDecimal getNet() { return net; }
}
