package model;

public class AttributProduit {
    private long id;
    private String nom;
    private String valeur;
    
    public AttributProduit(long id, String nom, String valeur){
        this.id = id;
        this.nom = nom;
        this.valeur = valeur;
    }

    public long getId(){
        return id;
    }

    public String getNom(){
        return nom;
    }

    public String getValeur(){
        return valeur;
    }
}
