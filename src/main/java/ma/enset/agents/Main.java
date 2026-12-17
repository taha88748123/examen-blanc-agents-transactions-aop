package ma.enset.agents;

import ma.enset.agents.affichage.AdaptateurVGA;
import ma.enset.agents.affichage.AfficheurHDMI;
import ma.enset.agents.affichage.AfficheurVGA;
import ma.enset.agents.agent.Agent;
import ma.enset.agents.aspect.JournalisationAspect;
import ma.enset.agents.conteneur.Container;
import ma.enset.agents.securite.Authentification;
import ma.enset.agents.strategie.HistoryStrategy;
import ma.enset.agents.strategie.ScoringStrategy;
import ma.enset.agents.transaction.Transaction;
import ma.enset.agents.transaction.TransactionBuilder;
import ma.enset.agents.transaction.TypeTransaction;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static ma.enset.agents.transaction.TypeTransaction.ACHAT;
import static ma.enset.agents.transaction.TypeTransaction.VENTE;

/**
 * Demonstration complete : Transaction/Builder, Agent/Observer/Strategy,
 * Container/Singleton/Adapter, puis les aspects @Log, @Cachable et @SecuredBy.
 */
public final class Main {

    private static final LocalDate DATE_EXEMPLE = LocalDate.of(2026, 11, 20);
    private static final String ADMIN = "admin-demo";
    private static final String LECTEUR = "lecteur-demo";
    private static final String SECRET_DEMO = "mot-de-passe-demo";

    private Main() {
    }

    public static void main(String[] args) {
        scenarioTransaction();
        scenarioAgent();
        scenarioConteneur();
        scenarioAspects();
        System.out.println();
        System.out.println("Main : les quatre scenarios ont reussi.");
    }

    private static void scenarioTransaction() {
        titre("01  Transaction et Builder");
        Transaction vente = transaction("V-001", 125, VENTE);
        Transaction achat = transaction("A-001", 40, ACHAT);
        System.out.println("Vente creee : " + vente);
        System.out.println("Achat cree  : " + achat);

        refusAttendu(IllegalStateException.class, "Construction sans montant",
                () -> new TransactionBuilder().id("INCOMPLETE").date(DATE_EXEMPLE).type(ACHAT).build());
        refusAttendu(IllegalArgumentException.class, "Construction avec un montant negatif",
                () -> transaction("INVALIDE", -1, ACHAT));
    }

    private static void scenarioAgent() {
        titre("02  Agent, Observer et Strategy");
        Agent source = new Agent("Alice");
        Agent abonne = new Agent("Bob");
        source.souscrire(abonne);

        source.ajouterTransaction(transaction("V-101", 100, VENTE));

        ScoringStrategy score = new ScoringStrategy();
        abonne.changerStrategie(score);
        source.ajouterTransaction(transaction("V-102", 80, VENTE));
        source.ajouterTransaction(transaction("A-101", 30, ACHAT));
        System.out.println("Bob passe au scoring : 80 - 30 = " + score.getSolde());
        verifier(score.getSolde() == 50, "Solde de Bob : 50");

        HistoryStrategy historique = new HistoryStrategy();
        abonne.changerStrategie(historique);
        Transaction derniere = transaction("V-103", 150, VENTE);
        source.ajouterTransaction(derniere);
        System.out.println("Bob passe a l'historique : " + historique.getHistorique());
        verifier(historique.getHistorique().equals(List.of(derniere)), "La notification est archivee");
        verifier(abonne.getTransactions().isEmpty(), "Bob ne recoit pas la transaction dans son registre propre");

        System.out.println("Registre de l'emetteur :");
        source.afficher();
        Transaction maximum = source.transactionMax();
        System.out.println("Transaction maximale : " + maximum);
        verifier(maximum == derniere, "Maximum attendu : 150");
    }

    private static void scenarioConteneur() {
        titre("03  Conteneur, HDMI et adaptateur VGA");
        authentification().executer(ADMIN, SECRET_DEMO.toCharArray(), () -> {
            Container conteneur = Container.getInstance();
            conteneur.vider();
            Agent nord = new Agent("Agence Nord");
            Agent sud = new Agent("Agence Sud");

            verifier(conteneur == Container.getInstance(), "Les deux acces renvoient le meme conteneur");
            conteneur.ajouterAgent(nord);
            conteneur.ajouterAgent(sud);
            Agent resultat = conteneur.chercherAgent(sud.getNom());
            verifier(resultat == sud, "La recherche retrouve l'agent par son nom");

            conteneur.brancher(new AfficheurHDMI());
            System.out.print("Etat via HDMI : ");
            conteneur.afficher();

            conteneur.supprimerAgent(nord.getNom());
            verifier(conteneur.chercherAgent(nord.getNom()) == null, "L'agent supprime est absent");

            conteneur.brancher(new AdaptateurVGA(new AfficheurVGA()));
            System.out.print("Etat via l'adaptateur VGA : ");
            conteneur.afficher();
            conteneur.vider();
        });
    }

