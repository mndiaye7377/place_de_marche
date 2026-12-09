package model;

public class Produit {
    private long id;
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

    public void setId(long id){
        this.id = id;
    }

    public String getNom(){
        return nom;
    }

    public void setNom(String nom){
        this.nom = nom;
    }

    public String getDescription(){
        return description;
    }

    public void setDescription(String description){
        this.description = description;
    }

    public String getMarque(){
        return marque;
    }

    public void setMarque(String marque){
        this.marque = marque;
    }
}
