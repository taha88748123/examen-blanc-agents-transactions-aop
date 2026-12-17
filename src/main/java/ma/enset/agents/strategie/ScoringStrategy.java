package ma.enset.agents.strategie;

import ma.enset.agents.observateur.EvenementTransaction;
import ma.enset.agents.transaction.Transaction;

/**
 * Calcule un solde : ajoute le montant d'une VENTE, retranche celui d'un ACHAT.
 */
public final class ScoringStrategy implements StrategieNotification {

    private double solde;

    @Override
    public void traiter(EvenementTransaction evenement) {
        Transaction transaction = evenement.transaction();
        switch (transaction.getType()) {
            case VENTE -> solde += transaction.getMontant();
            case ACHAT -> solde -= transaction.getMontant();
        }
    }

    public double getSolde() {
        return solde;
    }
}
