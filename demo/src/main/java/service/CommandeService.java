package service;

import dao.CommandeDaoJdbc;
import dao.PaiementDaoJdbc;
import java.sql.SQLException;
import java.util.List;
import model.Role;
import model.Utilisateur;

/** Gère le passage du panier à la commande et son annulation. */
public class CommandeService {
    private final CommandeDaoJdbc dao = new CommandeDaoJdbc();

    public long creerCommande(Utilisateur client, long idAdresse) throws SQLException {
        verifierClient(client);
        dao.expirerCommandes();
        return dao.creerCommande(client.getId(), idAdresse);
    }

    public void annuler(Utilisateur client, long idCommande) throws SQLException {
        verifierClient(client);
        dao.expirerCommandes();
        String statut = dao.statutCommande(client.getId(), idCommande);
        if ("EN_ATTENTE".equals(statut)) {
            dao.annulerCommande(client.getId(), idCommande);
        } else if ("PAYEE".equals(statut) || "EN_PREPARATION".equals(statut)) {
            new PaiementDaoJdbc().rembourserCommande(client.getId(), idCommande);
        } else {
            throw new SQLException("Cette commande ne peut plus être annulée.");
        }
    }

    public long ajouterAdresse(Utilisateur client, String rue, String ville)
            throws SQLException {
        verifierClient(client);
        return dao.creerAdresse(client.getId(), rue, ville);
    }

    public List<String> mesAdresses(Utilisateur client) throws SQLException {
        verifierClient(client);
        return dao.adressesClient(client.getId());
    }

    public List<String> mesCommandes(Utilisateur client) throws SQLException {
        verifierClient(client);
        dao.expirerCommandes();
        return dao.commandesClient(client.getId());
    }

    public List<String> commandesDeMaBoutique(Utilisateur vendeur) throws SQLException {
        verifierVendeur(vendeur);
        return dao.commandesVendeur(vendeur.getId());
    }

    public List<String> detailsCommande(Utilisateur client, long idCommande) throws SQLException {
        verifierClient(client);
        return dao.detailsCommandeClient(client.getId(), idCommande);
    }

    public List<String> detailsSousCommande(Utilisateur vendeur, long idSousCommande)
            throws SQLException {
        verifierVendeur(vendeur);
        return dao.detailsSousCommandeVendeur(vendeur.getId(), idSousCommande);
    }

    /** À appeler régulièrement pour annuler les commandes non payées après 15 minutes. */
    public int expirerCommandes() throws SQLException {
        return dao.expirerCommandes();
    }

    private void verifierClient(Utilisateur utilisateur) {
        if (utilisateur == null || utilisateur.getId() == null
                || utilisateur.getRole() != Role.CLIENT) {
            throw new SecurityException("Cette action est réservée aux clients.");
        }
    }

    private void verifierVendeur(Utilisateur utilisateur) {
        if (utilisateur == null || utilisateur.getId() == null
                || utilisateur.getRole() != Role.VENDEUR) {
            throw new SecurityException("Cette action est réservée aux vendeurs.");
        }
    }
}
