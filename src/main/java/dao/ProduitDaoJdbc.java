package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.Map;
import java.util.Optional;
import modele.Produit;

public class ProduitDaoJdbc implements ProduitDao {

    @Override
    public long creer(Connection c, Produit p) {
        String sql = "INSERT INTO produit (categorie_id, nom, description, marque) VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, p.getCategorieId());
            ps.setString(2, p.getNom());
            ps.setString(3, p.getDescription());
            ps.setString(4, p.getMarque());
            ps.executeUpdate();
            try (ResultSet cles = ps.getGeneratedKeys()) {
                cles.next();
                p.setId(cles.getLong(1));
            }
        } catch (SQLException e) {
            throw new DaoException("Creation du produit impossible", e);
        }
        if (!p.getAttributs().isEmpty()) {
            // ecritures groupees : un seul aller-retour pour tous les attributs
            try (PreparedStatement ps = c.prepareStatement("INSERT INTO produit_attribut (produit_id, nom, valeur) VALUES (?, ?, ?)")) {
                for (Map.Entry<String, String> a : p.getAttributs().entrySet()) {
                    ps.setLong(1, p.getId());
                    ps.setString(2, a.getKey());
                    ps.setString(3, a.getValue());
                    ps.addBatch();
                }
                ps.executeBatch();
            } catch (SQLException e) {
                throw new DaoException("Creation des attributs impossible", e);
            }
        }
        return p.getId();
    }

    @Override
    public Optional<Produit> trouverParId(Connection c, long id) {
        Produit p = null;
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT id, categorie_id, nom, description, marque, date_creation FROM produit WHERE id = ?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    p = new Produit();
                    p.setId(rs.getLong("id"));
                    p.setCategorieId(rs.getLong("categorie_id"));
                    p.setNom(rs.getString("nom"));
                    p.setDescription(rs.getString("description"));
                    p.setMarque(rs.getString("marque"));
                    Timestamp t = rs.getTimestamp("date_creation");
                    p.setDateCreation(t == null ? null : t.toLocalDateTime());
                }
            }
        } catch (SQLException e) {
            throw new DaoException("Lecture du produit impossible", e);
        }
        if (p == null) return Optional.empty();
        try (PreparedStatement ps = c.prepareStatement("SELECT nom, valeur FROM produit_attribut WHERE produit_id = ?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) p.getAttributs().put(rs.getString("nom"), rs.getString("valeur"));
            }
        } catch (SQLException e) {
            throw new DaoException("Lecture des attributs impossible", e);
        }
        return Optional.of(p);
    }
}
