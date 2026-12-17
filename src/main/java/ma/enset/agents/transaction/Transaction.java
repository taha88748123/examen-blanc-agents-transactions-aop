package ma.enset.agents.transaction;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Transaction immuable construite obligatoirement via TransactionBuilder
 * (patron Builder). Le constructeur est package-private.
 */
public final class Transaction {

    private final String id;
    private final LocalDate date;
    private final double montant;
    private final TypeTransaction type;

    Transaction(String id, LocalDate date, double montant, TypeTransaction type) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("L'identifiant est obligatoire");
        }
        if (date == null) {
            throw new IllegalArgumentException("La date est obligatoire");
        }
        if (type == null) {
            throw new IllegalArgumentException("Le type est obligatoire");
        }
        if (!Double.isFinite(montant) || montant < 0) {
            throw new IllegalArgumentException("Le montant doit etre fini et positif ou nul");
        }
        this.id = id;
        this.date = date;
        this.montant = montant;
        this.type = type;
    }

    public String getId() {
        return id;
    }

    public LocalDate getDate() {
        return date;
    }

    public double getMontant() {
        return montant;
    }

    public TypeTransaction getType() {
        return type;
    }

    @Override
    public String toString() {
        return String.format("%s | %s | %s | %s", id, date, type, montant);
    }
}
