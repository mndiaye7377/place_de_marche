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

        return dao.rechercherOffres(motCle, idCategorie,
                prixMinimum, prixMaximum, etat, marque);
    }

    public List<String> facettes(Utilisateur utilisateur) throws SQLException {
        verifierConnexion(utilisateur);
        return dao.facettesRecherche();
    }

    private void verifierConnexion(Utilisateur utilisateur) {
        if (utilisateur == null || utilisateur.getId() == null) {
            throw new SecurityException("Connectez-vous pour rechercher des offres.");
        }
    }
}
