package ma.enset.agents.strategie;

import ma.enset.agents.observateur.EvenementTransaction;
import ma.enset.agents.transaction.Transaction;

import java.util.ArrayList;
import java.util.List;

/**
 * Conserve l'historique des transactions recues dans les notifications.
 */
public final class HistoryStrategy implements StrategieNotification {

    private final List<Transaction> historique = new ArrayList<>();

    @Override
    public void traiter(EvenementTransaction evenement) {
        historique.add(evenement.transaction());
    }

    public List<Transaction> getHistorique() {
        return List.copyOf(historique);
    }
}
