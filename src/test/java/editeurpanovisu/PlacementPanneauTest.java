package editeurpanovisu;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Le panneau de choix du panoramique (800 x 778) doit rester entièrement visible. */
@DisplayName("Placement d'un panneau dans la zone visible")
class PlacementPanneauTest {

    private static final double LARGEUR = 800;
    private static final double HAUTEUR = 778;

    @Test
    @DisplayName("zone assez grande : taille normale, centré")
    void centreSansReduire() {
        assertEquals(new PlacementPanneau(300, 61, 1), PlacementPanneau.centre(1400, 900, LARGEUR, HAUTEUR));
    }

    @Test
    @DisplayName("zone trop petite : réduit, avec une marge de chaque côté")
    void reduitPourTenir() {
        double[][] zones = {{1400, 778}, {1400, 570}, {900, 610}, {600, 900}, {500, 300}};
        for (double[] z : zones) {
            PlacementPanneau p = PlacementPanneau.centre(z[0], z[1], LARGEUR, HAUTEUR);
            String cas = z[0] + "x" + z[1] + " -> " + p;
            assertTrue(p.echelle() < 1, cas);
            assertTrue(p.x() >= PlacementPanneau.MARGE - 1e-6 && p.y() >= PlacementPanneau.MARGE - 1e-6, cas);
            assertTrue(p.x() + LARGEUR * p.echelle() <= z[0] - PlacementPanneau.MARGE + 1e-6, cas);
            assertTrue(p.y() + HAUTEUR * p.echelle() <= z[1] - PlacementPanneau.MARGE + 1e-6, cas);
        }
    }

    @Test
    @DisplayName("zone non mesurée : taille normale, haut visible")
    void zoneNonMesuree() {
        assertEquals(new PlacementPanneau(0, 0, 1), PlacementPanneau.centre(0, 0, LARGEUR, HAUTEUR));
    }
}
