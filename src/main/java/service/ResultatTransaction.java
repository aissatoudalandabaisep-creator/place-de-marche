package service;

/** Reponse de la passerelle de paiement. */
public record ResultatTransaction(String idTransaction, boolean reussi, String message) { }
