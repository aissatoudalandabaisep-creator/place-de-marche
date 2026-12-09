package dao;

import java.sql.Connection;
import java.util.List;
import modele.MouvementStock;

public interface MouvementStockDao {
    void enregistrer(Connection c, MouvementStock mouvement);
    List<MouvementStock> listerParOffre(Connection c, long offreId);
}
