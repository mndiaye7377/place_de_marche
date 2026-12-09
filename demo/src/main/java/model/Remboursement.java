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

    public void setId(long id){
        this.id = id;
    }

    public BigDecimal getMontant(){
        return montant;
    }

    public void setMontant(BigDecimal montant){
        this.montant = montant;
    }

    public LocalDateTime getDateRemboursement(){
        return dateRemboursement;
    }

    public void setDateRemboursement(LocalDateTime dateRemboursement){
        this.dateRemboursement = dateRemboursement;
    }
}
