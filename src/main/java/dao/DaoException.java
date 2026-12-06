package dao;

/** Erreur technique d'acces aux donnees (enveloppe une SQLException). */
public class DaoException extends RuntimeException {
    public DaoException(String message, Throwable cause) { super(message, cause); }
}
