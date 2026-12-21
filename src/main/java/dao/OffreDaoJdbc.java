package dao;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import modele.EtatOffre;
import modele.Offre;

public class OffreDaoJdbc implements OffreDao {

    private static final String COLONNES =
            "id, produit_id, boutique_id, prix, etat, stock_physique, stock_reserve, seuil_alerte, active, version";

    @Override
    public long creer(Connection c, Offre o) {
        String sql = "INSERT INTO offre (produit_id, boutique_id, prix, etat, stock_physique, stock_reserve, seuil_alerte, active) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, o.getProduitId());
            ps.setLong(2, o.getBoutiqueId());
            ps.setBigDecimal(3, o.getPrix());
            ps.setString(4, o.getEtat().name());
            ps.setInt(5, o.getStockPhysique());
            ps.setInt(6, o.getStockReserve());
            ps.setInt(7, o.getSeuilAlerte());
            ps.setBoolean(8, o.isActive());
            ps.executeUpdate();
            try (ResultSet cles = ps.getGeneratedKeys()) {
                cles.next();
                o.setId(cles.getLong(1));
                return o.getId();
            }
        } catch (SQLException e) {
            throw new DaoException("Creation de l'offre impossible", e);
        }
    }

    @Override
    public Optional<Offre> trouverParId(Connection c, long id) {
        try (PreparedStatement ps = c.prepareStatement("SELECT " + COLONNES + " FROM offre WHERE id = ?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapper(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DaoException("Lecture de l'offre impossible", e);
        }
    }

    @Override
    public Optional<Offre> trouverParIdPourMiseAJour(Connection c, long id) {
        try (PreparedStatement ps = c.prepareStatement("SELECT " + COLONNES + " FROM offre WHERE id = ? FOR UPDATE")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapper(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DaoException("Verrouillage de l'offre impossible", e);
        }
    }

    @Override
    public Optional<Offre> trouverParProduitBoutiqueEtat(Connection c, long produitId, long boutiqueId, EtatOffre etat) {
        String sql = "SELECT " + COLONNES + " FROM offre WHERE produit_id = ? AND boutique_id = ? AND etat = ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, produitId);
            ps.setLong(2, boutiqueId);
            ps.setString(3, etat.name());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapper(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DaoException("Lecture de l'offre impossible", e);
        }
    }

    @Override
    public List<Offre> listerParBoutique(Connection c, long boutiqueId) {
        try (PreparedStatement ps = c.prepareStatement("SELECT " + COLONNES + " FROM offre WHERE boutique_id = ? ORDER BY id")) {
            ps.setLong(1, boutiqueId);
            try (ResultSet rs = ps.executeQuery()) {
                List<Offre> liste = new ArrayList<>();
                while (rs.next()) liste.add(mapper(rs));
                return liste;
            }
        } catch (SQLException e) {
            throw new DaoException("Lecture des offres impossible", e);
        }
    }

    @Override
    public void changerPrix(Connection c, long id, BigDecimal prix) {
        modifier(c, "UPDATE offre SET prix = ? WHERE id = ?", ps -> { ps.setBigDecimal(1, prix); ps.setLong(2, id); });
    }

    @Override
    public void changerActive(Connection c, long id, boolean active) {
        modifier(c, "UPDATE offre SET active = ? WHERE id = ?", ps -> { ps.setBoolean(1, active); ps.setLong(2, id); });
    }

    @Override
    public int desactiverToutesDeBoutique(Connection c, long boutiqueId) {
        try (PreparedStatement ps = c.prepareStatement("UPDATE offre SET active = FALSE WHERE boutique_id = ? AND active = TRUE")) {
            ps.setLong(1, boutiqueId);
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw new DaoException("Desactivation des offres impossible", e);
        }
    }

    @Override
    public boolean mettreAJourStock(Connection c, Offre o) {
        String sql = "UPDATE offre SET stock_physique = ?, stock_reserve = ?, version = version + 1 WHERE id = ? AND version = ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, o.getStockPhysique());
            ps.setInt(2, o.getStockReserve());
            ps.setLong(3, o.getId());
            ps.setInt(4, o.getVersion());
            boolean ok = ps.executeUpdate() == 1;
            if (ok) o.setVersion(o.getVersion() + 1);
            return ok;
        } catch (SQLException e) {
            throw new DaoException("Mise a jour du stock impossible", e);
        }
    }

    private interface Preparation { void remplir(PreparedStatement ps) throws SQLException; }

    private void modifier(Connection c, String sql, Preparation p) {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            p.remplir(ps);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DaoException("Mise a jour de l'offre impossible", e);
        }
    }

    private Offre mapper(ResultSet rs) throws SQLException {
        Offre o = new Offre();
        o.setId(rs.getLong("id"));
        o.setProduitId(rs.getLong("produit_id"));
        o.setBoutiqueId(rs.getLong("boutique_id"));
        o.setPrix(rs.getBigDecimal("prix"));
        o.setEtat(EtatOffre.valueOf(rs.getString("etat")));
        o.setStockPhysique(rs.getInt("stock_physique"));
        o.setStockReserve(rs.getInt("stock_reserve"));
        o.setSeuilAlerte(rs.getInt("seuil_alerte"));
        o.setActive(rs.getBoolean("active"));
        o.setVersion(rs.getInt("version"));
        return o;
    }
}
