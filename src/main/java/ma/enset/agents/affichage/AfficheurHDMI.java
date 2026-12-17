package ma.enset.agents.affichage;

public final class AfficheurHDMI implements HDMI {
    @Override
    public void afficher(String etat) {
        System.out.println(etat);
    }
}
