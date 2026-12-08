package sn.isep.marche.model;



import java.math.BigDecimal;
import java.time.LocalDateTime;

public class Paiement {
    private long id;
    private Commande commande;
    private BigDecimal montant;
    private String methode;
    private LocalDateTime datePaiement;
    private StatutPaiement statut;

    public Paiement() {
    }

    public Paiement(long id, Commande commande, BigDecimal montant, String methode,
                    LocalDateTime datePaiement, StatutPaiement statut) {
        this.id = id;
        this.commande = commande;
        this.montant = montant;
        this.methode = methode;
        this.datePaiement = datePaiement;
        this.statut = statut;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public Commande getCommande() {
        return commande;
    }

    public void setCommande(Commande commande) {
        this.commande = commande;
    }

    public BigDecimal getMontant() {
        return montant;
    }

    public void setMontant(BigDecimal montant) {
        this.montant = montant;
    }

    public String getMethode() {
        return methode;
    }

    public void setMethode(String methode) {
        this.methode = methode;
    }

    public LocalDateTime getDatePaiement() {
        return datePaiement;
    }

    public void setDatePaiement(LocalDateTime datePaiement) {
        this.datePaiement = datePaiement;
    }

    public StatutPaiement getStatut() {
        return statut;
    }

    public void setStatut(StatutPaiement statut) {
        this.statut = statut;
    }
}