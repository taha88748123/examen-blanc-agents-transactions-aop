package ma.enset.agents.affichage;

import java.util.Objects;

/**
 * Patron Adapter : permet de brancher un afficheur VGA sur le port HDMI
 * du conteneur.
 */
public final class AdaptateurVGA implements HDMI {

    private final AfficheurVGA afficheur;

    public AdaptateurVGA(AfficheurVGA afficheur) {
        this.afficheur = Objects.requireNonNull(afficheur, "afficheur");
    }

    @Override
    public void afficher(String etat) {
        afficheur.afficherVGA(etat);
    }
}
