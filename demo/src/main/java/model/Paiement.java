package model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Représente un paiement enregistré pour une commande. */
public class Paiement {
    private long id;
    private Commande commande;
    private String idTransaction;
    private BigDecimal montant;
    private LocalDateTime datePaiement;
    private StatutPaiement statut;

    public Paiement() {
    }

    public Paiement(long id, Commande commande, String idTransaction,
            BigDecimal montant, LocalDateTime datePaiement, StatutPaiement statut) {
        this.id = id;
        this.commande = commande;
        this.idTransaction = idTransaction;
        this.montant = montant;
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

    public String getIdTransaction() {
        return idTransaction;
    }

    public void setIdTransaction(String idTransaction) {
        this.idTransaction = idTransaction;
    }

    public BigDecimal getMontant() {
        return montant;
    }

    public void setMontant(BigDecimal montant) {
        this.montant = montant;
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
