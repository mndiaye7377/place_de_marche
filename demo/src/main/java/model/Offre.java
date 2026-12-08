package model;

import java.math.BigDecimal;

public class Offre {
    private long id;
    private BigDecimal prix;
    public int stockPhysique;
    private int stockReserve;
    public Etat etat;
    public int version;

    public Offre(){
        
    }

}
