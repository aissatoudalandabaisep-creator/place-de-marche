package dao;

import java.sql.Connection;
import java.util.List;
import java.util.Optional;
import modele.Categorie;

public interface CategorieDao {
    long creer(Connection c, Categorie categorie);
    Optional<Categorie> trouverParId(Connection c, long id);
    /** Toutes les categories (l'arbre se reconstruit avec parentId). */
    List<Categorie> toutes(Connection c);
}
