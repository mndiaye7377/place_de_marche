package service;

import dao.MarketplaceDaoJdbc;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;
import model.Offre;
import model.Role;
import model.Utilisateur;

/** Gère les offres publiées par un vendeur. */
public class OffreService {
    private final MarketplaceDaoJdbc dao = new MarketplaceDaoJdbc();

    public long publier(Utilisateur vendeur, Offre offre) throws SQLException {
        verifierVendeur(vendeur);

        if (offre == null || offre.getPrix() == null
                || offre.getPrix().compareTo(BigDecimal.ZERO) <= 0
                || offre.getStockPhysique() < 0
                || offre.getSeuilAlerte() < 0
                || offre.getIdProduit() <= 0
                || offre.getIdBoutique() <= 0
                || offre.getEtat() == null) {
            throw new IllegalArgumentException("Les informations de l'offre sont invalides.");
        }

        return dao.creer(offre, vendeur.getId());
    }

    public void ajusterStock(Utilisateur vendeur, long idOffre, int nouveauStock)
            throws SQLException {
        verifierVendeur(vendeur);

        if (nouveauStock < 0) {
            throw new IllegalArgumentException("Le stock ne peut pas être négatif.");
        }

        dao.ajusterStock(idOffre, vendeur.getId(), nouveauStock);
    }

    public List<String> mesOffres(Utilisateur vendeur) throws SQLException {
        verifierVendeur(vendeur);
        return dao.offresVendeur(vendeur.getId());
    }

    public void activer(Utilisateur vendeur, long idOffre, boolean active)
            throws SQLException {
        verifierVendeur(vendeur);
        dao.activerOffre(idOffre, vendeur.getId(), active);
    }

    public long maBoutique(Utilisateur vendeur) throws SQLException {
        verifierVendeur(vendeur);
        return dao.boutiqueDuVendeur(vendeur.getId());
    }

    private void verifierVendeur(Utilisateur utilisateur) {
        if (utilisateur == null || utilisateur.getId() == null
                || utilisateur.getRole() != Role.VENDEUR) {
            throw new SecurityException("Un compte vendeur validé est nécessaire.");
        }
    }
}
