package sn.isep.marche.model;



import java.math.BigDecimal;

public class SousCommande {
    private long id;
    private Commande commande;
    private Boutique boutique;
    private BigDecimal sousTotal;
    private StatutSousCommande statut;

    public SousCommande() {
    }

    public SousCommande(long id, Commande commande, Boutique boutique, BigDecimal sousTotal, StatutSousCommande statut) {
        this.id = id;
        this.commande = commande;
        this.boutique = boutique;
        this.sousTotal = sousTotal;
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

    public Boutique getBoutique() {
        return boutique;
    }

    public void setBoutique(Boutique boutique) {
        this.boutique = boutique;
    }

    public BigDecimal getSousTotal() {
        return sousTotal;
    }

    public void setSousTotal(BigDecimal sousTotal) {
        this.sousTotal = sousTotal;
    }

    public StatutSousCommande getStatut() {
        return statut;
    }

    public void setStatut(StatutSousCommande statut) {
        this.statut = statut;
    }
}