package ma.enset.agents.affichage;

/**
 * Afficheur existant (Adaptee) qui n'implemente pas l'interface standard HDMI.
 */
public final class AfficheurVGA {

    public void afficherVGA(String etat) {
        System.out.println("[VGA] " + etat);
    }
}
