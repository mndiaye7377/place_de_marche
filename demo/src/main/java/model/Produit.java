package model;

public class Produit {
    private int id;
    private String nom;
    private String description;
    private String marque;

    public Produit(int id, String nom, String description, String marque){
        this.id = id;
        this.nom = nom;
        this.description = description;
        this.marque = marque;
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

    public String getMarque(){
        return marque;
    }
}
