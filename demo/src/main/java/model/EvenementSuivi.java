package model;

import java.time.LocalDateTime;

public class EvenementSuivi {
    private long id;
    private TypeEvenement typeEvenement;
    private LocalDateTime dateHeure;

    public EvenementSuivi() {
    }

    public EvenementSuivi(long id, TypeEvenement typeEvenement, LocalDateTime dateHeure) {
        this.id = id;
        this.typeEvenement = typeEvenement;
        this.dateHeure = dateHeure;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public TypeEvenement getTypeEvenement() {
        return typeEvenement;
    }

    public void setTypeEvenement(TypeEvenement typeEvenement) {
        this.typeEvenement = typeEvenement;
    }

    public LocalDateTime getDateHeure() {
        return dateHeure;
    }

    public void setDateHeure(LocalDateTime dateHeure) {
        this.dateHeure = dateHeure;
    }
}