package service;

import dao.MarketplaceDaoJdbc;
import java.sql.SQLException;
import java.util.List;
import model.Boutique;
import model.Role;
import model.StatutBoutique;
import model.Utilisateur;

/** Gère les demandes et les statuts des boutiques. */
public class BoutiqueService {
    private final MarketplaceDaoJdbc dao = new MarketplaceDaoJdbc();

    public long demanderOuverture(Utilisateur utilisateur, Boutique boutique) throws SQLException {
        if (utilisateur == null || utilisateur.getId() == null
                || utilisateur.getRole() == Role.ADMIN) {
            throw new IllegalArgumentException("Connectez-vous avec un compte client ou vendeur.");
        }

        if (boutique == null || boutique.getNom() == null || boutique.getNom().isBlank()) {
            throw new IllegalArgumentException("Le nom de la boutique est obligatoire.");
        }

        return dao.creer(utilisateur.getId(), boutique);
    }

    public void validerOuSuspendre(Utilisateur administrateur, long idBoutique,
                                   StatutBoutique nouveauStatut) throws SQLException {
        verifierAdministrateur(administrateur);

        if (nouveauStatut != StatutBoutique.VALIDEE
                && nouveauStatut != StatutBoutique.SUSPENDUE
                && nouveauStatut != StatutBoutique.FERMEE) {
            throw new IllegalArgumentException("Ce statut ne peut pas être appliqué.");
        }

        dao.statut(idBoutique, nouveauStatut);
    }

    public List<String> boutiquesEnAttente(Utilisateur administrateur) throws SQLException {
        verifierAdministrateur(administrateur);
        return dao.boutiquesEnAttente();
    }

    private void verifierAdministrateur(Utilisateur utilisateur) {
        if (utilisateur == null || utilisateur.getRole() != Role.ADMIN) {
            throw new SecurityException("Cette action est réservée à l'administrateur.");
        }
    }
}
