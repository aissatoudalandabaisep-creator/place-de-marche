package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.Optional;
import modele.Paiement;
import modele.StatutPaiement;

public class PaiementDaoJdbc implements PaiementDao {

    private static final String COLONNES = "id, commande_id, id_transaction, montant, statut, date_paiement";

    @Override
    public long creer(Connection c, Paiement p) {
        String sql = "INSERT INTO paiement (commande_id, id_transaction, montant, statut) VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, p.getCommandeId());
            ps.setString(2, p.getIdTransaction());
            ps.setBigDecimal(3, p.getMontant());
            ps.setString(4, p.getStatut().name());
            ps.executeUpdate();
            try (ResultSet cles = ps.getGeneratedKeys()) {
                cles.next();
                p.setId(cles.getLong(1));
                return p.getId();
            }
        } catch (SQLException e) {
            throw new DaoException("Enregistrement du paiement impossible", e);
        }
    }

    @Override
    public Optional<Paiement> trouverParTransaction(Connection c, String idTransaction) {
        return un(c, "SELECT " + COLONNES + " FROM paiement WHERE id_transaction = ?", idTransaction);
    }

    @Override
    public Optional<Paiement> trouverReussiParCommande(Connection c, long commandeId) {
        return un(c, "SELECT " + COLONNES + " FROM paiement WHERE commande_id = ? AND statut = 'REUSSI' ORDER BY id DESC LIMIT 1", commandeId);
    }

    @Override
    public void changerStatut(Connection c, long id, StatutPaiement statut) {
        try (PreparedStatement ps = c.prepareStatement("UPDATE paiement SET statut = ? WHERE id = ?")) {
            ps.setString(1, statut.name());
            ps.setLong(2, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DaoException("Changement de statut du paiement impossible", e);
        }
    }

    private Optional<Paiement> un(Connection c, String sql, Object param) {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setObject(1, param);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return Optional.empty();
                Paiement p = new Paiement();
                p.setId(rs.getLong("id"));
                p.setCommandeId(rs.getLong("commande_id"));
                p.setIdTransaction(rs.getString("id_transaction"));
                p.setMontant(rs.getBigDecimal("montant"));
                p.setStatut(StatutPaiement.valueOf(rs.getString("statut")));
                Timestamp t = rs.getTimestamp("date_paiement");
                p.setDatePaiement(t == null ? null : t.toLocalDateTime());
                return Optional.of(p);
            }
        } catch (SQLException e) {
            throw new DaoException("Lecture du paiement impossible", e);
        }
    }
}
