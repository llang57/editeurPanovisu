package editeurpanovisu;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import javafx.application.Platform;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/** Les bandes sont enregistrées avec le modèle d'interface. Sans affichage, les tests sont ignorés. */
@DisplayName("Modèle d'interface — en-tête et pied de page")
class BandesModeleInterfaceTest {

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
    void allerRetour() {
        var bande = new BandePage(true, 100, false, "<img src=\"a=b\">\n[x];", "a.fr", true);
        var source = new GestionnaireInterfaceController();
        source.setBandeEntete(bande);
        source.setBandePied(new BandePage(true, 40, true, "", "b.fr", false));
        String modele = source.strGetTemplate();
        var cible = new GestionnaireInterfaceController();
        cible.setTemplate(Arrays.asList(modele.split("\n")));
        assertEquals(bande, cible.getBandeEntete());
        assertEquals("b.fr", cible.getBandePied().adresse());
    }

    @Test
    void ancienProjetSansBande() {
        var gi = new GestionnaireInterfaceController();
        gi.setBandeEntete(new BandePage(true, 100, false, "x", "", true));
        gi.setTemplate(List.of("souris=oui"));
        assertEquals(BandePage.ENTETE, gi.getBandeEntete());
        assertEquals(BandePage.PIED, gi.getBandePied());
    }
}
