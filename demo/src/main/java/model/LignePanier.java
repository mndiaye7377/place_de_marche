package model;

/** Représente une ligne du panier : une offre et sa quantité. */
public class LignePanier {
    private long idPanier;
    private long idOffre;
    private int quantite;

    public LignePanier() {
    }

    public LignePanier(int quantite) {
        this.quantite = quantite;
    }

    public LignePanier(long idPanier, long idOffre, int quantite) {
        this.idPanier = idPanier;
        this.idOffre = idOffre;
        this.quantite = quantite;
    }

    public long getIdPanier() {
        return idPanier;
    }

    public void setIdPanier(long idPanier) {
        this.idPanier = idPanier;
    }

    public long getIdOffre() {
        return idOffre;
    }

    public void setIdOffre(long idOffre) {
        this.idOffre = idOffre;
    }

    public int getQuantite() {
        return quantite;
    }

    public void setQuantite(int quantite) {
        this.quantite = quantite;
    }
}
