package util;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PasswordUtilTest {
    @Test
    void unMotDePassePeutEtreVerifie() {
        PasswordUtil.Hash premier = PasswordUtil.hash("MotDePasse123!");
        PasswordUtil.Hash deuxieme = PasswordUtil.hash("MotDePasse123!");

        assertNotEquals(premier.getSel(), deuxieme.getSel());
        assertTrue(PasswordUtil.verify(
                "MotDePasse123!", premier.getValeur(), premier.getSel()));
        assertFalse(PasswordUtil.verify(
                "autre-mot-de-passe", premier.getValeur(), premier.getSel()));
    }

    @Test
    void refuseUnMotDePasseTropCourt() {
        assertThrows(IllegalArgumentException.class,
                () -> PasswordUtil.hash("court"));
    }
}
