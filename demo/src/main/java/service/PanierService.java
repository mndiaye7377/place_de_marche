package service;

import dao.MarketplaceDaoJdbc;
import java.sql.SQLException;
import java.util.List;
import model.Role;
import model.Utilisateur;

/** Gère le panier du client. */
public class PanierService {
    private final MarketplaceDaoJdbc dao = new MarketplaceDaoJdbc();

    public void ajouter(Utilisateur client, long idOffre, int quantite) throws SQLException {
        if (quantite < 1) {
            throw new IllegalArgumentException("La quantité doit être supérieure à zéro.");
        }

        dao.ajouter(obtenirPanier(client), idOffre, quantite);
    }

    public void modifier(Utilisateur client, long idOffre, int quantite) throws SQLException {
        if (quantite < 0) {
            throw new IllegalArgumentException("La quantité ne peut pas être négative.");
        }

        dao.modifier(obtenirPanier(client), idOffre, quantite);
    }

    public void retirer(Utilisateur client, long idOffre) throws SQLException {
        dao.retirer(obtenirPanier(client), idOffre);
    }

    public List<String> offresDisponibles(Utilisateur client) throws SQLException {
        verifierClientConnecte(client);
        return dao.offresDisponibles();
    }

    public List<String> consulter(Utilisateur client) throws SQLException {
        verifierClientConnecte(client);
        return dao.contenuPanier(client.getId());
    }

    private long obtenirPanier(Utilisateur client) throws SQLException {
        verifierClientConnecte(client);
        return dao.panier(client.getId());
    }

    private void verifierClientConnecte(Utilisateur client) {
        if (client == null || client.getId() == null || client.getRole() != Role.CLIENT) {
            throw new SecurityException("Connectez-vous avec un compte client.");
        }
    }
}
