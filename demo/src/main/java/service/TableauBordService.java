package service;

import dao.TableauBordDaoJdbc;
import java.sql.SQLException;
import java.util.List;
import model.Role;
import model.Utilisateur;

/** Donne les informations utiles à l'accueil de chaque rôle. */
public class TableauBordService {
    private final TableauBordDaoJdbc dao = new TableauBordDaoJdbc();

    public List<String> vendeur(Utilisateur utilisateur) throws SQLException {
        verifier(utilisateur, Role.VENDEUR);
        return dao.tableauVendeur(utilisateur.getId());
    }

    public List<String> administrateur(Utilisateur utilisateur) throws SQLException {
        verifier(utilisateur, Role.ADMIN);
        return dao.tableauAdministrateur();
    }

    public List<String> etiquette(Utilisateur utilisateur, long idSousCommande)
            throws SQLException {
        verifier(utilisateur, Role.VENDEUR);
        return dao.etiquetteExpedition(utilisateur.getId(), idSousCommande);
    }

    public List<String> releve(Utilisateur utilisateur, java.time.LocalDate debut,
            java.time.LocalDate fin) throws SQLException {
        verifier(utilisateur, Role.VENDEUR);
        if (debut == null || fin == null || fin.isBefore(debut)) {
            throw new IllegalArgumentException("La période choisie est invalide.");
        }
        return dao.releveVendeur(utilisateur.getId(), debut, fin);
    }

    private void verifier(Utilisateur utilisateur, Role role) {
        if (utilisateur == null || utilisateur.getId() == null || utilisateur.getRole() != role) {
            throw new SecurityException("Cette action n'est pas autorisée pour ce compte.");
        }
    }
}
