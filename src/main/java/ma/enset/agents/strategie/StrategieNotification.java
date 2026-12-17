package ma.enset.agents.strategie;

import ma.enset.agents.observateur.EvenementTransaction;

/**
 * Patron Strategy : algorithme de traitement d'une notification, interchangeable
 * dynamiquement au niveau d'un agent.
 */
@FunctionalInterface
public interface StrategieNotification {
    void traiter(EvenementTransaction evenement);
}
