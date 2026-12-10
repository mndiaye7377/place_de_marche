package util;

import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/** Crée et vérifie les mots de passe sans les enregistrer en clair. */
public final class PasswordUtil {
    private static final int NOMBRE_ITERATIONS = 210000;
    private static final int TAILLE_CLE = 256;
    private static final int TAILLE_SEL = 16;

    private PasswordUtil() {
    }

    /** Résultat du hachage : le mot de passe transformé et son sel. */
    public static class Hash {
        private final String valeur;
        private final String sel;

        public Hash(String valeur, String sel) {
            this.valeur = valeur;
            this.sel = sel;
        }

        public String getValeur() {
            return valeur;
        }

        public String getSel() {
            return sel;
        }
    }

    public static Hash hash(String motDePasse) {
        if (motDePasse == null || motDePasse.length() < 8) {
            throw new IllegalArgumentException(
                    "Le mot de passe doit contenir au moins 8 caractères.");
        }

        byte[] sel = new byte[TAILLE_SEL];
        new SecureRandom().nextBytes(sel);

        String motDePasseHache = calculerHachage(motDePasse, sel);
        String selEncode = Base64.getEncoder().encodeToString(sel);

        return new Hash(motDePasseHache, selEncode);
    }

    public static boolean verify(String motDePasse, String hachageEnregistre, String selEnregistre) {
        if (motDePasse == null || hachageEnregistre == null || selEnregistre == null) {
            return false;
        }

        try {
            byte[] sel = Base64.getDecoder().decode(selEnregistre);
            String hachageCalcule = calculerHachage(motDePasse, sel);

            return MessageDigest.isEqual(
                    hachageCalcule.getBytes(), hachageEnregistre.getBytes());
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private static String calculerHachage(String motDePasse, byte[] sel) {
        try {
            PBEKeySpec specification = new PBEKeySpec(
                    motDePasse.toCharArray(), sel, NOMBRE_ITERATIONS, TAILLE_CLE);

            byte[] resultat = SecretKeyFactory
                    .getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(specification)
                    .getEncoded();

            specification.clearPassword();
            return Base64.getEncoder().encodeToString(resultat);
        } catch (Exception e) {
            throw new IllegalStateException("Impossible de protéger le mot de passe.", e);
        }
    }
}
