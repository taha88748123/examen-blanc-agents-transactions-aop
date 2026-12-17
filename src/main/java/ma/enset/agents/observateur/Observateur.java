package ma.enset.agents.observateur;

/**
 * Observateur (patron Observer) : un agent souscrit chez un autre agent.
 */
@FunctionalInterface
public interface Observateur {
    void mettreAJour(EvenementTransaction evenement);
}
