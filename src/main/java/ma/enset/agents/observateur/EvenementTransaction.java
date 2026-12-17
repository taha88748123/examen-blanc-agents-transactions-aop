package ma.enset.agents.observateur;

import ma.enset.agents.transaction.Transaction;

import java.util.Objects;

/**
 * Evenement transmis aux observateurs : nom de l'agent emetteur et
 * transaction ajoutee.
 */
public record EvenementTransaction(String nomAgent, Transaction transaction) {
    public EvenementTransaction {
        Objects.requireNonNull(nomAgent, "nomAgent");
        Objects.requireNonNull(transaction, "transaction");
    }
}
