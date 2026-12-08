package model;

import java.time.LocalDateTime;

public class MouvementStock {
    private long id;
    private TypeMouvement typeMouvement;
    private LocalDateTime dateMouvement;

    public MouvementStock() {
    }

    public MouvementStock(long id, TypeMouvement typeMouvement, LocalDateTime dateMouvement) {
        this.id = id;
        this.typeMouvement = typeMouvement;
        this.dateMouvement = dateMouvement;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public TypeMouvement getTypeMouvement() {
        return typeMouvement;
    }

    public void setTypeMouvement(TypeMouvement typeMouvement) {
        this.typeMouvement = typeMouvement;
    }

    public LocalDateTime getDateMouvement() {
        return dateMouvement;
    }

    public void setDateMouvement(LocalDateTime dateMouvement) {
        this.dateMouvement = dateMouvement;
    }
}