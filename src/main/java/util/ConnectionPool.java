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
                        Config.get("db.password"), Config.getInt("db.pool.taille"));
            } catch (SQLException e) {
                throw new IllegalStateException("Creation du pool impossible : " + e.getMessage(), e);
            }
        }
        return instance;
    }

    /** Emprunte une connexion (attend jusqu'a 5 s si le pool est vide). */
    public Connection obtenir() throws SQLException {
        try {
            Connection reelle = libres.poll(5, TimeUnit.SECONDS);
            if (reelle == null) {
                throw new SQLException("Pool epuise : aucune connexion libre apres 5 s");
            }
            return (Connection) Proxy.newProxyInstance(
                    Connection.class.getClassLoader(),
                    new Class<?>[] { Connection.class },
                    (proxy, methode, args) -> {
                        if (methode.getName().equals("close")) {
                            if (!reelle.getAutoCommit()) {
                                reelle.rollback();
                                reelle.setAutoCommit(true);
                            }
                            libres.offer(reelle);
                            return null;
                        }
                        try {
                            return methode.invoke(reelle, args);
                        } catch (InvocationTargetException e) {
                            throw e.getCause();
                        }
                    });
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new SQLException("Attente de connexion interrompue", e);
        }
    }

    /** Ferme reellement toutes les connexions libres (a appeler a l'arret de l'application). */
    public synchronized void fermer() {
        Connection c;
        while ((c = libres.poll()) != null) {
            try { c.close(); } catch (SQLException ignore) { }
        }
        instance = null;
    }

    public int getTaille() { return taille; }

    public int getLibres() { return libres.size(); }
}
