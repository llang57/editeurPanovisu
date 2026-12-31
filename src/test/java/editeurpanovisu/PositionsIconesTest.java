package editeurpanovisu;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import javafx.application.Platform;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Dans un nouveau projet, les boutons de partage et le bouton de masquage occupent le même coin :
 * ils ne doivent ni se recouvrir, ni déborder sur la barre de titre. Un projet enregistré garde
 * ses propres positions.
 */
@DisplayName("Modèle d'interface — positions par défaut des icônes")
class PositionsIconesTest {

    /** Hauteur mesurée dans la visite, avec le titre et la police d'origine. */
    private static final double HAUTEUR_BARRE_TITRE = 43.4;

    private static boolean toolkitPret;

    @BeforeAll
    static void demarreJavaFX() {
        try {
            CountDownLatch demarre = new CountDownLatch(1);
            Platform.startup(demarre::countDown);
            toolkitPret = demarre.await(15, TimeUnit.SECONDS);
        } catch (IllegalStateException dejaDemarre) {
            toolkitPret = true;
        } catch (Throwable indisponible) {
            toolkitPret = false;
        }
    }

    @BeforeEach
    void exigeToolkit() {
        assumeTrue(toolkitPret, "toolkit JavaFX indisponible (environnement sans affichage) — test ignoré");
    }

    @Test
    @DisplayName("les partages sont à côté du bouton de masquage, pas dessous")
    void pasDeRecouvrement() {
        GestionnaireInterfaceController g = new GestionnaireInterfaceController();
        assertEquals(g.getStrPositionMasque(), g.getStrPositionReseauxSociaux());
        assertTrue(g.getdXReseauxSociaux() >= g.getdXMasque() + g.getTailleMasque());
    }

    @Test
    @DisplayName("les icônes commencent sous la barre de titre")
    void sousLaBarreDeTitre() {
        GestionnaireInterfaceController g = new GestionnaireInterfaceController();
        assertTrue(g.getdYMasque() > HAUTEUR_BARRE_TITRE);
        assertTrue(g.getdYReseauxSociaux() > HAUTEUR_BARRE_TITRE);
    }
}
