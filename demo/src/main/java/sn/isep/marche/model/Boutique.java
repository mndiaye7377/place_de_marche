package sn.isep.marche.model;

import java.math.BigDecimal;

public class Boutique {
    private Long id;
    private String nom;
    private String description;
    private String coordonneesReversement;
    private StatutBoutique statut;
    private BigDecimal tauxCommission;

    public Boutique() {
    }

    public Boutique(Long id, String nom, String description, String coordonneesReversement,
                    StatutBoutique statut, BigDecimal tauxCommission) {
        this.id = id;
        this.nom = nom;
        this.description = description;
        this.coordonneesReversement = coordonneesReversement;
        this.statut = statut;
        this.tauxCommission = tauxCommission;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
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

    public String getCoordonneesReversement() {
        return coordonneesReversement;
    }

    public void setCoordonneesReversement(String coordonneesReversement) {
        this.coordonneesReversement = coordonneesReversement;
    }

    public StatutBoutique getStatut() {
        return statut;
    }

    public void setStatut(StatutBoutique statut) {
        this.statut = statut;
    }

    public BigDecimal getTauxCommission() {
        return tauxCommission;
    }

    public void setTauxCommission(BigDecimal tauxCommission) {
        this.tauxCommission = tauxCommission;
    }
}