package util;

import java.math.BigDecimal;
import model.LigneCommande;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

class CommissionTest {
    @Test
    void calculeLaCommissionSurLeTotalDeLaLigne() {
        LigneCommande ligne = new LigneCommande(
                1, 2, new BigDecimal("2500.00"), new BigDecimal("0.0800"));

        assertEquals(new BigDecimal("400.00"), ligne.commission());
    }

    @Test
    void arronditLaCommissionADeuxDecimales() {
        LigneCommande ligne = new LigneCommande(
                2, 3, new BigDecimal("10.00"), new BigDecimal("0.1250"));

        assertEquals(new BigDecimal("3.75"), ligne.commission());
    }
}
