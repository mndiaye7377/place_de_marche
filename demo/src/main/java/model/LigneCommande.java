package model;

import java.math.BigDecimal;

public class LigneCommande {
    private long id;
    private int quantite;
    private BigDecimal prixUnitaire;

    public LigneCommande(long id, int quantite,BigDecimal prixUnitaire){
        this.id = id;
        this.quantite = quantite;
        this.prixUnitaire = prixUnitaire;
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

