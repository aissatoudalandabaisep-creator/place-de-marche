package util;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/** Lecture de config.properties (dans src/main/resources). */
public final class Config {

    private static final Properties PROPS = new Properties();

    static {
        try (InputStream in = Config.class.getResourceAsStream("/config.properties")) {
            if (in == null) {
                throw new IllegalStateException("config.properties introuvable dans le classpath");
            }
            PROPS.load(in);
        } catch (IOException e) {
            throw new IllegalStateException("Lecture de config.properties impossible", e);
        }
    }

    private Config() { }

    public static String get(String cle) {
        String valeur = PROPS.getProperty(cle);
        if (valeur == null) {
            throw new IllegalStateException("Cle manquante dans config.properties : " + cle);
        }
        return valeur;
    }

    public static int getInt(String cle) {
        return Integer.parseInt(get(cle).trim());
    }
}
