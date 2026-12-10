package util;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/** Ouvre une connexion à la base de données MySQL. */
public final class DBConnection {
    private static final Properties CONFIGURATION = new Properties();

    static {
        try (InputStream fichier = DBConnection.class.getClassLoader()
                .getResourceAsStream("config.properties")) {

            if (fichier != null) {
                CONFIGURATION.load(fichier);
            }
        } catch (IOException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    private DBConnection() {
        // Cette classe contient uniquement des méthodes utilitaires.
    }

    public static Connection getConnection() throws SQLException {
        String url = System.getProperty("db.url", CONFIGURATION.getProperty(
                "db.url", "jdbc:mysql://localhost:3306/marche"));
        String utilisateur = System.getProperty("db.user", CONFIGURATION.getProperty("db.user", "root"));
        String motDePasse = System.getProperty("db.password", CONFIGURATION.getProperty("db.password", ""));

        return DriverManager.getConnection(url, utilisateur, motDePasse);
    }
}
