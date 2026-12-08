package model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class MouvementStock {
    private long id;
    private TypeMouvement typeMouvement;
    private LocalDateTime dateMouvement;

    public MouvementStock(long id, TypeMouvement typeMouvement, LocalDateTime dateMouvement){
        this.id = id;
        this.typeMouvement = typeMouvement;
        this.dateMouvement = dateMouvement;
    }
}
