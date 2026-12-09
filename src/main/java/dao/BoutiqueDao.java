package dao;

import java.sql.Connection;
import java.util.List;
import java.util.Optional;
import modele.Boutique;
import modele.StatutBoutique;

public interface BoutiqueDao {
    long creer(Connection c, Boutique b);
    Optional<Boutique> trouverParId(Connection c, long id);
    Optional<Boutique> trouverParProprietaire(Connection c, long utilisateurId);
    List<Boutique> listerParStatut(Connection c, StatutBoutique statut);
    void changerStatut(Connection c, long id, StatutBoutique statut);
}
