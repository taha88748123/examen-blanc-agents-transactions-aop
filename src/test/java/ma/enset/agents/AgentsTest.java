package ma.enset.agents;

import ma.enset.agents.affichage.AdaptateurVGA;
import ma.enset.agents.affichage.AfficheurHDMI;
import ma.enset.agents.affichage.AfficheurVGA;
import ma.enset.agents.agent.Agent;
import ma.enset.agents.aspect.JournalisationAspect;
import ma.enset.agents.conteneur.Container;
import ma.enset.agents.observateur.EvenementTransaction;
import ma.enset.agents.securite.Authentification;
import ma.enset.agents.strategie.HistoryStrategy;
import ma.enset.agents.strategie.ScoringStrategy;
import ma.enset.agents.strategie.StrategieParDefaut;
import ma.enset.agents.transaction.Transaction;
import ma.enset.agents.transaction.TransactionBuilder;
import ma.enset.agents.transaction.TypeTransaction;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static ma.enset.agents.transaction.TypeTransaction.ACHAT;
import static ma.enset.agents.transaction.TypeTransaction.VENTE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AgentsTest {

    private static final LocalDate DATE = LocalDate.of(2026, 11, 20);
    private PrintStream originalOut;
    private ByteArrayOutputStream capture;

    @BeforeEach
    void captureConsole() {
        originalOut = System.out;
        capture = new ByteArrayOutputStream();
        System.setOut(new PrintStream(capture, true, StandardCharsets.UTF_8));
    }

    @AfterEach
    void restoreConsole() {
        System.setOut(originalOut);
        Authentification.deconnecter();
    }

    private String sortie() {
        return capture.toString(StandardCharsets.UTF_8);
    }

    private Transaction tx(String id, double montant, TypeTransaction type) {
        return new TransactionBuilder().id(id).date(DATE).montant(montant).type(type).build();
    }

    private Authentification comptes() {
        Authentification auth = Authentification.creer();
        auth.ajouterCompte("admin", "admin123".toCharArray(), Set.of("ADMIN"));
        auth.ajouterCompte("lecteur", "lecteur123".toCharArray(), Set.of("LECTEUR"));
        return auth;
    }

    // ---------- Transaction / Builder ----------
    @Test
    void builderConstruitUneTransactionValide() {
        Transaction transaction = tx("V-001", 125, VENTE);
        assertEquals("V-001", transaction.getId());
        assertEquals(DATE, transaction.getDate());
        assertEquals(125, transaction.getMontant());
        assertEquals(VENTE, transaction.getType());
        assertTrue(transaction.toString().contains("V-001"));
    }

    @Test
    void builderRefuseLesChampsManquantsOuInvalides() {
        assertThrows(IllegalStateException.class,
                () -> new TransactionBuilder().id("X").date(DATE).type(ACHAT).build());
        assertThrows(IllegalStateException.class, () -> new TransactionBuilder().build());
        assertThrows(IllegalArgumentException.class, () -> tx("X", -1, ACHAT));
        assertThrows(IllegalArgumentException.class, () -> tx("X", Double.NaN, ACHAT));
        assertThrows(IllegalArgumentException.class, () -> tx("", 10, ACHAT));
        assertThrows(IllegalStateException.class, () -> tx("X", 10, null));
    }

    // ---------- Agent / Observer / Strategy ----------
    @Test
    void lobservateurRecoitLevenementAvecNomEtTransaction() {
        Agent source = new Agent("Alice");
        List<EvenementTransaction> evenements = new ArrayList<>();
        source.souscrire(evenements::add);

        Transaction t = tx("V-1", 100, VENTE);
        source.ajouterTransaction(t);

        assertEquals(1, evenements.size());
        assertEquals("Alice", evenements.get(0).nomAgent());
        assertSame(t, evenements.get(0).transaction());
    }

    @Test
    void unAgentNeSouscritPasChezLuiMemeEtPeutSeDesinscrire() {
        Agent agent = new Agent("Alice");
        agent.souscrire(agent);
        agent.ajouterTransaction(tx("V-1", 10, VENTE));
        assertEquals(1, agent.getTransactions().size());

        List<EvenementTransaction> evenements = new ArrayList<>();
        ma.enset.agents.observateur.Observateur obs = evenements::add;
        agent.souscrire(obs);
        agent.desinscrire(obs);
        agent.ajouterTransaction(tx("V-2", 20, VENTE));
        assertTrue(evenements.isEmpty());
    }

    @Test
    void strategiesScoringEtHistoriqueEtChangementDynamique() {
        Agent source = new Agent("Alice");
        Agent abonne = new Agent("Bob");
        source.souscrire(abonne);

        ScoringStrategy scoring = new ScoringStrategy();
        abonne.changerStrategie(scoring);
        source.ajouterTransaction(tx("V-1", 80, VENTE));
        source.ajouterTransaction(tx("A-1", 30, ACHAT));
        assertEquals(50, scoring.getSolde(), 1e-9);

        HistoryStrategy history = new HistoryStrategy();
        abonne.changerStrategie(history);
        Transaction derniere = tx("V-2", 150, VENTE);
        source.ajouterTransaction(derniere);
        assertEquals(List.of(derniere), history.getHistorique());
        assertTrue(abonne.getTransactions().isEmpty());
        assertSame(history, abonne.getStrategie());

        abonne.changerStrategie(new StrategieParDefaut());
        source.ajouterTransaction(tx("V-3", 10, VENTE));
        assertTrue(sortie().contains("Transaction recue de Alice"));
    }

    @Test
    void afficherEtTransactionMax() {
        Agent agent = new Agent("Alice");
        assertNull(agent.transactionMax());
        agent.afficher();
        assertTrue(sortie().contains("Agent : Alice"));

        agent.ajouterTransaction(tx("V-1", 70, VENTE));
        Transaction max = tx("V-2", 150, VENTE);
        agent.ajouterTransaction(max);
        agent.ajouterTransaction(tx("A-1", 40, ACHAT));
        assertSame(max, agent.transactionMax());

        capture.reset();
        agent.afficher();
        assertTrue(sortie().contains("V-1"));
        assertTrue(sortie().contains("V-2"));
    }

    @Test
    void aspectLogEtCacheSurTransactionMax() {
        Logger logger = Logger.getLogger(JournalisationAspect.class.getName());
        List<String> messages = new ArrayList<>();
        Handler handler = new Handler() {
            @Override
            public void publish(LogRecord record) {
                messages.add(record.getMessage());
            }

            @Override
            public void flush() {
            }

            @Override
            public void close() {
            }
        };
        logger.addHandler(handler);
        try {
            Agent agent = new Agent("Max");
            Transaction premiere = tx("V-201", 75, VENTE);
            agent.ajouterTransaction(premiere);

            long logsAvant = logsMax(messages);
            assertSame(premiere, agent.transactionMax());
            assertEquals(logsAvant + 1, logsMax(messages), "Premier appel : calcule et journalise");

            assertSame(premiere, agent.transactionMax());
            assertEquals(logsAvant + 1, logsMax(messages), "Deuxieme appel : servi par le cache");

            Transaction nouvelle = tx("V-202", 180, VENTE);
            agent.ajouterTransaction(nouvelle);
            assertSame(nouvelle, agent.transactionMax());
            assertEquals(logsAvant + 2, logsMax(messages), "Cache invalide apres ajout");

            Agent autre = new Agent("Autre");
            assertNull(autre.transactionMax());
            logsAvant = logsMax(messages);
            assertNull(autre.transactionMax(), "Le resultat vide est aussi mis en cache");
            assertEquals(logsAvant, logsMax(messages));
        } finally {
            logger.removeHandler(handler);
        }
        assertTrue(messages.stream().allMatch(m -> m.matches(".*transactionMax\\(\\).* executee en \\d+\\.\\d{3} ms.*")
                || m.contains("ajouterTransaction")));
    }

    private long logsMax(List<String> messages) {
        return messages.stream().filter(m -> m.contains("transactionMax")).count();
    }

    // ---------- Container / Singleton / Adapter / Securite ----------
    @Test
    void conteneurEstUnSingletonEtGereLesAgents() {
        Authentification auth = comptes();
        auth.executer("admin", "admin123".toCharArray(), () -> {
            Container c = Container.getInstance();
            c.vider();
            assertSame(c, Container.getInstance());

            Agent nord = new Agent("Agence Nord");
            Agent sud = new Agent("Agence Sud");
            c.ajouterAgent(nord);
            c.ajouterAgent(sud);
            assertSame(sud, c.chercherAgent("Agence Sud"));

            c.brancher(new AfficheurHDMI());
            capture.reset();
            c.afficher();
            assertEquals("Agents : [Agence Nord, Agence Sud]\n", sortie().replace("\r\n", "\n"));

            c.supprimerAgent("Agence Nord");
            assertNull(c.chercherAgent("Agence Nord"));

            c.brancher(new AdaptateurVGA(new AfficheurVGA()));
            capture.reset();
            c.afficher();
            assertEquals("[VGA] Agents : [Agence Sud]\n", sortie().replace("\r\n", "\n"));
            c.vider();
        });
    }

    @Test
    void securiteExigeAuthentificationEtRoles() {
        Authentification auth = comptes();
        Container conteneur = Container.getInstance();

        assertThrows(SecurityException.class, conteneur::afficher);
        assertThrows(SecurityException.class, () -> conteneur.ajouterAgent(new Agent("X")));
        assertThrows(SecurityException.class,
                () -> auth.executer("admin", "mauvais".toCharArray(), conteneur::afficher));

        auth.executer("admin", "admin123".toCharArray(), () -> {
            conteneur.vider();
            conteneur.ajouterAgent(new Agent("Agence Centre"));
            conteneur.brancher(new AfficheurHDMI());
        });

        auth.executer("lecteur", "lecteur123".toCharArray(), () -> {
            // LECTEUR peut chercher et afficher
            conteneur.chercherAgent("Agence Centre");
            conteneur.afficher();
            assertThrows(SecurityException.class, () -> conteneur.ajouterAgent(new Agent("X")));
            assertThrows(SecurityException.class, () -> conteneur.supprimerAgent("X"));
            assertThrows(SecurityException.class, () -> conteneur.brancher(new AfficheurHDMI()));
        });

        // Apres le bloc, le contexte de securite est restaure (anonyme)
        assertThrows(SecurityException.class, conteneur::afficher);

        auth.executer("admin", "admin123".toCharArray(), () -> {
            Agent agent = new Agent("Agence Centre");
            conteneur.ajouterAgent(agent);
            assertSame(agent, conteneur.chercherAgent("Agence Centre"));
            conteneur.supprimerAgent("Agence Centre");
            assertNull(conteneur.chercherAgent("Agence Centre"));
            conteneur.vider();
        });

        assertThrows(SecurityException.class, () -> auth.executer("inconnu", "x".toCharArray(), () -> { }));
    }

    @Test
    void rolesAdminEtLecteur() {
        Authentification auth = comptes();
        Container conteneur = Container.getInstance();
        auth.executer("admin", "admin123".toCharArray(), () -> {
            conteneur.vider();
            conteneur.ajouterAgent(new Agent("A1"));
            conteneur.brancher(new AfficheurHDMI());
        });
        auth.executer("lecteur", "lecteur123".toCharArray(), () -> {
            assertSame("A1", conteneur.chercherAgent("A1").getNom());
            conteneur.afficher();
            assertThrows(SecurityException.class, () -> conteneur.ajouterAgent(new Agent("A2")));
            assertThrows(SecurityException.class, () -> conteneur.brancher(new AfficheurHDMI()));
        });
        auth.executer("admin", "admin123".toCharArray(), conteneur::vider);
    }

    @Test
    void adaptateurVgaDelegueVersAfficheurVga() {
        AdaptateurVGA adaptateur = new AdaptateurVGA(new AfficheurVGA());
        adaptateur.afficher("Agents : [Test]");
        assertEquals("[VGA] Agents : [Test]\n", sortie().replace("\r\n", "\n"));
        assertThrows(NullPointerException.class, () -> new AdaptateurVGA(null));
    }

    @Test
    void mainExecuteTousLesScenariosSansErreur() {
        capture.reset();
        Main.main(new String[0]);
        assertTrue(sortie().contains("les quatre scenarios ont reussi"));
    }
}
