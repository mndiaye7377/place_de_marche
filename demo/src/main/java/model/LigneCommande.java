package model;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Une ligne d'une commande : quantité, prix et taux de commission conservés. */
public class LigneCommande {
    private long id;
    private int quantite;
    private BigDecimal prixUnitaire;
    private BigDecimal tauxCommission;

    public LigneCommande(long id, int quantite, BigDecimal prixUnitaire,
            BigDecimal tauxCommission) {
        this.id = id;
        this.quantite = quantite;
        this.prixUnitaire = prixUnitaire;
        this.tauxCommission = tauxCommission;
    }

    /** Calcule la commission de cette ligne, en FCFA. */
    public BigDecimal commission() {
        return prixUnitaire.multiply(BigDecimal.valueOf(quantite))
                .multiply(tauxCommission)
                .setScale(2, RoundingMode.HALF_UP);
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public int getQuantite() {
        return quantite;
    }

    public void setQuantite(int quantite) {
        this.quantite = quantite;
    }

    public BigDecimal getPrixUnitaire() {
        return prixUnitaire;
    }

    public void setPrixUnitaire(BigDecimal prixUnitaire) {
        this.prixUnitaire = prixUnitaire;
    }

    public BigDecimal getTauxCommission() {
        return tauxCommission;
    }

    public void setTauxCommission(BigDecimal tauxCommission) {
        this.tauxCommission = tauxCommission;
    }
}
