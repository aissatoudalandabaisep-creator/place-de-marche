package dao;

import java.math.BigDecimal;
import java.sql.Connection;
import java.util.Optional;
import modele.Avis;

public interface AvisDao {
    long creer(Connection c, Avis a);
    boolean existePourLigne(Connection c, long ligneCommandeId);
    Optional<BigDecimal> noteMoyenne(Connection c, long offreId);
}
