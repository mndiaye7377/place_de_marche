package sn.isep.marche.model;



import java.math.BigDecimal;

public class ParametrePlateforme {
    private int id;
    private BigDecimal tauxCommissionDefault;

    public ParametrePlateforme() {
    }

    public ParametrePlateforme(int id, BigDecimal tauxCommissionDefault) {
        this.id = id;
        this.tauxCommissionDefault = tauxCommissionDefault;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public BigDecimal getTauxCommissionDefault() {
        return tauxCommissionDefault;
    }

    public void setTauxCommissionDefault(BigDecimal tauxCommissionDefault) {
        this.tauxCommissionDefault = tauxCommissionDefault;
    }
}