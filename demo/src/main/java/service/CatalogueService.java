package service;

import dao.MarketplaceDaoJdbc;
import java.sql.SQLException;
import java.util.List;
import model.Categorie;
import model.Produit;
import model.Role;
import model.Utilisateur;

/** Gère les catégories et les produits du catalogue. */
public class CatalogueService {
    private final MarketplaceDaoJdbc dao = new MarketplaceDaoJdbc();

    public long creerCategorie(Utilisateur administrateur, Categorie categorie)
            throws SQLException {
        verifierAdministrateur(administrateur);

        if (categorie == null || categorie.getNom() == null || categorie.getNom().isBlank()) {
            throw new IllegalArgumentException("Le nom de la catégorie est obligatoire.");
        }

        return dao.categorie(categorie);
    }

    public long creerProduit(Utilisateur administrateur, Produit produit) throws SQLException {
        verifierAdministrateur(administrateur);

        if (produit == null || produit.getNom() == null || produit.getNom().isBlank()
                || produit.getIdCategorie() <= 0) {
            throw new IllegalArgumentException("Le produit ou sa catégorie est invalide.");
        }

        return dao.produit(produit);
    }

    public List<String> categories(Utilisateur utilisateur) throws SQLException {
        verifierUtilisateurConnecte(utilisateur);
        return dao.categoriesEtProduits();
    }

    public List<String> produits(Utilisateur utilisateur) throws SQLException {
        verifierUtilisateurConnecte(utilisateur);
        return dao.produits();
    }

    private void verifierUtilisateurConnecte(Utilisateur utilisateur) {
        if (utilisateur == null || utilisateur.getId() == null) {
            throw new SecurityException("Connectez-vous pour consulter le catalogue.");
        }
    }

    private void verifierAdministrateur(Utilisateur utilisateur) {
        if (utilisateur == null || utilisateur.getRole() != Role.ADMIN) {
            throw new SecurityException("Cette action est réservée à l'administrateur.");
        }
    }
}
