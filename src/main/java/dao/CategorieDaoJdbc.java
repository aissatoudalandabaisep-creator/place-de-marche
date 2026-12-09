package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import modele.Categorie;

public class CategorieDaoJdbc implements CategorieDao {

    @Override
    public long creer(Connection c, Categorie cat) {
        String sql = "INSERT INTO categorie (parent_id, nom, taux_commission) VALUES (?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            if (cat.getParentId() == null) ps.setNull(1, Types.BIGINT); else ps.setLong(1, cat.getParentId());
            ps.setString(2, cat.getNom());
            if (cat.getTauxCommission() == null) ps.setNull(3, Types.DECIMAL); else ps.setBigDecimal(3, cat.getTauxCommission());
            ps.executeUpdate();
            try (ResultSet cles = ps.getGeneratedKeys()) {
                cles.next();
                cat.setId(cles.getLong(1));
                return cat.getId();
            }
        } catch (SQLException e) {
            throw new DaoException("Creation de la categorie impossible", e);
        }
    }

    @Override
    public Optional<Categorie> trouverParId(Connection c, long id) {
        try (PreparedStatement ps = c.prepareStatement("SELECT id, parent_id, nom, taux_commission FROM categorie WHERE id = ?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapper(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DaoException("Lecture de la categorie impossible", e);
        }
    }

    @Override
    public List<Categorie> toutes(Connection c) {
        try (PreparedStatement ps = c.prepareStatement("SELECT id, parent_id, nom, taux_commission FROM categorie ORDER BY nom");
             ResultSet rs = ps.executeQuery()) {
            List<Categorie> liste = new ArrayList<>();
            while (rs.next()) liste.add(mapper(rs));
            return liste;
        } catch (SQLException e) {
            throw new DaoException("Lecture des categories impossible", e);
        }
    }

    private Categorie mapper(ResultSet rs) throws SQLException {
        Categorie cat = new Categorie();
        cat.setId(rs.getLong("id"));
        long parent = rs.getLong("parent_id");
        cat.setParentId(rs.wasNull() ? null : parent);
        cat.setNom(rs.getString("nom"));
        cat.setTauxCommission(rs.getBigDecimal("taux_commission"));
        return cat;
    }
}
