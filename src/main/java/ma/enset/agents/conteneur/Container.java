package ma.enset.agents.conteneur;

import ma.enset.agents.affichage.HDMI;
import ma.enset.agents.agent.Agent;
import ma.enset.agents.aspect.SecuredBy;

import java.util.HashMap;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Conteneur d'agents :
 * - Singleton (une seule instance dans l'application)
 * - HashMap<String, Agent> indexee par nom
 * - delegue l'affichage a un afficheur HDML (patron Adapter pour le VGA)
 * - methodes protegees par roles via @SecuredBy (aspect de securite)
 */
public final class Container {

    private static final Container INSTANCE = new Container();

    private final HashMap<String, Agent> agents = new HashMap<>();
    private HDMI afficheur;

    private Container() {
    }

    public static Container getInstance() {
        return INSTANCE;
    }

    @SecuredBy(roles = "ADMIN")
    public void ajouterAgent(Agent agent) {
        Objects.requireNonNull(agent, "agent");
        agents.put(agent.getNom(), agent);
    }

    @SecuredBy(roles = "ADMIN")
    public void supprimerAgent(String nom) {
        agents.remove(nom);
    }

    @SecuredBy(roles = {"ADMIN", "LECTEUR"})
    public Agent chercherAgent(String nom) {
        return agents.get(nom);
    }

    @SecuredBy(roles = "ADMIN")
    public void brancher(HDMI afficheur) {
        this.afficheur = Objects.requireNonNull(afficheur, "afficheur");
    }

    @SecuredBy(roles = {"ADMIN", "LECTEUR"})
    public void afficher() {
        if (afficheur != null) {
            String etat = agents.keySet().stream()
                    .sorted()
                    .collect(Collectors.joining(", ", "Agents : [", "]"));
            afficheur.afficher(etat);
        }
    }

    @SecuredBy(roles = "ADMIN")
    public void vider() {
        agents.clear();
        afficheur = null;
    }
}
