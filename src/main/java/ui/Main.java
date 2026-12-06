package ui;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import util.ConnectionPool;
import util.MotDePasse;

/** Point d'entree provisoire : verifie la connexion MySQL, le pool et le hachage. */
public class Main {

    public static void main(String[] args) throws Exception {
        ConnectionPool pool = ConnectionPool.getInstance();
        System.out.println("Pool cree : " + pool.getLibres() + "/" + pool.getTaille() + " connexions libres");

        try (Connection c = pool.obtenir();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT valeur FROM parametre WHERE cle = 'commission_defaut'")) {
            if (rs.next()) {
                System.out.println("Commission par defaut en base : " + rs.getString(1));
            }
            System.out.println("Pendant l'emprunt : " + pool.getLibres() + " libres");
        }
        System.out.println("Apres close()     : " + pool.getLibres() + " libres");

        String hash = MotDePasse.hacher("secret123");
        System.out.println("Hash : " + hash);
        System.out.println("Bon mot de passe   : " + MotDePasse.verifier("secret123", hash));
        System.out.println("Mauvais mot de passe : " + MotDePasse.verifier("autre", hash));
    }
}