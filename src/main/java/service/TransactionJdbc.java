package service;

import dao.DaoException;
import java.sql.Connection;
import java.sql.SQLException;
import util.ConnectionPool;

/** Transaction explicite : commit si tout va bien, rollback en cas d'erreur. */
public class TransactionJdbc implements Transaction {

    @Override
    public <T> T executer(Travail<T> travail) {
        try (Connection c = ConnectionPool.getInstance().obtenir()) {
            c.setAutoCommit(false);

            try {
                T resultat = travail.executer(c);
                c.commit();
                return resultat;

            } catch (RuntimeException | Error e) {
                try {
                    c.rollback();
                } catch (SQLException erreurRollback) {
                    e.addSuppressed(erreurRollback);
                }
                throw e;
            }

        } catch (SQLException e) {
            throw new DaoException("Erreur de transaction : " + e.getMessage(), e);
        }
    }
}