    private static void scenarioAspects() {
        titre("04  Journalisation, cache et securite");
        demontrerJournalisationEtCache();

        Container conteneur = Container.getInstance();
        Authentification auth = authentification();
        refusAttendu(SecurityException.class, "Consultation sans connexion", conteneur::afficher);
        refusAttendu(SecurityException.class, "Connexion avec un mauvais mot de passe",
                () -> auth.executer(ADMIN, "incorrect".toCharArray(), conteneur::afficher));

        auth.executer(LECTEUR, SECRET_DEMO.toCharArray(), () -> {
            conteneur.chercherAgent("Agence Centre");
            System.out.println("LECTEUR peut consulter le conteneur.");
            refusAttendu(SecurityException.class, "Ajout par LECTEUR",
                    () -> conteneur.ajouterAgent(new Agent("Agence Centre")));
        });

        auth.executer(ADMIN, SECRET_DEMO.toCharArray(), () -> {
            conteneur.vider();
            Agent agent = new Agent("Agence Centre");
            conteneur.ajouterAgent(agent);
            verifier(conteneur.chercherAgent(agent.getNom()) == agent, "ADMIN peut ajouter et retrouver l'agent");
            conteneur.supprimerAgent(agent.getNom());
            conteneur.vider();
        });
    }

    private static void demontrerJournalisationEtCache() {
        Logger journal = Logger.getLogger(JournalisationAspect.class.getName());
        boolean relaisActif = journal.getUseParentHandlers();
        journal.setUseParentHandlers(false);
        Handler collecteur = new Handler() {
            @Override
            public void publish(LogRecord entree) {
                if (entree.getMessage() != null && entree.getMessage().contains("transactionMax")) {
                    System.out.println("  @Log : " + entree.getMessage());
                }
            }

            @Override
            public void flush() {
            }

            @Override
            public void close() {
            }
        };
        journal.addHandler(collecteur);
        try {
            Agent agent = new Agent("Max");
            Transaction premiere = transaction("V-201", 75, VENTE);
            agent.ajouterTransaction(premiere);

            Transaction maximum = agent.transactionMax();
            System.out.println("Premier appel : maximum = " + maximum.getMontant());
            verifier(maximum == premiere, "Maximum = 75");

            Transaction suivant = agent.transactionMax();
            System.out.println("Deuxieme appel : maximum = " + suivant.getMontant() + " (servi par le cache)");
            verifier(suivant == premiere, "Meme resultat depuis le cache");

            Transaction nouvelle = transaction("V-202", 180, VENTE);
            agent.ajouterTransaction(nouvelle);
            Transaction actualise = agent.transactionMax();
            System.out.println("Apres ajout : maximum = " + actualise.getMontant());
            verifier(actualise == nouvelle, "Cache invalide et maximum recalcule");
        } finally {
            journal.removeHandler(collecteur);
            journal.setUseParentHandlers(relaisActif);
        }
    }

    private static Authentification authentification() {
        Authentification comptes = Authentification.creer();
        comptes.ajouterCompte(ADMIN, SECRET_DEMO.toCharArray(), Set.of("ADMIN"));
        comptes.ajouterCompte(LECTEUR, SECRET_DEMO.toCharArray(), Set.of("LECTEUR"));
        return comptes;
    }

    private static Transaction transaction(String id, double montant, TypeTransaction type) {
        return new TransactionBuilder().id(id).date(DATE_EXEMPLE).montant(montant).type(type).build();
    }

    private static void titre(String libelle) {
        System.out.println();
        System.out.println("=== " + libelle + " ===");
    }

    private static void verifier(boolean condition, String libelle) {
        if (!condition) {
            throw new IllegalStateException("Echec du scenario : " + libelle);
        }
        System.out.println("OK - " + libelle);
    }

    private static void refusAttendu(Class<? extends RuntimeException> type, String libelle, Runnable action) {
        try {
            action.run();
        } catch (RuntimeException exception) {
            if (!type.isInstance(exception)) {
                throw exception;
            }
            System.out.println("OK - " + libelle + " : " + exception.getMessage());
            return;
        }
        throw new IllegalStateException("Echec du scenario : " + libelle + " aurait du etre refuse");
    }
}
