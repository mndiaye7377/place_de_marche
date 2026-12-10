package model;

/** Représente un produit du catalogue. */
public class Produit {
    private long id;
    private long idCategorie;
    private String nom;
    private String description;
    private String marque;

    public Produit() {
    }

    public Produit(int id, String nom, String description, String marque) {
        this.id = id;
        this.nom = nom;
        this.description = description;
        this.marque = marque;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public long getIdCategorie() {
        return idCategorie;
    }

    public void setIdCategorie(long idCategorie) {
        this.idCategorie = idCategorie;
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

    public String getMarque() {
        return marque;
    }

    public void setMarque(String marque) {
        this.marque = marque;
    }
}
