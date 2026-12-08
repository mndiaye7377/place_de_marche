package model;

import java.math.BigDecimal;

public class Boutique {
    private long id;
    private String nom;
    private String description;
    private String coordonneesReversement;
    private StatutBoutique statut;
    private BigDecimal tauxCommission;

    public Boutique(long id,String nom,String description,String coordonneesReversement,StatutBoutique statut, BigDecimal tauxCommission ){
        this.id = id;
        this.nom = nom;
        this.description = description;
        this.coordonneesReversement = coordonneesReversement;
        this.statut = statut;
        this.tauxCommission = tauxCommission;
    }

    public long getId(){
        return id;
    }

    public String getNom(){
        return nom;
    }

    public String getDescription(){
        return description;
    }

    public String getCoordonneesReversement(){
        return coordonneesReversement;
    }

    public StatutBoutique getStatut(){
        return statut;
    }

    public BigDecimal getTauxCommission(){
        return tauxCommission;
    }
}
