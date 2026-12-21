package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import modele.Commande;
import modele.LigneCommande;
import modele.Releve;
import modele.SousCommande;
import modele.StatutCommande;
import modele.StatutSousCommande;

public class CommandeDaoJdbc implements CommandeDao {

    private static final String COLONNES_CMD = "id, client_id, adresse_livraison_id, statut, total, date_creation";
    private static final String COLONNES_LIGNE =
            "lc.id, lc.sous_commande_id, lc.offre_id, lc.quantite, lc.prix_unitaire, lc.taux_commission, lc.commission, lc.net_vendeur";

    @Override
    public long creer(Connection c, Commande cmd) {
        try {
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO commande (client_id, adresse_livraison_id, statut, total, date_creation) VALUES (?, ?, ?, ?, ?)",
                    Statement.RETURN_GENERATED_KEYS)) {
                ps.setLong(1, cmd.getClientId());
                ps.setLong(2, cmd.getAdresseLivraisonId());
                ps.setString(3, cmd.getStatut().name());
                ps.setBigDecimal(4, cmd.getTotal());
                ps.setTimestamp(5, Timestamp.valueOf(cmd.getDateCreation()));
                ps.executeUpdate();
                try (ResultSet cles = ps.getGeneratedKeys()) {
                    cles.next();
                    cmd.setId(cles.getLong(1));
                }
            }
            for (SousCommande sc : cmd.getSousCommandes()) {
                sc.setCommandeId(cmd.getId());
                try (PreparedStatement ps = c.prepareStatement(
                        "INSERT INTO sous_commande (commande_id, boutique_id, statut, sous_total) VALUES (?, ?, ?, ?)",
                        Statement.RETURN_GENERATED_KEYS)) {
                    ps.setLong(1, cmd.getId());
                    ps.setLong(2, sc.getBoutiqueId());
                    ps.setString(3, sc.getStatut().name());
                    ps.setBigDecimal(4, sc.getSousTotal());
                    ps.executeUpdate();
                    try (ResultSet cles = ps.getGeneratedKeys()) {
                        cles.next();
                        sc.setId(cles.getLong(1));
                    }
                }
                // ecritures groupees des lignes de la sous-commande
                try (PreparedStatement ps = c.prepareStatement(
                        "INSERT INTO ligne_commande (sous_commande_id, offre_id, quantite, prix_unitaire, taux_commission, commission, net_vendeur) "
                                + "VALUES (?, ?, ?, ?, ?, ?, ?)")) {
                    for (LigneCommande l : sc.getLignes()) {
                        l.setSousCommandeId(sc.getId());
                        ps.setLong(1, sc.getId());
                        ps.setLong(2, l.getOffreId());
                        ps.setInt(3, l.getQuantite());
                        ps.setBigDecimal(4, l.getPrixUnitaire());
                        ps.setBigDecimal(5, l.getTauxCommission());
                        ps.setBigDecimal(6, l.getCommission());
                        ps.setBigDecimal(7, l.getNetVendeur());
                        ps.addBatch();
                    }
                    ps.executeBatch();
                }
            }
            return cmd.getId();
        } catch (SQLException e) {
            throw new DaoException("Creation de la commande impossible", e);
        }
    }

    @Override
    public Optional<Commande> trouverParId(Connection c, long id) {
        return charger(c, id, false);
    }

    @Override
    public Optional<Commande> trouverParIdPourMiseAJour(Connection c, long id) {
        return charger(c, id, true);
    }

    @Override
    public Optional<Commande> trouverParSousCommande(Connection c, long sousCommandeId) {
        return trouverViaIdCommande(c, "SELECT commande_id FROM sous_commande WHERE id = ?", sousCommandeId);
    }

    @Override
    public Optional<Commande> trouverParLigne(Connection c, long ligneCommandeId) {
        return trouverViaIdCommande(c, "SELECT sc.commande_id FROM ligne_commande lc "
                + "JOIN sous_commande sc ON sc.id = lc.sous_commande_id WHERE lc.id = ?", ligneCommandeId);
    }

    private Optional<Commande> trouverViaIdCommande(Connection c, String sql, long param) {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, param);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? trouverParId(c, rs.getLong(1)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DaoException("Lecture de la commande impossible", e);
        }
    }

    @Override
    public void changerStatutSousCommande(Connection c, long sousCommandeId, StatutSousCommande statut) {
        try (PreparedStatement ps = c.prepareStatement("UPDATE sous_commande SET statut = ? WHERE id = ?")) {
            ps.setString(1, statut.name());
            ps.setLong(2, sousCommandeId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DaoException("Changement de statut impossible", e);
        }
    }

    @Override
    public Releve releve(Connection c, Long boutiqueId, LocalDateTime debut, LocalDateTime finExclue) {
        String sql = "SELECT COUNT(DISTINCT sc.id), COALESCE(SUM(lc.prix_unitaire * lc.quantite), 0), "
                + "COALESCE(SUM(lc.commission), 0), COALESCE(SUM(lc.net_vendeur), 0) "
                + "FROM sous_commande sc JOIN commande cmd ON cmd.id = sc.commande_id "
                + "JOIN ligne_commande lc ON lc.sous_commande_id = sc.id "
                + "WHERE sc.statut IN ('PAYEE', 'EN_PREPARATION', 'EXPEDIEE', 'LIVREE') "
                + "AND cmd.date_creation >= ? AND cmd.date_creation < ?"
                + (boutiqueId == null ? "" : " AND sc.boutique_id = ?");
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setTimestamp(1, Timestamp.valueOf(debut));
            ps.setTimestamp(2, Timestamp.valueOf(finExclue));
            if (boutiqueId != null) ps.setLong(3, boutiqueId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return new Releve(rs.getInt(1), rs.getBigDecimal(2), rs.getBigDecimal(3), rs.getBigDecimal(4));
            }
        } catch (SQLException e) {
            throw new DaoException("Calcul du releve impossible", e);
        }
    }

    private Optional<Commande> charger(Connection c, long id, boolean verrou) {
        try {
            Commande cmd = null;
            try (PreparedStatement ps = c.prepareStatement("SELECT " + COLONNES_CMD + " FROM commande WHERE id = ?"
                    + (verrou ? " FOR UPDATE" : ""))) {
                ps.setLong(1, id);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) cmd = mapperCommande(rs);
                }
            }
            if (cmd == null) return Optional.empty();
            Map<Long, SousCommande> parId = new HashMap<>();
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT id, commande_id, boutique_id, statut, sous_total FROM sous_commande WHERE commande_id = ? ORDER BY id")) {
                ps.setLong(1, id);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        SousCommande sc = mapperSousCommande(rs);
                        cmd.getSousCommandes().add(sc);
                        parId.put(sc.getId(), sc);
                    }
                }
            }
            // une requete avec jointure pour toutes les lignes de la commande
            try (PreparedStatement ps = c.prepareStatement("SELECT " + COLONNES_LIGNE
                    + " FROM ligne_commande lc JOIN sous_commande sc ON sc.id = lc.sous_commande_id WHERE sc.commande_id = ? ORDER BY lc.id")) {
                ps.setLong(1, id);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        LigneCommande l = mapperLigne(rs);
                        parId.get(l.getSousCommandeId()).getLignes().add(l);
                    }
                }
            }
            return Optional.of(cmd);
        } catch (SQLException e) {
            throw new DaoException("Lecture de la commande impossible", e);
        }
    }

    @Override
    public List<Commande> listerParClient(Connection c, long clientId, int limite, int decalage) {
        String sql = "SELECT " + COLONNES_CMD + " FROM commande WHERE client_id = ? ORDER BY date_creation DESC, id DESC LIMIT ? OFFSET ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, clientId);
            ps.setInt(2, limite);
            ps.setInt(3, decalage);
            try (ResultSet rs = ps.executeQuery()) {
                List<Commande> liste = new ArrayList<>();
                while (rs.next()) liste.add(mapperCommande(rs));
                return liste;
            }
        } catch (SQLException e) {
            throw new DaoException("Lecture de l'historique impossible", e);
        }
    }

    @Override
    public List<SousCommande> listerSousCommandesParBoutique(Connection c, long boutiqueId, int limite, int decalage) {
        String sql = "SELECT id, commande_id, boutique_id, statut, sous_total FROM sous_commande "
                + "WHERE boutique_id = ? ORDER BY id DESC LIMIT ? OFFSET ?";
        try {
            List<SousCommande> liste = new ArrayList<>();
            Map<Long, SousCommande> parId = new HashMap<>();
            try (PreparedStatement ps = c.prepareStatement(sql)) {
                ps.setLong(1, boutiqueId);
                ps.setInt(2, limite);
                ps.setInt(3, decalage);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        SousCommande sc = mapperSousCommande(rs);
                        liste.add(sc);
                        parId.put(sc.getId(), sc);
                    }
                }
            }
            if (liste.isEmpty()) return liste;
            StringBuilder marques = new StringBuilder();
            for (int i = 0; i < liste.size(); i++) marques.append(i == 0 ? "?" : ", ?");
            try (PreparedStatement ps = c.prepareStatement("SELECT " + COLONNES_LIGNE
                    + " FROM ligne_commande lc WHERE lc.sous_commande_id IN (" + marques + ") ORDER BY lc.id")) {
                for (int i = 0; i < liste.size(); i++) ps.setLong(i + 1, liste.get(i).getId());
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        LigneCommande l = mapperLigne(rs);
                        parId.get(l.getSousCommandeId()).getLignes().add(l);
                    }
                }
            }
            return liste;
        } catch (SQLException e) {
            throw new DaoException("Lecture des sous-commandes impossible", e);
        }
    }

    @Override
    public List<Long> listerExpirees(Connection c, LocalDateTime avant) {
        String sql = "SELECT id FROM commande WHERE statut = 'EN_ATTENTE_PAIEMENT' AND date_creation < ? ORDER BY id";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setTimestamp(1, Timestamp.valueOf(avant));
            try (ResultSet rs = ps.executeQuery()) {
                List<Long> ids = new ArrayList<>();
                while (rs.next()) ids.add(rs.getLong(1));
                return ids;
            }
        } catch (SQLException e) {
            throw new DaoException("Recherche des commandes expirees impossible", e);
        }
    }

    @Override
    public void changerStatut(Connection c, long commandeId, StatutCommande statut) {
        try (PreparedStatement ps = c.prepareStatement("UPDATE commande SET statut = ? WHERE id = ?")) {
            ps.setString(1, statut.name());
            ps.setLong(2, commandeId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DaoException("Changement de statut impossible", e);
        }
    }

    @Override
    public void changerStatutSousCommandes(Connection c, long commandeId, StatutSousCommande statut) {
        try (PreparedStatement ps = c.prepareStatement("UPDATE sous_commande SET statut = ? WHERE commande_id = ?")) {
            ps.setString(1, statut.name());
            ps.setLong(2, commandeId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DaoException("Changement de statut impossible", e);
        }
    }

    private Commande mapperCommande(ResultSet rs) throws SQLException {
        Commande cmd = new Commande();
        cmd.setId(rs.getLong("id"));
        cmd.setClientId(rs.getLong("client_id"));
        cmd.setAdresseLivraisonId(rs.getLong("adresse_livraison_id"));
        cmd.setStatut(StatutCommande.valueOf(rs.getString("statut")));
        cmd.setTotal(rs.getBigDecimal("total"));
        cmd.setDateCreation(rs.getTimestamp("date_creation").toLocalDateTime());
        return cmd;
    }

    private SousCommande mapperSousCommande(ResultSet rs) throws SQLException {
        SousCommande sc = new SousCommande();
        sc.setId(rs.getLong("id"));
        sc.setCommandeId(rs.getLong("commande_id"));
        sc.setBoutiqueId(rs.getLong("boutique_id"));
        sc.setStatut(StatutSousCommande.valueOf(rs.getString("statut")));
        sc.setSousTotal(rs.getBigDecimal("sous_total"));
        return sc;
    }

    private LigneCommande mapperLigne(ResultSet rs) throws SQLException {
        LigneCommande l = new LigneCommande();
        l.setId(rs.getLong("id"));
        l.setSousCommandeId(rs.getLong("sous_commande_id"));
        l.setOffreId(rs.getLong("offre_id"));
        l.setQuantite(rs.getInt("quantite"));
        l.setPrixUnitaire(rs.getBigDecimal("prix_unitaire"));
        l.setTauxCommission(rs.getBigDecimal("taux_commission"));
        l.setCommission(rs.getBigDecimal("commission"));
        l.setNetVendeur(rs.getBigDecimal("net_vendeur"));
        return l;
    }
}
