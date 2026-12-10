package service;

import dao.MarketplaceDaoJdbc;
import java.sql.SQLException;
import java.util.Locale;
import model.Role;
import model.Utilisateur;
import util.PasswordUtil;

/** Gère l'inscription et la connexion des utilisateurs. */
public class AuthService {
    private final MarketplaceDaoJdbc dao = new MarketplaceDaoJdbc();

    public Utilisateur inscrire(String nom, String email, String motDePasse, String telephone)
            throws SQLException {
        if (nom == null || nom.isBlank()) {
            throw new IllegalArgumentException("Le nom est obligatoire.");
        }

        if (email == null || !email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            throw new IllegalArgumentException("L'adresse e-mail est invalide.");
        }

        String emailNormalise = email.trim().toLowerCase(Locale.ROOT);
        if (dao.parEmail(emailNormalise) != null) {
            throw new IllegalArgumentException("Cette adresse e-mail est déjà utilisée.");
        }

        PasswordUtil.Hash resultat = PasswordUtil.hash(motDePasse);
        Utilisateur utilisateur = new Utilisateur(
                null,
                nom.trim(),
                emailNormalise,
                resultat.getValeur(),
                resultat.getSel(),
                telephone,
                Role.CLIENT
        );

        utilisateur.setId(dao.creer(utilisateur));
        return utilisateur;
    }

    public Utilisateur connecter(String email, String motDePasse) throws SQLException {
        if (email == null || email.isBlank() || motDePasse == null) {
            throw new IllegalArgumentException("Saisissez votre e-mail et votre mot de passe.");
        }

        String emailNormalise = email.trim().toLowerCase(Locale.ROOT);
        Utilisateur utilisateur = dao.parEmail(emailNormalise);

        if (utilisateur == null || !PasswordUtil.verify(
                motDePasse,
                utilisateur.getMotDePasseHash(),
                utilisateur.getSel())) {
            throw new IllegalArgumentException("Identifiants incorrects.");
        }

        return utilisateur;
    }
}
