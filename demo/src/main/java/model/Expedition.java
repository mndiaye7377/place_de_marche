package model;

public class Expedition {
    private long id;
    private String transporteur;
    private String numeroSuivi;

    public Expedition(long id, String transporteur, String numeroSuivi){
        this.id = id;
        this.transporteur = transporteur;
        this.numeroSuivi = numeroSuivi;
    }

    public long getId(){
        return id;
    }

    public String getTransporteur(){
        return transporteur;
    }

    public String getNumeroSuivi(){
        return numeroSuivi;
    }
}
