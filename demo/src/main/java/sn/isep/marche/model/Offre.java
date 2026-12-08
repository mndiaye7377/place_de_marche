package sn.isep.marche.model;



import java.math.BigDecimal;

public class Offre {
    private long id;
    private BigDecimal prix;
    public int stockPhysique;
    private int stockReserve;
    public Etat etat;
    public int version;

    public Offre() {
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public BigDecimal getPrix() {
        return prix;
    }

    public void setPrix(BigDecimal prix) {
        this.prix = prix;
    }

    public int getStockPhysique() {
        return stockPhysique;
    }

    public void setStockPhysique(int stockPhysique) {
        this.stockPhysique = stockPhysique;
    }

    public int getStockReserve() {
        return stockReserve;
    }

    public void setStockReserve(int stockReserve) {
        this.stockReserve = stockReserve;
    }

    public int getStockphysique() {
        return stockPhysique;
    }

    public void setStockphysique(int stockPhysique) {
        this.stockPhysique = stockPhysique;
    }

    public Etat getEtat() {
        return etat;
    }

    public void setEtat(Etat etat) {
        this.etat = etat;
    }

    public int getVersion() {
        return version;
    }

    public void setVersion(int version) {
        this.version = version;
    }
}