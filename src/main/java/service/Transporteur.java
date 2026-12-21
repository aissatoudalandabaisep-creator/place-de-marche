package service;

import java.util.Optional;
import modele.TypeEvenement;

/** Transporteur externe : fournit les numeros de suivi et les evenements de suivi des colis (EF-25, EF-26). */
public interface Transporteur {

    String nom();

    String genererNumeroSuivi();

    /** Prochain evenement de suivi apres le dernier connu, ou vide s'il n'y en a pas (colis livre ou en echec). */
    Optional<TypeEvenement> evenementSuivant(String numeroSuivi, TypeEvenement dernier);
}
