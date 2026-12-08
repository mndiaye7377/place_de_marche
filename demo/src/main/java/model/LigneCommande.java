package model;

import java.math.BigDecimal;

public class LigneCommande {
    private long id;
    private int quantite;
    private BigDecimal tauxCommission;
    //
    private BigDecimal quantiteBigDecimal = new BigDecimal(quantite);
    private BigDecimal divisor = new BigDecimal(100);
    //
    private BigDecimal prixUnitaire;
    

    public BigDecimal commission(){
        return prixUnitaire.multiply(quantiteBigDecimal).divide(divisor);
    }

    public LigneCommande(long id, int quantite, BigDecimal prixUnitaire, BigDecimal tauxCommission){
        this.id = id;
        this.quantite = quantite;
        this.prixUnitaire = prixUnitaire;
        this.tauxCommission = tauxCommission;
    }

    public long getId(){
        return id;
    }

    public int getQuantite(){
        return quantite;
    }

    public BigDecimal getPrixUnitaire(){
        return prixUnitaire;
    }
}

