package model;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class LigneCommande {
    private long id;
    private int quantite;
    private BigDecimal tauxCommission;
    //
    private BigDecimal quantiteBigDecimal;
    private BigDecimal divisor = new BigDecimal(100);
    //
    private BigDecimal prixUnitaire;

    public BigDecimal commission() {
        return prixUnitaire.multiply(quantiteBigDecimal).divide(divisor, 2, RoundingMode.HALF_UP);
    }

    public LigneCommande(long id, int quantite, BigDecimal prixUnitaire, BigDecimal tauxCommission) {
        this.id = id;
        this.quantite = quantite;
        this.prixUnitaire = prixUnitaire;
        this.tauxCommission = tauxCommission;
        this.quantiteBigDecimal = new BigDecimal(quantite);
    }

    public long getId() {
        return id;
    }

    public void setId(long id){
        this.id = id;
    }

    public int getQuantite() {
        return quantite;
    }

    public void setQuantite(int quantite){
        this.quantite = quantite;
    }

    public BigDecimal getPrixUnitaire() {
        return prixUnitaire;
    }

    public void setPrixUnitaire(BigDecimal prixUnitaire){
        this.prixUnitaire = prixUnitaire;
    }

    public BigDecimal getTauxCommission() {
        return tauxCommission;
    }

    public void setTauxCommission(BigDecimal tauxCommission){
        this.tauxCommission = tauxCommission;
    }
}