package dao;

import java.sql.Connection;
import java.util.List;
import java.util.Optional;
import modele.Adresse;

public interface AdresseDao {
    long creer(Connection c, Adresse a);
    Optional<Adresse> trouverParId(Connection c, long id);
    List<Adresse> listerParClient(Connection c, long utilisateurId);
    void retirerDefaut(Connection c, long utilisateurId);
}
