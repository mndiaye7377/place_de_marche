package model;
import java.math.BigDecimal;
import java.time.LocalDateTime;


public class Remboursement {
    private long id;
    private BigDecimal montant;
    private LocalDateTime dateRemboursement;

    public Remboursement(long id, BigDecimal montant, LocalDateTime dateRemboursement){
        this.id = id;
        this.montant = montant;
        this.dateRemboursement = dateRemboursement;
    }

    public long getId(){
        return id;
    }

    public BigDecimal getMontant(){
        return montant;
    }

    public LocalDateTime getDateRemboursement(){
        return dateRemboursement;
    }
}
