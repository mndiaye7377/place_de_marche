package service;

import dao.RechercheDaoJdbc;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;
import model.Utilisateur;

/** Permet de rechercher les offres avec plusieurs filtres simples. */
public class RechercheService {
    private final RechercheDaoJdbc dao = new RechercheDaoJdbc();

    public List<String> rechercher(Utilisateur utilisateur, String motCle,
            Long idCategorie, BigDecimal prixMinimum, BigDecimal prixMaximum,
            String etat, String marque) throws SQLException {
        verifierConnexion(utilisateur);
        verifierFiltres(prixMinimum, prixMaximum);
        return dao.rechercherOffres(motCle, idCategorie,
                prixMinimum, prixMaximum, etat, marque);
    }

    /** Recherche publique : le visiteur peut consulter les offres sans compte. */
    public List<String> rechercherVisiteur(String motCle, Long idCategorie,
            BigDecimal prixMinimum, BigDecimal prixMaximum,
            String etat, String marque) throws SQLException {
        return rechercherVisiteur(motCle, idCategorie, prixMinimum, prixMaximum,
                etat, marque, 0, 50);
    }

    /** Recherche à page SQL : la taille maximale est de 50 résultats. */
    public List<String> rechercherVisiteur(String motCle, Long idCategorie,
            BigDecimal prixMinimum, BigDecimal prixMaximum, String etat,
            String marque, int page, int taillePage) throws SQLException {
        verifierFiltres(prixMinimum, prixMaximum);
        return dao.rechercherOffres(motCle, idCategorie, prixMinimum,
                prixMaximum, etat, marque, page, taillePage);
    }

    public int compterOffresVisiteur(String motCle, Long idCategorie,
            BigDecimal prixMinimum, BigDecimal prixMaximum,
            String etat, String marque) throws SQLException {
        verifierFiltres(prixMinimum, prixMaximum);
        return dao.compterOffres(motCle, idCategorie, prixMinimum,
                prixMaximum, etat, marque);
    }

    /** Navigation par identifiant pour les catalogues volumineux. */
    public List<String> rechercherVisiteurApresId(long dernierId, int taillePage)
            throws SQLException {
        return dao.rechercherOffresApresId(dernierId, taillePage);
    }

    /** Les filtres du catalogue sont aussi visibles sans compte. */
    public List<String> facettesVisiteur() throws SQLException {
        return dao.facettesRecherche();
    }

    public List<String> facettes(Utilisateur utilisateur) throws SQLException {
        verifierConnexion(utilisateur);
        return dao.facettesRecherche();
    }

    private void verifierFiltres(BigDecimal prixMinimum, BigDecimal prixMaximum) {
        if (prixMinimum != null && prixMinimum.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Le prix minimum ne peut pas être négatif.");
        }
        if (prixMaximum != null && prixMaximum.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Le prix maximum ne peut pas être négatif.");
        }
        if (prixMinimum != null && prixMaximum != null
                && prixMinimum.compareTo(prixMaximum) > 0) {
            throw new IllegalArgumentException("Le prix minimum dépasse le prix maximum.");
        }
    }

    private void verifierConnexion(Utilisateur utilisateur) {
        if (utilisateur == null || utilisateur.getId() == null) {
            throw new SecurityException("Connectez-vous pour rechercher des offres.");
        }
    }
}
