package service;

import dao.UtilisateurDao;
import java.util.regex.Pattern;
import modele.EmailDejaUtiliseException;
import modele.IdentifiantsInvalidesException;
import modele.Role;
import modele.Utilisateur;
import modele.ValidationException;
import util.MotDePasse;
import util.Session;

/** EF-01 : inscription d'un client et connexion par e-mail / mot de passe (RG-15 : mot de passe hache). */
public class CompteService {

    private static final Pattern EMAIL = Pattern.compile("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$");
    private static final int LONGUEUR_MIN_MDP = 8;

    private final UtilisateurDao utilisateurs;

    public CompteService(UtilisateurDao utilisateurs) {
        this.utilisateurs = utilisateurs;
    }

    public Utilisateur inscrire(String nom, String email, String motDePasse, String telephone) {
        if (nom == null || nom.isBlank()) throw new ValidationException("nom", "Le nom est obligatoire");
        if (email == null || !EMAIL.matcher(email.trim()).matches()) {
            throw new ValidationException("email", "Adresse e-mail invalide");
        }
        if (motDePasse == null || motDePasse.length() < LONGUEUR_MIN_MDP) {
            throw new ValidationException("motDePasse", "Le mot de passe doit contenir au moins " + LONGUEUR_MIN_MDP + " caracteres");
        }
        String emailNormalise = email.trim().toLowerCase();
        if (utilisateurs.trouverParEmail(emailNormalise).isPresent()) {
            throw new EmailDejaUtiliseException("Cette adresse e-mail est deja utilisee");
        }
        Utilisateur u = new Utilisateur();
        u.setNom(nom.trim());
        u.setEmail(emailNormalise);
        u.setMotDePasseHash(MotDePasse.hacher(motDePasse));
        u.setTelephone(telephone == null || telephone.isBlank() ? null : telephone.trim());
        u.setRole(Role.CLIENT);
        utilisateurs.creer(u);
        return u;
    }

    /** Meme message d'erreur que l'e-mail soit inconnu ou le mot de passe faux (pas de fuite d'information). */
    public Utilisateur connecter(String email, String motDePasse) {
        if (email == null || motDePasse == null) throw new IdentifiantsInvalidesException("E-mail ou mot de passe incorrect");
        Utilisateur u = utilisateurs.trouverParEmail(email.trim().toLowerCase())
                .orElseThrow(() -> new IdentifiantsInvalidesException("E-mail ou mot de passe incorrect"));
        if (!MotDePasse.verifier(motDePasse, u.getMotDePasseHash())) {
            throw new IdentifiantsInvalidesException("E-mail ou mot de passe incorrect");
        }
        Session.ouvrir(u);
        return u;
    }

    public void deconnecter() { Session.fermer(); }
}
