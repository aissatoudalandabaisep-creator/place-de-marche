package dao;

import java.sql.Connection;
import java.util.Optional;
import modele.Role;
import modele.Utilisateur;

public interface UtilisateurDao {

    /** Insere l'utilisateur et renvoie son identifiant genere. Leve EmailDejaUtiliseException si l'e-mail existe. */
    long creer(Utilisateur u);

    Optional<Utilisateur> trouverParEmail(String email);

    Optional<Utilisateur> trouverParId(long id);

    /** Change le role (ex. CLIENT -> VENDEUR a la validation d'une boutique), dans la transaction de l'appelant. */
    void changerRole(Connection c, long id, Role role);
}
