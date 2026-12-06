package util;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/** Hachage des mots de passe avec sel : PBKDF2 (RG-15). Format stocke : iterations:sel:hash. */
public final class MotDePasse {

    private static final int ITERATIONS = 120_000;
    private static final int TAILLE_SEL = 16;
    private static final int TAILLE_HASH_BITS = 256;
    private static final String ALGO = "PBKDF2WithHmacSHA256";

    private MotDePasse() { }

    public static String hacher(String motDePasse) {
        byte[] sel = new byte[TAILLE_SEL];
        new SecureRandom().nextBytes(sel);
        byte[] hash = deriver(motDePasse.toCharArray(), sel, ITERATIONS);
        return ITERATIONS + ":" + Base64.getEncoder().encodeToString(sel)
                + ":" + Base64.getEncoder().encodeToString(hash);
    }

    public static boolean verifier(String motDePasse, String stocke) {
        String[] parties = stocke.split(":");
        if (parties.length != 3) {
            return false;
        }
        int iterations = Integer.parseInt(parties[0]);
        byte[] sel = Base64.getDecoder().decode(parties[1]);
        byte[] attendu = Base64.getDecoder().decode(parties[2]);
        byte[] calcule = deriver(motDePasse.toCharArray(), sel, iterations);
        return MessageDigest.isEqual(attendu, calcule); // comparaison en temps constant
    }

    private static byte[] deriver(char[] mdp, byte[] sel, int iterations) {
        try {
            PBEKeySpec spec = new PBEKeySpec(mdp, sel, iterations, TAILLE_HASH_BITS);
            return SecretKeyFactory.getInstance(ALGO).generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Hachage impossible", e);
        }
    }
}
