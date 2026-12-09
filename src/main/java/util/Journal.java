package util;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;

/** Journal simple (console + fichier logs/journal.log) : sert aux alertes de stock et aux e-mails simules. */
public final class Journal {

    private static final Path FICHIER = Path.of("logs", "journal.log");

    private Journal() { }

    public static void alerte(String message) { ecrire("ALERTE", message); }

    public static void info(String message) { ecrire("INFO", message); }

    private static synchronized void ecrire(String niveau, String message) {
        String ligne = LocalDateTime.now() + " [" + niveau + "] " + message + System.lineSeparator();
        System.out.print(ligne);
        try {
            Files.createDirectories(FICHIER.getParent());
            Files.writeString(FICHIER, ligne, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            System.err.println("Journal indisponible : " + e.getMessage());
        }
    }
}
