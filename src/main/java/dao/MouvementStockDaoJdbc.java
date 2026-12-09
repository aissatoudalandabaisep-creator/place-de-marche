package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import modele.MouvementStock;
import modele.TypeMouvement;

public class MouvementStockDaoJdbc implements MouvementStockDao {

    @Override
    public void enregistrer(Connection c, MouvementStock m) {
        try (PreparedStatement ps = c.prepareStatement("INSERT INTO mouvement_stock (offre_id, type, quantite) VALUES (?, ?, ?)")) {
            ps.setLong(1, m.getOffreId());
            ps.setString(2, m.getType().name());
            ps.setInt(3, m.getQuantite());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DaoException("Enregistrement du mouvement impossible", e);
        }
    }

    @Override
    public List<MouvementStock> listerParOffre(Connection c, long offreId) {
        String sql = "SELECT id, offre_id, type, quantite, date_mouvement FROM mouvement_stock WHERE offre_id = ? ORDER BY id";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, offreId);
            try (ResultSet rs = ps.executeQuery()) {
                List<MouvementStock> liste = new ArrayList<>();
                while (rs.next()) {
                    MouvementStock m = new MouvementStock();
                    m.setId(rs.getLong("id"));
                    m.setOffreId(rs.getLong("offre_id"));
                    m.setType(TypeMouvement.valueOf(rs.getString("type")));
                    m.setQuantite(rs.getInt("quantite"));
                    Timestamp t = rs.getTimestamp("date_mouvement");
                    m.setDateMouvement(t == null ? null : t.toLocalDateTime());
                    liste.add(m);
                }
                return liste;
            }
        } catch (SQLException e) {
            throw new DaoException("Lecture de l'historique impossible", e);
        }
    }
}
