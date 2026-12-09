package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.Optional;
import modele.EmailDejaUtiliseException;
import modele.Role;
import modele.Utilisateur;
import util.ConnectionPool;

/** Implementation JDBC : PreparedStatement partout, ResultSet -> objet ecrit a la main. */
public class UtilisateurDaoJdbc implements UtilisateurDao {

    private static final String COLONNES = "id, nom, email, mot_de_passe_hash, telephone, role, date_creation";

    @Override
    public long creer(Utilisateur u) {
        String sql = "INSERT INTO utilisateur (nom, email, mot_de_passe_hash, telephone, role) VALUES (?, ?, ?, ?, ?)";
        try (Connection c = ConnectionPool.getInstance().obtenir();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, u.getNom());
            ps.setString(2, u.getEmail());
            ps.setString(3, u.getMotDePasseHash());
            ps.setString(4, u.getTelephone());
            ps.setString(5, u.getRole().name());
            ps.executeUpdate();
            try (ResultSet cles = ps.getGeneratedKeys()) {
                cles.next();
                long id = cles.getLong(1);
                u.setId(id);
                return id;
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            throw new EmailDejaUtiliseException("Cette adresse e-mail est deja utilisee");
        } catch (SQLException e) {
            throw new DaoException("Creation de l'utilisateur impossible", e);
        }
    }

    @Override
    public Optional<Utilisateur> trouverParEmail(String email) {
        return chercher("SELECT " + COLONNES + " FROM utilisateur WHERE email = ?", email);
    }

    @Override
    public Optional<Utilisateur> trouverParId(long id) {
        return chercher("SELECT " + COLONNES + " FROM utilisateur WHERE id = ?", id);
    }

    @Override
    public void changerRole(Connection c, long id, Role role) {
        try (PreparedStatement ps = c.prepareStatement("UPDATE utilisateur SET role = ? WHERE id = ?")) {
            ps.setString(1, role.name());
            ps.setLong(2, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DaoException("Changement de role impossible", e);
        }
    }

    private Optional<Utilisateur> chercher(String sql, Object parametre) {
        try (Connection c = ConnectionPool.getInstance().obtenir();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setObject(1, parametre);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapper(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DaoException("Lecture de l'utilisateur impossible", e);
        }
    }

    private Utilisateur mapper(ResultSet rs) throws SQLException {
        Utilisateur u = new Utilisateur();
        u.setId(rs.getLong("id"));
        u.setNom(rs.getString("nom"));
        u.setEmail(rs.getString("email"));
        u.setMotDePasseHash(rs.getString("mot_de_passe_hash"));
        u.setTelephone(rs.getString("telephone"));
        u.setRole(Role.valueOf(rs.getString("role")));
        Timestamp t = rs.getTimestamp("date_creation");
        u.setDateCreation(t == null ? null : t.toLocalDateTime());
        return u;
    }
}
