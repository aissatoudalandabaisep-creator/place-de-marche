package dao;

import java.util.Optional;
import modele.Utilisateur;

public interface UtilisateurDao {

    /** Insere l'utilisateur et renvoie son identifiant genere. Leve EmailDejaUtiliseException si l'e-mail existe. */
    long creer(Utilisateur u);

    Optional<Utilisateur> trouverParEmail(String email);

    Optional<Utilisateur> trouverParId(long id);
}
