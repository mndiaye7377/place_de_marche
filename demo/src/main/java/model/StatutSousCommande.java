package model;

/** États possibles d'une commande liée à une boutique. */
public enum StatutSousCommande {
    EN_ATTENTE,
    PAYEE,
    EN_PREPARATION,
    EXPEDIEE,
    LIVREE,
    ANNULEE,
    EXPIREE,
    REMBOURSEE
}
