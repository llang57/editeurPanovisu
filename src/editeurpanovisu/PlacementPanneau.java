package editeurpanovisu;

/**
 * Place un panneau de taille fixe dans la zone visible : centré, et réduit s'il ne tient pas.
 *
 * <p>La zone du panoramique n'a pas de barre de défilement : ce qui en dépasse, en haut comme en
 * bas, est hors d'atteinte. Sur un petit écran, recaler le panneau ne suffit donc pas.</p>
 *
 * @param x       abscisse du coin supérieur gauche dans la zone visible
 * @param y       ordonnée du coin supérieur gauche dans la zone visible
 * @param echelle facteur de réduction, au plus 1 (le panneau n'est jamais agrandi)
 */
record PlacementPanneau(double x, double y, double echelle) {

    /** Espace gardé autour du panneau, ombre portée comprise. */
    static final double MARGE = 15;

    static PlacementPanneau centre(double largeurZone, double hauteurZone,
            double largeurPanneau, double hauteurPanneau) {
        double echelle = Math.min(1, Math.min(
                (largeurZone - 2 * MARGE) / largeurPanneau,
                (hauteurZone - 2 * MARGE) / hauteurPanneau));
        if (!(echelle > 0)) {
            // Zone pas encore mesurée : taille normale, coin supérieur gauche visible.
            return new PlacementPanneau(0, 0, 1);
        }
        return new PlacementPanneau(
                (largeurZone - largeurPanneau * echelle) / 2,
                (hauteurZone - hauteurPanneau * echelle) / 2,
                echelle);
    }
}
