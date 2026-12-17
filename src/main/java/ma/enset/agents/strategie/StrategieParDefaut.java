package ma.enset.agents.strategie;

import ma.enset.agents.observateur.EvenementTransaction;

public final class StrategieParDefaut implements StrategieNotification {
    @Override
    public void traiter(EvenementTransaction evenement) {
        System.out.println("Transaction recue de " + evenement.nomAgent()
                + " : " + evenement.transaction());
    }
}
