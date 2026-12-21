package dao;

import java.sql.Connection;
import java.util.Optional;
import modele.Paiement;
import modele.StatutPaiement;

public interface PaiementDao {
    long creer(Connection c, Paiement p);
    /** RG-10 : un identifiant de transaction n'est enregistre qu'une fois (colonne UNIQUE). */
    Optional<Paiement> trouverParTransaction(Connection c, String idTransaction);
    Optional<Paiement> trouverReussiParCommande(Connection c, long commandeId);
    void changerStatut(Connection c, long id, StatutPaiement statut);
}
