package service;

import dao.AvisDaoJdbc;
import java.sql.SQLException;
import java.util.List;
import model.Role;
import model.Utilisateur;

/** Permet aux clients de noter les articles qu'ils ont reçus. */
public class AvisService {
    private final AvisDaoJdbc dao = new AvisDaoJdbc();

    public long deposer(Utilisateur client, long idLigne, int note, String commentaire)
            throws SQLException {
        verifierClient(client);
        return dao.deposerAvis(client.getId(), idLigne, note, commentaire);
    }

    public List<String> mesArticlesACommenter(Utilisateur client) throws SQLException {
        verifierClient(client);
        return dao.lignesACommenter(client.getId());
    }

    public List<String> voirAvis(Utilisateur utilisateur, long idProduit) throws SQLException {
        if (utilisateur == null || utilisateur.getId() == null) {
            throw new SecurityException("Connectez-vous pour consulter les avis.");
        }
        return dao.avisProduit(idProduit);
    }

    private void verifierClient(Utilisateur utilisateur) {
        if (utilisateur == null || utilisateur.getId() == null
                || utilisateur.getRole() != Role.CLIENT) {
            throw new SecurityException("Cette action est réservée aux clients.");
        }
    }
}
