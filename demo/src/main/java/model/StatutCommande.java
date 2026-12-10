package model;

/** États possibles d'une commande. */
public enum StatutCommande {
    EN_ATTENTE,
    PAYEE,
    EN_PREPARATION,
    EXPEDIEE,
    LIVREE,
    ANNULEE,
    EXPIREE,
    REMBOURSEE
}
