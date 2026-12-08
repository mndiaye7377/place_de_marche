
package sn.isep.marche.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class Commande {
    private long id;
    private Utilisateur client;
    private Adresse adresseLivraison;
    private LocalDateTime dateCreation;
    private BigDecimal montantTotal;
    private StatutCommande statut;
    private List<SousCommande> sousCommandes = new ArrayList<>();

    public Commande() {
    }

    public Commande(long id, Utilisateur client, Adresse adresseLivraison, LocalDateTime dateCreation,
                    BigDecimal montantTotal, StatutCommande statut, List<SousCommande> sousCommandes) {
        this.id = id;
        this.client = client;
        this.adresseLivraison = adresseLivraison;
        this.dateCreation = dateCreation;
        this.montantTotal = montantTotal;
        this.statut = statut;
        this.sousCommandes = sousCommandes;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public Utilisateur getClient() {
        return client;
    }

    public void setClient(Utilisateur client) {
        this.client = client;
    }

    public Adresse getAdresseLivraison() {
        return adresseLivraison;
    }

    public void setAdresseLivraison(Adresse adresseLivraison) {
        this.adresseLivraison = adresseLivraison;
    }

    public LocalDateTime getDateCreation() {
        return dateCreation;
    }

    public void setDateCreation(LocalDateTime dateCreation) {
        this.dateCreation = dateCreation;
    }

    public BigDecimal getMontantTotal() {
        return montantTotal;
    }

    public void setMontantTotal(BigDecimal montantTotal) {
        this.montantTotal = montantTotal;
    }

    public StatutCommande getStatut() {
        return statut;
    }

    public void setStatut(StatutCommande statut) {
        this.statut = statut;
    }

    public List<SousCommande> getSousCommandes() {
        return sousCommandes;
    }

    public void setSousCommandes(List<SousCommande> sousCommandes) {
        this.sousCommandes = sousCommandes;
    }
}