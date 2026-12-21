package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import modele.Adresse;

public class AdresseDaoJdbc implements AdresseDao {

    private static final String COLONNES = "id, utilisateur_id, libelle, ligne1, ville, pays, par_defaut";

    @Override
    public long creer(Connection c, Adresse a) {
        String sql = "INSERT INTO adresse (utilisateur_id, libelle, ligne1, ville, pays, par_defaut) VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, a.getUtilisateurId());
            ps.setString(2, a.getLibelle());
            ps.setString(3, a.getLigne1());
            ps.setString(4, a.getVille());
            ps.setString(5, a.getPays());
            ps.setBoolean(6, a.isParDefaut());
            ps.executeUpdate();
            try (ResultSet cles = ps.getGeneratedKeys()) {
                cles.next();
                a.setId(cles.getLong(1));
                return a.getId();
            }
        } catch (SQLException e) {
            throw new DaoException("Creation de l'adresse impossible", e);
        }
    }

    @Override
    public Optional<Adresse> trouverParId(Connection c, long id) {
        try (PreparedStatement ps = c.prepareStatement("SELECT " + COLONNES + " FROM adresse WHERE id = ?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapper(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DaoException("Lecture de l'adresse impossible", e);
        }
    }

    @Override
    public List<Adresse> listerParClient(Connection c, long utilisateurId) {
        try (PreparedStatement ps = c.prepareStatement("SELECT " + COLONNES + " FROM adresse WHERE utilisateur_id = ? ORDER BY id")) {
            ps.setLong(1, utilisateurId);
            try (ResultSet rs = ps.executeQuery()) {
                List<Adresse> liste = new ArrayList<>();
                while (rs.next()) liste.add(mapper(rs));
                return liste;
            }
        } catch (SQLException e) {
            throw new DaoException("Lecture des adresses impossible", e);
        }
    }

    @Override
    public void retirerDefaut(Connection c, long utilisateurId) {
        try (PreparedStatement ps = c.prepareStatement("UPDATE adresse SET par_defaut = FALSE WHERE utilisateur_id = ?")) {
            ps.setLong(1, utilisateurId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DaoException("Mise a jour des adresses impossible", e);
        }
    }

    private Adresse mapper(ResultSet rs) throws SQLException {
        Adresse a = new Adresse();
        a.setId(rs.getLong("id"));
        a.setUtilisateurId(rs.getLong("utilisateur_id"));
        a.setLibelle(rs.getString("libelle"));
        a.setLigne1(rs.getString("ligne1"));
        a.setVille(rs.getString("ville"));
        a.setPays(rs.getString("pays"));
        a.setParDefaut(rs.getBoolean("par_defaut"));
        return a;
    }
}
