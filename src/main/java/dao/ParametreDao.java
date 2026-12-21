package dao;

import java.sql.Connection;
import java.util.Optional;

public interface ParametreDao {
    Optional<String> valeur(Connection c, String cle);
}
