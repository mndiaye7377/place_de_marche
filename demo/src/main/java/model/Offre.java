package model;

import java.math.BigDecimal;

public class Offre {
    private long id;
    private BigDecimal prix;
    private int stockPhysique;
    private int stockReserve;
    private Etat etat;
    private int version;
    private boolean active;
    private int seuilAlerte;

    public int stockDisponible(){
        //on suppose que c'est le stock restant
        return (stockPhysique-stockReserver);
    }

    public void reserver(int q){
        stockReserver+=q;
    }

    public void liberer(int q){
        stockReserve-=q;
    }

    public Offre(long id, BigDecimal prix,int stockPhysique, int stockReserve,Etat etat, int version,boolean active, int seuilAlerte) {

        this.id = id;
        this.prix = prix;
        this.stockPhysique = stockPhysique;
        this.stockReserve = stockReserve;
        this.etat = etat;
        this.version = version;
        this.active = active;
        this.seuilAlerte = seuilAlerte;
    }

    public long getId(){
        return id;
    }

    public BigDecimal getPrix(){
        return prix;
    }

    public int getStockPhysique(){
        return stockPhysique;
    }

    public int getStockReserve(){
        return stockReserve;
    }

    public int getVersion(){
        return version;
    }

    public boolean getActive(){
        return active;
    }

    public int getSeuilleAlerte(){
        return seuilAlerte;
    }

}

