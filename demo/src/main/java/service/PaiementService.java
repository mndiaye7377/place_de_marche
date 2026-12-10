package service;

import dao.PaiementDaoJdbc;
import dao.CommandeDaoJdbc;
import java.sql.SQLException;
import model.Role;
import model.Utilisateur;

/** Simule un paiement et permet un remboursement complet avant expédition. */
public class PaiementService {
    private final PaiementDaoJdbc dao = new PaiementDaoJdbc();
    private final CommandeDaoJdbc commandes = new CommandeDaoJdbc();

    public void payer(Utilisateur client, long idCommande, boolean paiementAccepte)
            throws SQLException {
        verifierClient(client);
        commandes.expirerCommandes();
        dao.simulerPaiement(client.getId(), idCommande, paiementAccepte);
    }

    public void payer(Utilisateur client, long idCommande, boolean paiementAccepte,
            String idTransaction) throws SQLException {
        verifierClient(client);
        commandes.expirerCommandes();
        dao.simulerPaiement(client.getId(), idCommande, paiementAccepte, idTransaction);
    }

    public long rembourser(Utilisateur client, long idCommande) throws SQLException {
        verifierClient(client);
        return dao.rembourserCommande(client.getId(), idCommande);
    }

    private void verifierClient(Utilisateur utilisateur) {
        if (utilisateur == null || utilisateur.getId() == null
                || utilisateur.getRole() != Role.CLIENT) {
            throw new SecurityException("Cette action est réservée aux clients.");
        }
    }
}
