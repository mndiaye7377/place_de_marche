package service;

import dao.ExpeditionDaoJdbc;
import java.sql.SQLException;
import java.util.List;
import model.Role;
import model.TypeEvenement;
import model.Utilisateur;

/** Gère la préparation, l'expédition et le suivi des colis. */
public class ExpeditionService {
    private final ExpeditionDaoJdbc dao = new ExpeditionDaoJdbc();

    public long creerExpedition(Utilisateur vendeur, long idSousCommande,
            String transporteur, String numeroSuivi) throws SQLException {
        verifierVendeur(vendeur);
        if (transporteur == null || transporteur.isBlank()
                || numeroSuivi == null || numeroSuivi.isBlank()) {
            throw new IllegalArgumentException("Le transporteur et le numéro de suivi sont obligatoires.");
        }
        return dao.creerExpedition(vendeur.getId(), idSousCommande,
                transporteur.trim(), numeroSuivi.trim());
    }

    public void mettreAJourSuivi(Utilisateur vendeur, long idSousCommande,
            TypeEvenement nouvelEtat) throws SQLException {
        verifierVendeur(vendeur);
        dao.ajouterEvenementSuivi(vendeur.getId(), idSousCommande, nouvelEtat);
    }

    public List<String> suiviClient(Utilisateur client, long idCommande) throws SQLException {
        if (client == null || client.getId() == null || client.getRole() != Role.CLIENT) {
            throw new SecurityException("Connectez-vous avec un compte client.");
        }
        return dao.suiviCommande(client.getId(), idCommande);
    }

    private void verifierVendeur(Utilisateur utilisateur) {
        if (utilisateur == null || utilisateur.getId() == null
                || utilisateur.getRole() != Role.VENDEUR) {
            throw new SecurityException("Cette action est réservée aux vendeurs.");
        }
    }
}
