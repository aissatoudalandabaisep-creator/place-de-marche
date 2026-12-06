package modele;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

/** RG-06, RG-09, RG-11, RG-12, RG-13. */
class CommandeTest {

    @Test
    void rg09_commissionEtNetEnBigDecimal() {
        LigneCommande l = new LigneCommande();
        l.setPrixUnitaire(new BigDecimal("12500.00"));
        l.setQuantite(3);
        l.setTauxCommission(new BigDecimal("0.10"));
        l.calculerCommission();
        assertEquals(new BigDecimal("3750.00"), l.getCommission());
        assertEquals(new BigDecimal("33750.00"), l.getNetVendeur());
    }

    @Test
    void rg13_ordreDesTransitions() {
        SousCommande sc = new SousCommande();
        sc.changerStatut(StatutSousCommande.PAYEE);
        sc.changerStatut(StatutSousCommande.EN_PREPARATION);
        sc.changerStatut(StatutSousCommande.EXPEDIEE);
        sc.changerStatut(StatutSousCommande.LIVREE);
        assertEquals(StatutSousCommande.LIVREE, sc.getStatut());
    }

    @Test
    void rg13_transitionInterditeRefusee() {
        SousCommande sc = new SousCommande();
        assertThrows(TransitionInvalideException.class, () -> sc.changerStatut(StatutSousCommande.EXPEDIEE));
    }

    @Test
    void rg06_expirationApres15Minutes() {
        Commande c = new Commande();
        c.setDateCreation(LocalDateTime.now().minusMinutes(16));
        assertTrue(c.estExpiree(LocalDateTime.now()));
        c.setDateCreation(LocalDateTime.now().minusMinutes(10));
        assertFalse(c.estExpiree(LocalDateTime.now()));
    }

    @Test
    void rg11_annulationRefuseeSiExpediee() {
        Commande c = new Commande();
        SousCommande sc = new SousCommande();
        sc.setStatut(StatutSousCommande.EXPEDIEE);
        c.getSousCommandes().add(sc);
        assertFalse(c.peutEtreAnnulee());
    }

    @Test
    void rg12_commandeLivreeQuandToutesLesSousCommandesLeSont() {
        Commande c = new Commande();
        SousCommande a = new SousCommande();
        SousCommande b = new SousCommande();
        a.setStatut(StatutSousCommande.LIVREE);
        b.setStatut(StatutSousCommande.EXPEDIEE);
        c.getSousCommandes().add(a);
        c.getSousCommandes().add(b);
        c.recalculerStatut();
        assertNotEquals(StatutCommande.LIVREE, c.getStatut());
        b.setStatut(StatutSousCommande.LIVREE);
        c.recalculerStatut();
        assertEquals(StatutCommande.LIVREE, c.getStatut());
    }

    @Test
    void rg01_seuleUneBoutiqueValideePeutPublier() {
        Boutique b = new Boutique();
        assertFalse(b.peutPublier());
        b.valider();
        assertTrue(b.peutPublier());
        b.suspendre();
        assertFalse(b.peutPublier());
    }
}
