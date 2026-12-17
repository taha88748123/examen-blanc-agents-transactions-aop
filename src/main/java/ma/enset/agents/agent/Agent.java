package ma.enset.agents.agent;

import ma.enset.agents.aspect.Cachable;
import ma.enset.agents.aspect.Log;
import ma.enset.agents.observateur.EvenementTransaction;
import ma.enset.agents.observateur.Observateur;
import ma.enset.agents.strategie.StrategieNotification;
import ma.enset.agents.strategie.StrategieParDefaut;
import ma.enset.agents.transaction.Transaction;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Agent : sujet observable (les autres agents souscrivent chez lui) et
 * observateur lui-meme (il traite les notifications avec une strategie).
 */
public final class Agent implements Observateur {

    private final String nom;
    private final List<Transaction> transactions = new ArrayList<>();
    private final Set<Observateur> observateurs = new LinkedHashSet<>();
    private StrategieNotification strategie = new StrategieParDefaut();

    public Agent(String nom) {
        if (nom == null || nom.isBlank()) {
            throw new IllegalArgumentException("Le nom de l'agent est obligatoire");
        }
        this.nom = nom;
    }

    public String getNom() {
        return nom;
    }

    public List<Transaction> getTransactions() {
        return List.copyOf(transactions);
    }

    public StrategieNotification getStrategie() {
        return strategie;
    }

    /** Un autre agent souscrit pour etre notifie des nouvelles transactions. */
    public void souscrire(Observateur observateur) {
        Objects.requireNonNull(observateur, "observateur");
        if (observateur != this) {
            observateurs.add(observateur);
        }
    }

    public void desinscrire(Observateur observateur) {
        observateurs.remove(observateur);
    }

    @Log
    public void ajouterTransaction(Transaction transaction) {
        transactions.add(Objects.requireNonNull(transaction, "transaction"));
        notifierObservateurs(new EvenementTransaction(nom, transaction));
    }

    private void notifierObservateurs(EvenementTransaction evenement) {
        for (Observateur observateur : List.copyOf(observateurs)) {
            observateur.mettreAJour(evenement);
        }
    }

    @Override
    public void mettreAJour(EvenementTransaction evenement) {
        strategie.traiter(evenement);
    }

    public void changerStrategie(StrategieNotification strategie) {
        this.strategie = Objects.requireNonNull(strategie, "strategie");
    }

    @Log
    public void afficher() {
        System.out.println("Agent : " + nom);
        for (Transaction transaction : transactions) {
            System.out.println("  " + transaction);
        }
    }

    /**
     * Retourne la transaction de montant maximal (ou null si aucune).
     * Resultat mis en cache par l'aspect @Cachable, journalise par @Log.
     */
    @Cachable
    @Log
    public Transaction transactionMax() {
        return transactions.stream()
                .max(Comparator.comparingDouble(Transaction::getMontant))
                .orElse(null);
    }
}
