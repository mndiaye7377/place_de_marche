package model;

import java.time.LocalDate;

public class Avis {
    private long id;
    private int note;
    private String commentaire;
    private LocalDate dateAvis;

    public Avis(long id, int note, String commentaire, LocalDate dateAvis){
        this.id = id;
        this.note = note;
        this.commentaire = commentaire;
        this.dateAvis = dateAvis;
    }
    
    
}
