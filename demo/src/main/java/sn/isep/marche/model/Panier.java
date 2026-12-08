package sn.isep.marche.model;



import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class Panier {
    private long id;
    private Utilisateur utilisateur;
    private List<Offre> offres = new ArrayList<>();
    private BigDecimal montantTotal = BigDecimal.ZERO;

    public Panier() {
    }

    public Panier(long id, Utilisateur utilisateur, List<Offre> offres, BigDecimal montantTotal) {
        this.id = id;
        this.utilisateur = utilisateur;
        this.offres = offres;
        this.montantTotal = montantTotal;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public Utilisateur getUtilisateur() {
        return utilisateur;
    }

    public void setUtilisateur(Utilisateur utilisateur) {
        this.utilisateur = utilisateur;
    }

    public List<Offre> getOffres() {
        return offres;
    }

    public void setOffres(List<Offre> offres) {
        this.offres = offres;
    }

    public BigDecimal getMontantTotal() {
        return montantTotal;
    }

    public void setMontantTotal(BigDecimal montantTotal) {
        this.montantTotal = montantTotal;
    }
}
