package modele;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

/** RG-03, RG-04, EF-14, EF-15. */
class OffreTest {

    private Offre offre(int physique) {
        Offre o = new Offre();
        o.setStockPhysique(physique);
        return o;
    }

    @Test
    void rg03_stockDisponibleEgalPhysiqueMoinsReserve() {
        Offre o = offre(10);
        o.reserver(4);
        assertEquals(6, o.stockDisponible());
    }

    @Test
    void rg03_stockNeDevientJamaisNegatif() {
        Offre o = offre(3);
        assertThrows(StockInsuffisantException.class, () -> o.reserver(4));
        assertEquals(3, o.stockDisponible());
    }

    @Test
    void ef14_paiementDecrementeDefinitivement() {
        Offre o = offre(5);
        o.reserver(2);
        o.confirmerSortie(2);
        assertEquals(3, o.getStockPhysique());
        assertEquals(0, o.getStockReserve());
    }

    @Test
    void liberationRendLeStock() {
        Offre o = offre(5);
        o.reserver(2);
        o.liberer(2);
        assertEquals(5, o.stockDisponible());
    }

    @Test
    void ef15_alerteSousSeuil() {
        Offre o = offre(6);
        o.setSeuilAlerte(5);
        assertFalse(o.estSousSeuil());
        o.reserver(2);
        assertTrue(o.estSousSeuil());
    }
}
