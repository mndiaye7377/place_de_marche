package model;

import java.time.LocalDateTime;

public class EvenementSuivi {
    private long id;
    private TypeEvenement typeEvenement;
    private LocalDateTime dateHeure;

    public EvenementSuivi(long id, TypeEvenement typeEvenement, LocalDateTime dateHeure){
        this.id = id;
        this.typeEvenement = typeEvenement;
        this.dateHeure = dateHeure;
    }
}
