# Examen Blanc – Design Patterns & AOP : Conteneurs d'Agents et Transactions

> Énoncé : `Examen design pattern et Programmation orientée aspect.pdf`
> (Pr. Mohamed YOUSSFI, ENSET Mohammedia). Inspiré du dépôt `examen-blanc-aop` de charly-zoungrana.

## 1. Diagramme de classes

![Diagramme de classes](docs/diagramme-classes.png)

### Design patterns utilisés

| Exigence | Pattern | Implémentation |
|---|---|---|
| Créer une transaction (id, date, montant, type Vente/Achat) | **Builder** | `Transaction` immuable (constructeur package-private) + `TransactionBuilder` fluide (`id().date().montant().type().build()`). `build()` refuse tout champ manquant ; `Transaction` valide montant fini ≥ 0, id non vide... |
| Un agent notifie les agents souscripteurs à chaque transaction ajoutée | **Observer** | `Agent` (sujet) maintient `Set<Observateur>`, `souscrire(Observateur)`, `ajouterTransaction` notifie avec `EvenementTransaction(nomAgent, transaction)`. `Agent` implémente aussi `Observateur` (`mettreAJour`). |
| Plusieurs stratégies de traitement des notifications, changeables à l'exécution | **Strategy** | `StrategieNotification.traiter(EvenementTransaction)` ; `StrategieParDefaut` (affichage), `ScoringStrategy` (solde : + VENTE, − ACHAT), `HistoryStrategy` (historique des transactions). `Agent.changerStrategie(...)`. Extensible par toute nouvelle implémentation. |
| Conteneur unique (`HashMap<String, Agent>`) avec ajout, suppression, recherche | **Singleton** | `Container.getInstance()` (instance statique unique, constructeur privé) ; `HashMap<String, Agent>` indexé par nom ; `ajouterAgent`, `supprimerAgent`, `chercherAgent`, `afficher`, `vider`. |
| Le conteneur délègue l'affichage à des afficheurs via l'interface HDMI ; les afficheurs VGA doivent aussi être branchables | **Adapter** | `HDMI.afficher(String)` ; `AfficheurHDMI` ; `AfficheurVGA` (ancienne classe, méthode `afficherVGA`) ; `AdaptateurVGA implements HDMI` enveloppe un `AfficheurVGA`. |

### Comportement de `Agent`

- `afficher()` : affiche le nom de l'agent et ses transactions.
- `transactionMax()` : retourne la transaction de montant maximal (ou `null` si aucune),
  annotée `@Cachable` et `@Log`.

## 2. Aspects techniques (AspectJ)

Tissage à la compilation (`aspectj-maven-plugin` 1.15.0, AspectJ 1.9.22.1, Java 17).

| Annotation | Aspect | Comportement |
|---|---|---|
| `@Log` | `JournalisationAspect` (`@Around("execution(@Log * *(..))")`) | Mesure la durée (`System.nanoTime`) et journalise `signature executee en X.XXX ms`, dans un `finally` (même en cas d'exception). |
| `@Cachable` | `CacheTransactionAspect` (`@Around`) | Cache `Optional<Transaction>` par agent (`WeakHashMap`). Le 2ᵉ appel à `transactionMax()` ne réexécute pas la méthode (donc pas de nouvelle trace `@Log`). `ajouterTransaction` invalide l'entrée **avant** l'exécution (pour qu'un observateur notifié voie la nouvelle valeur). Le résultat vide est aussi mis en cache. |
| `@SecuredBy(roles = {...})` | `SecuriteAspect` (`@Before` sur `@annotation(regle)`) | Vérifie que l'utilisateur authentifié possède au moins un rôle requis, sinon lève `SecurityException`. |

### Authentification (`Authentification`)

- Comptes en mémoire : mot de passe salé + **PBKDF2WithHmacSHA256** (120 000 itérations),
  comparaison en temps constant (`MessageDigest.isEqual`), effacement du tableau `char[]`.
- `executer(nom, motDePasse, Runnable)` vérifie les identifiants, place les rôles dans un
  `ThreadLocal`, exécute l'action puis restaure le contexte précédent.
- Droits du conteneur : `ajouterAgent`, `supprimerAgent`, `brancher`, `vider` → `ADMIN` ;
  `chercherAgent`, `afficher` → `ADMIN` ou `LECTEUR`.

## 3. Patterns supplémentaires proposés (question 5)

| Pattern | Apport possible |
|---|---|
| **Command** | Encapsuler ajout/suppression de transaction ou d'agent pour journaliser, annuler (`undo`) ou rejouer les opérations. |
| **Repository** | Abstraire le stockage des agents derrière une interface pour passer d'une `HashMap` à une base de données. |
| **Factory Method** | Créer les afficheurs (HDMI/VGA adapté) à partir d'une configuration ou d'une fabrique centrale. |
| **Memento** | Sauvegarder/restaurer l'état d'un agent (transactions, stratégie) avant une opération risquée. |

## 4. Tests

```bash
mvn test
```

`AgentsTest` (12 tests) couvre : Builder (construction valide, champs manquants, montants
invalides), Observer (événement complet, pas d'auto-souscription, désinscription),
Strategy (scoring 80−30=50, historique, stratégie par défaut, changement dynamique),
`afficher`, `transactionMax`, `@Log`/`@Cachable` (1 calcul journalisé, 2ᵉ appel en cache,
invalidation après ajout, résultat vide mis en cache), Singleton, HDMI/VGA Adapter,
sécurité (anonyme, mauvais mot de passe, LECTEUR vs ADMIN, restauration du contexte),
et l'exécution complète de `Main`.

## 5. Exécution

```bash
mvn compile
java -cp "target/classes;%USERPROFILE%/.m2/repository/org/aspectj/aspectjrt/1.9.22.1/aspectjrt-1.9.22.1.jar" ^
     ma.enset.agents.Main
```

Le `Main` déroule 4 scénarios : Transaction/Builder, Agent/Observer/Strategy,
Conteneur/Singleton/Adapter, puis Journalisation/Cache/Sécurité.
