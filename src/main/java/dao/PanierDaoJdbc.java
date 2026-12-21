package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import modele.LignePanier;
import modele.Panier;

public class PanierDaoJdbc implements PanierDao {

    @Override
    public Panier trouverOuCreer(Connection c, long clientId) {
        Panier p = new Panier();
        p.setClientId(clientId);
        try {
            try (PreparedStatement ps = c.prepareStatement("SELECT id FROM panier WHERE client_id = ?")) {
                ps.setLong(1, clientId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) p.setId(rs.getLong(1));
                }
            }
            if (p.getId() == null) {
                try (PreparedStatement ps = c.prepareStatement("INSERT INTO panier (client_id) VALUES (?)", Statement.RETURN_GENERATED_KEYS)) {
                    ps.setLong(1, clientId);
                    ps.executeUpdate();
                    try (ResultSet cles = ps.getGeneratedKeys()) {
                        cles.next();
                        p.setId(cles.getLong(1));
                    }
                }
            }
            // une seule requete avec jointure : pas de N+1 pour obtenir les prix
            String sql = "SELECT lp.offre_id, lp.quantite, o.prix FROM ligne_panier lp "
                    + "JOIN offre o ON o.id = lp.offre_id WHERE lp.panier_id = ? ORDER BY lp.offre_id";
            try (PreparedStatement ps = c.prepareStatement(sql)) {
                ps.setLong(1, p.getId());
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        LignePanier l = new LignePanier();
                        l.setOffreId(rs.getLong("offre_id"));
                        l.setQuantite(rs.getInt("quantite"));
                        l.setPrixUnitaire(rs.getBigDecimal("prix"));
                        p.getLignes().add(l);
                    }
                }
            }
            return p;
        } catch (SQLException e) {
            throw new DaoException("Lecture du panier impossible", e);
        }
    }

    @Override
    public void definirQuantite(Connection c, long panierId, long offreId, int quantite) {
        String sql = "INSERT INTO ligne_panier (panier_id, offre_id, quantite) VALUES (?, ?, ?) "
                + "ON DUPLICATE KEY UPDATE quantite = ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, panierId);
            ps.setLong(2, offreId);
            ps.setInt(3, quantite);
            ps.setInt(4, quantite);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DaoException("Mise a jour du panier impossible", e);
        }
    }

    @Override
    public void retirer(Connection c, long panierId, long offreId) {
        try (PreparedStatement ps = c.prepareStatement("DELETE FROM ligne_panier WHERE panier_id = ? AND offre_id = ?")) {
            ps.setLong(1, panierId);
            ps.setLong(2, offreId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DaoException("Retrait du panier impossible", e);
        }
    }

    @Override
    public void vider(Connection c, long panierId) {
        try (PreparedStatement ps = c.prepareStatement("DELETE FROM ligne_panier WHERE panier_id = ?")) {
            ps.setLong(1, panierId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DaoException("Vidage du panier impossible", e);
        }
    }
}
