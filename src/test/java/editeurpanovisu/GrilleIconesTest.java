package editeurpanovisu;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import javafx.application.Platform;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/** Sans affichage, le test est ignoré plutôt qu'en échec (même motif que SuppressionImageTest). */
@DisplayName("Grille d'icônes")
class GrilleIconesTest {

    @BeforeAll
    static void demarreJavaFX() {
        boolean pret;
        try {
            CountDownLatch demarre = new CountDownLatch(1);
            Platform.startup(demarre::countDown);
            pret = demarre.await(15, TimeUnit.SECONDS);
        } catch (IllegalStateException dejaDemarre) {
            pret = true;
        } catch (Throwable indisponible) {
            pret = false;
        }
        assumeTrue(pret, "toolkit JavaFX indisponible — test ignoré");
    }

    @Test
    @DisplayName("placement en lignes, sans doublon, clic transmis")
    void ajouteEtChoisit() {
        List<String> choisies = new ArrayList<>();
        GrilleIcones grille = new GrilleIcones(2, 50, 30, choisies::add);
        for (String nom : List.of("a.png", "b.png", "a.png", "c.png")) {
            grille.ajoute(nom, Path.of("theme/hotspots/hotspot.png").toAbsolutePath());
        }
        assertEquals(Set.of("a.png", "b.png", "c.png"), grille.getNoms());
        assertEquals(3, grille.getChildren().size());
        assertEquals(5, grille.getChildren().get(2).getLayoutX());
        assertEquals(55, grille.getChildren().get(2).getLayoutY());
        assertEquals(110, grille.getPrefHeight());
        grille.getChildren().get(1).getOnMouseClicked().handle(null);
        assertEquals(List.of("b.png"), choisies);
    }
}
