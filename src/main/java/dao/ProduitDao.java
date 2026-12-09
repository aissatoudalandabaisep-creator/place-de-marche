package dao;

import java.sql.Connection;
import java.util.Optional;
import modele.Produit;

public interface ProduitDao {
    /** Insere le produit et ses attributs (ecritures groupees), renvoie l'identifiant genere. */
    long creer(Connection c, Produit produit);
    Optional<Produit> trouverParId(Connection c, long id);
}
