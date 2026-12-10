package model;

import java.math.BigDecimal;

/** Représente une offre publiée par une boutique. */
public class Offre {
    private long id;
    private long idProduit;
    private long idBoutique;
    private BigDecimal prix;
    private int stockPhysique;
    private int stockReserve;
    private int seuilAlerte;
    private int version;
    private Etat etat;
    private boolean active = true;

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public long getIdProduit() {
        return idProduit;
    }

    public void setIdProduit(long idProduit) {
        this.idProduit = idProduit;
    }

    public long getIdBoutique() {
        return idBoutique;
    }

    public void setIdBoutique(long idBoutique) {
        this.idBoutique = idBoutique;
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

    public int getStockDisponible() {
        return stockPhysique - stockReserve;
    }

    public int getSeuilAlerte() {
        return seuilAlerte;
    }

    public void setSeuilAlerte(int seuilAlerte) {
        this.seuilAlerte = seuilAlerte;
    }

    public int getVersion() {
        return version;
    }

    public void setVersion(int version) {
        this.version = version;
    }

    public Etat getEtat() {
        return etat;
    }

    public void setEtat(Etat etat) {
        this.etat = etat;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
