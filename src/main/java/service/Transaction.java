package service;

import java.sql.Connection;

/** Execute un travail dans une transaction JDBC (commit si tout va bien, rollback sur toute exception). */
public interface Transaction {

    interface Travail<T> {
        T executer(Connection c);
    }

    <T> T executer(Travail<T> travail);
}
