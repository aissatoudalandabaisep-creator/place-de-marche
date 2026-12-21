package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

public class ParametreDaoJdbc implements ParametreDao {

    @Override
    public Optional<String> valeur(Connection c, String cle) {
        try (PreparedStatement ps = c.prepareStatement("SELECT valeur FROM parametre WHERE cle = ?")) {
            ps.setString(1, cle);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(rs.getString(1)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DaoException("Lecture du parametre impossible", e);
        }
    }
}
