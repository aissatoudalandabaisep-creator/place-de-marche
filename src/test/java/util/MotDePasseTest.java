package util;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

/** RG-15 : hachage PBKDF2 avec sel. */
class MotDePasseTest {

    @Test
    void verifieLeBonMotDePasse() {
        String h = MotDePasse.hacher("secret123");
        assertTrue(MotDePasse.verifier("secret123", h));
        assertFalse(MotDePasse.verifier("autre", h));
    }

    @Test
    void deuxHachagesDuMemeMotDePasseDifferent() {
        assertNotEquals(MotDePasse.hacher("secret123"), MotDePasse.hacher("secret123"));
    }

    @Test
    void leMotDePasseNEstPasStockeEnClair() {
        assertFalse(MotDePasse.hacher("secret123").contains("secret123"));
    }
}
