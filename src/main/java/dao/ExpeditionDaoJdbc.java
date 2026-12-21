package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import modele.EvenementSuivi;
import modele.Expedition;
import modele.TypeEvenement;

public class ExpeditionDaoJdbc implements ExpeditionDao {

    @Override
    public long creer(Connection c, Expedition e) {
        try {
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO expedition (sous_commande_id, transporteur, numero_suivi) VALUES (?, ?, ?)",
                    Statement.RETURN_GENERATED_KEYS)) {
                ps.setLong(1, e.getSousCommandeId());
                ps.setString(2, e.getTransporteur());
                ps.setString(3, e.getNumeroSuivi());
                ps.executeUpdate();
                try (ResultSet cles = ps.getGeneratedKeys()) {
                    cles.next();
                    e.setId(cles.getLong(1));
                }
            }
            for (EvenementSuivi ev : e.getEvenements()) {
                ev.setExpeditionId(e.getId());
                ajouterEvenement(c, ev);
            }
            return e.getId();
        } catch (SQLException ex) {
            throw new DaoException("Creation de l'expedition impossible", ex);
        }
    }

    @Override
    public Optional<Expedition> trouverParSousCommande(Connection c, long sousCommandeId) {
        try {
            Expedition e = null;
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT id, sous_commande_id, transporteur, numero_suivi FROM expedition WHERE sous_commande_id = ?")) {
                ps.setLong(1, sousCommandeId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) e = mapper(rs);
                }
            }
            if (e == null) return Optional.empty();
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT id, expedition_id, type, date_evenement, commentaire FROM evenement_suivi "
                            + "WHERE expedition_id = ? ORDER BY date_evenement, id")) {
                ps.setLong(1, e.getId());
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        EvenementSuivi ev = new EvenementSuivi();
                        ev.setId(rs.getLong("id"));
                        ev.setExpeditionId(rs.getLong("expedition_id"));
                        ev.setType(TypeEvenement.valueOf(rs.getString("type")));
                        ev.setDateEvenement(rs.getTimestamp("date_evenement").toLocalDateTime());
                        ev.setCommentaire(rs.getString("commentaire"));
                        e.getEvenements().add(ev);
                    }
                }
            }
            return Optional.of(e);
        } catch (SQLException ex) {
            throw new DaoException("Lecture de l'expedition impossible", ex);
        }
    }

    @Override
    public void ajouterEvenement(Connection c, EvenementSuivi ev) {
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO evenement_suivi (expedition_id, type, date_evenement, commentaire) VALUES (?, ?, ?, ?)")) {
            ps.setLong(1, ev.getExpeditionId());
            ps.setString(2, ev.getType().name());
            ps.setTimestamp(3, Timestamp.valueOf(ev.getDateEvenement()));
            ps.setString(4, ev.getCommentaire());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DaoException("Enregistrement de l'evenement impossible", e);
        }
    }

    @Override
    public List<Expedition> listerEnCours(Connection c) {
        String sql = "SELECT e.id, e.sous_commande_id, e.transporteur, e.numero_suivi FROM expedition e "
                + "JOIN sous_commande sc ON sc.id = e.sous_commande_id WHERE sc.statut = 'EXPEDIEE' ORDER BY e.id";
        try (PreparedStatement ps = c.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            List<Expedition> liste = new ArrayList<>();
            while (rs.next()) liste.add(mapper(rs));
            return liste;
        } catch (SQLException e) {
            throw new DaoException("Lecture des expeditions impossible", e);
        }
    }

    private Expedition mapper(ResultSet rs) throws SQLException {
        Expedition e = new Expedition();
        e.setId(rs.getLong("id"));
        e.setSousCommandeId(rs.getLong("sous_commande_id"));
        e.setTransporteur(rs.getString("transporteur"));
        e.setNumeroSuivi(rs.getString("numero_suivi"));
        return e;
    }
}
