package service;

import static org.junit.jupiter.api.Assertions.*;

import dao.UtilisateurDao;
import java.sql.Connection;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import modele.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import util.Session;

/** EF-01, RG-15 avec un DAO en memoire (aucune base necessaire). */
class CompteServiceTest {

    private CompteService service;
    private final Map<String, Utilisateur> base = new HashMap<>();

    @BeforeEach
    void init() {
        base.clear();
        Session.fermer();
        service = new CompteService(new UtilisateurDao() {
            long seq = 0;
            public long creer(Utilisateur u) { u.setId(++seq); base.put(u.getEmail(), u); return seq; }
            public Optional<Utilisateur> trouverParEmail(String e) { return Optional.ofNullable(base.get(e)); }
            public void changerRole(Connection c, long id, Role r) { }
            public Optional<Utilisateur> trouverParId(long id) {
                return base.values().stream().filter(u -> u.getId() == id).findFirst();
            }
        });
    }

    @Test
    void ef01_inscriptionPuisConnexion() {
        service.inscrire("Awa Diop", "awa@exemple.sn", "motdepasse1", "770000000");
        Utilisateur u = service.connecter("awa@exemple.sn", "motdepasse1");
        assertEquals(Role.CLIENT, u.getRole());
        assertSame(u, Session.getCourant());
    }

    @Test
    void ef01_emailUnique() {
        service.inscrire("Awa", "awa@exemple.sn", "motdepasse1", null);
        assertThrows(EmailDejaUtiliseException.class,
                () -> service.inscrire("Autre", "AWA@exemple.sn", "motdepasse2", null));
    }

    @Test
    void rg15_motDePasseStockeHache() {
        Utilisateur u = service.inscrire("Awa", "awa@exemple.sn", "motdepasse1", null);
        assertNotEquals("motdepasse1", u.getMotDePasseHash());
    }

    @Test
    void connexionRefuseeSiMauvaisMotDePasse() {
        service.inscrire("Awa", "awa@exemple.sn", "motdepasse1", null);
        assertThrows(IdentifiantsInvalidesException.class, () -> service.connecter("awa@exemple.sn", "faux"));
    }

    @Test
    void validationDesChamps() {
        ValidationException e = assertThrows(ValidationException.class,
                () -> service.inscrire("Awa", "pas-un-email", "motdepasse1", null));
        assertEquals("email", e.getChamp());
        assertThrows(ValidationException.class, () -> service.inscrire("Awa", "a@b.sn", "court", null));
    }

    @Test
    void rg15_roleVerifieDansLaCoucheService() {
        service.inscrire("Awa", "awa@exemple.sn", "motdepasse1", null);
        service.connecter("awa@exemple.sn", "motdepasse1");
        assertThrows(AccesRefuseException.class, () -> Session.exigerRole(Role.ADMIN));
        assertNotNull(Session.exigerRole(Role.CLIENT));
    }
}
