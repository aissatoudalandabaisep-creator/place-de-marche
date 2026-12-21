package dao;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Optional;
import modele.Avis;

public class AvisDaoJdbc implements AvisDao {

    @Override
    public long creer(Connection c, Avis a) {
        String sql = "INSERT INTO avis (ligne_commande_id, offre_id, client_id, note, commentaire) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, a.getLigneCommandeId());
            ps.setLong(2, a.getOffreId());
            ps.setLong(3, a.getClientId());
            ps.setInt(4, a.getNote());
            ps.setString(5, a.getCommentaire());
            ps.executeUpdate();
            try (ResultSet cles = ps.getGeneratedKeys()) {
                cles.next();
                a.setId(cles.getLong(1));
                return a.getId();
            }
        } catch (SQLException e) {
            throw new DaoException("Enregistrement de l'avis impossible", e);
        }
    }

    @Override
    public boolean existePourLigne(Connection c, long ligneCommandeId) {
        try (PreparedStatement ps = c.prepareStatement("SELECT 1 FROM avis WHERE ligne_commande_id = ?")) {
            ps.setLong(1, ligneCommandeId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw new DaoException("Lecture de l'avis impossible", e);
        }
    }

    @Override
    public Optional<BigDecimal> noteMoyenne(Connection c, long offreId) {
        try (PreparedStatement ps = c.prepareStatement("SELECT AVG(note) FROM avis WHERE offre_id = ?")) {
            ps.setLong(1, offreId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return Optional.ofNullable(rs.getBigDecimal(1));
            }
        } catch (SQLException e) {
            throw new DaoException("Calcul de la note moyenne impossible", e);
        }
    }
}
