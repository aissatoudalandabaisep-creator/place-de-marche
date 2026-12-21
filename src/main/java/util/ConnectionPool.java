package util;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;

/**
 * Pool de connexions ecrit a la main (BlockingQueue).
 * Les connexions rendues par obtenir() sont des proxys : close() les remet
 * dans le pool au lieu de les fermer, donc try-with-resources fonctionne.
 */
public final class ConnectionPool {

    private static ConnectionPool instance;

    private final BlockingQueue<Connection> libres;
    private final int taille;
    private volatile boolean ferme = false;

    private ConnectionPool(String url, String user, String mdp, int taille) throws SQLException {
        this.taille = taille;
        this.libres = new ArrayBlockingQueue<>(taille);
        for (int i = 0; i < taille; i++) {
            libres.add(DriverManager.getConnection(url, user, mdp));
        }
    }

    public static synchronized ConnectionPool getInstance() {
        if (instance == null) {
            try {
                instance = new ConnectionPool(
                        Config.get("db.url"), Config.get("db.user"),
                        Config.get("db.password"), Config.getInt("db.pool.taille")); // votre ligne 37
            } catch (SQLException e) {
                throw new IllegalStateException("Creation du pool impossible : " + e.getMessage(), e);
            }
        }
        return instance;
    }

    /** Emprunte une connexion (attend jusqu'a 5 s si le pool est vide). */
    public Connection obtenir() throws SQLException {
        if (ferme) {
            throw new SQLException("Le pool est ferme");
        }
        try {
            Connection reelle = libres.poll(5, TimeUnit.SECONDS);
            if (reelle == null) {
                throw new SQLException("Pool epuise : aucune connexion libre apres 5 s");
            }
            return envelopper(reelle);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new SQLException("Attente de connexion interrompue", e);
        }
    }

    /** Proxy dont close() rend la connexion au pool, une seule fois. */
    private Connection envelopper(Connection reelle) {
        boolean[] rendue = { false };
        return (Connection) Proxy.newProxyInstance(
                Connection.class.getClassLoader(),
                new Class<?>[] { Connection.class },
                (proxy, methode, args) -> {
                    switch (methode.getName()) {
                        case "close":
                            synchronized (rendue) {
                                if (!rendue[0]) {
                                    rendue[0] = true;
                                    rendre(reelle);
                                }
                            }
                            return null;
                        case "isClosed":
                            return rendue[0] || reelle.isClosed();
                        case "equals":
                            return proxy == args[0];
                        case "hashCode":
                            return System.identityHashCode(proxy);
                        default:
                            if (rendue[0]) {
                                throw new SQLException("Connexion deja rendue au pool");
                            }
                            try {
                                return methode.invoke(reelle, args);
                            } catch (InvocationTargetException e) {
                                throw e.getCause();
                            }
                    }
                });
    }

    private synchronized void rendre(Connection reelle) throws SQLException {
        if (ferme) {
            reelle.close();
            return;
        }
        try {
            if (!reelle.getAutoCommit()) {
                reelle.rollback();
                reelle.setAutoCommit(true);
            }
        } finally {
            libres.offer(reelle);
        }
    }

    /** Ferme le pool : les connexions empruntees seront fermees a leur retour. */
    public synchronized void fermer() {
        ferme = true;
        Connection c;
        while ((c = libres.poll()) != null) {
            try {
                c.close();
            } catch (SQLException e) {
                System.err.println("Erreur de fermeture : " + e.getMessage());
            }
        }
        synchronized (ConnectionPool.class) {
            if (instance == this) {
                instance = null;
            }
        }
    }

    public int getTaille() { return taille; }

    public int getLibres() { return libres.size(); }
}