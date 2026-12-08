package sn.isep.marche.model;


public class Categorie {
    private long id;
    private String nom;
    private String description;
    private Categorie parent;

    public Categorie() {
    }

    public Categorie(long id, String nom, String description, Categorie parent) {
        this.id = id;
        this.nom = nom;
        this.description = description;
        this.parent = parent;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getNom() {
        return nom;
    }

    public void setNom(String nom) {
        this.nom = nom;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Categorie getParent() {
        return parent;
    }

    public void setParent(Categorie parent) {
        this.parent = parent;
    }
}