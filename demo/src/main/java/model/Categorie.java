package model;

import java.math.BigDecimal;

public class Categorie {
    private long id;
    private String nom;
    private BigDecimal tauxCommission;

    public Categorie(long id, String nom, BigDecimal tauxCommission){
        this.id = id;
        this.nom = nom;
        this.tauxCommission = tauxCommission;
    }

    public long getId(){
        return id;
    }

    public String getNom(){
        return nom;
    }

    public BigDecimal tauxCommission(){
        return tauxCommission;
    }
}

