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
import modele.Boutique;
import modele.StatutBoutique;

public class BoutiqueDaoJdbc implements BoutiqueDao {

    private static final String COLONNES =
            "id, proprietaire_id, nom, description, coordonnees_reversement, statut, taux_commission";

    @Override
    public long creer(Connection c, Boutique b) {
        String sql = "INSERT INTO boutique (proprietaire_id, nom, description, coordonnees_reversement, statut, taux_commission) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, b.getProprietaireId());
            ps.setString(2, b.getNom());
            ps.setString(3, b.getDescription());
            ps.setString(4, b.getCoordonneesReversement());
            ps.setString(5, b.getStatut().name());
            if (b.getTauxCommission() == null) ps.setNull(6, Types.DECIMAL); else ps.setBigDecimal(6, b.getTauxCommission());
            ps.executeUpdate();
            try (ResultSet cles = ps.getGeneratedKeys()) {
                cles.next();
                b.setId(cles.getLong(1));
                return b.getId();
            }
        } catch (SQLException e) {
            throw new DaoException("Creation de la boutique impossible", e);
        }
    }

    @Override
    public Optional<Boutique> trouverParId(Connection c, long id) {
        return un(c, "SELECT " + COLONNES + " FROM boutique WHERE id = ?", id);
    }

    @Override
    public Optional<Boutique> trouverParProprietaire(Connection c, long utilisateurId) {
        return un(c, "SELECT " + COLONNES + " FROM boutique WHERE proprietaire_id = ?", utilisateurId);
    }

    @Override
    public List<Boutique> listerParStatut(Connection c, StatutBoutique statut) {
        String sql = "SELECT " + COLONNES + " FROM boutique WHERE statut = ? ORDER BY id";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, statut.name());
            try (ResultSet rs = ps.executeQuery()) {
                List<Boutique> liste = new ArrayList<>();
                while (rs.next()) liste.add(mapper(rs));
                return liste;
            }
        } catch (SQLException e) {
            throw new DaoException("Lecture des boutiques impossible", e);
        }
    }

    @Override
    public void changerStatut(Connection c, long id, StatutBoutique statut) {
        try (PreparedStatement ps = c.prepareStatement("UPDATE boutique SET statut = ? WHERE id = ?")) {
            ps.setString(1, statut.name());
            ps.setLong(2, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DaoException("Changement de statut impossible", e);
        }
    }

    private Optional<Boutique> un(Connection c, String sql, long param) {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, param);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapper(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DaoException("Lecture de la boutique impossible", e);
        }
    }

    private Boutique mapper(ResultSet rs) throws SQLException {
        Boutique b = new Boutique();
        b.setId(rs.getLong("id"));
        b.setProprietaireId(rs.getLong("proprietaire_id"));
        b.setNom(rs.getString("nom"));
        b.setDescription(rs.getString("description"));
        b.setCoordonneesReversement(rs.getString("coordonnees_reversement"));
        b.setStatut(StatutBoutique.valueOf(rs.getString("statut")));
        b.setTauxCommission(rs.getBigDecimal("taux_commission"));
        return b;
    }
}
