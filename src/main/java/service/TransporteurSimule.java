package service;

import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import modele.TypeEvenement;

/** Simule le transporteur : EXPEDIEE -> EN_TRANSIT -> LIVREE, ou ECHEC pour les colis marques en echec. */
public class TransporteurSimule implements Transporteur {

    private final AtomicLong compteur = new AtomicLong(100000);
    private final Set<String> colisEnEchec = ConcurrentHashMap.newKeySet();

    @Override
    public String nom() { return "TransSimule Express"; }

    @Override
    public String genererNumeroSuivi() { return "TS" + compteur.incrementAndGet() + "SN"; }

    /** Pour les tests : ce colis finira en echec de livraison. */
    public void marquerEnEchec(String numeroSuivi) { colisEnEchec.add(numeroSuivi); }

    @Override
    public Optional<TypeEvenement> evenementSuivant(String numeroSuivi, TypeEvenement dernier) {
        switch (dernier) {
            case PREPAREE:   return Optional.of(TypeEvenement.EXPEDIEE);
            case EXPEDIEE:   return Optional.of(TypeEvenement.EN_TRANSIT);
            case EN_TRANSIT: return Optional.of(colisEnEchec.contains(numeroSuivi) ? TypeEvenement.ECHEC : TypeEvenement.LIVREE);
            default:         return Optional.empty();
        }
    }
}
