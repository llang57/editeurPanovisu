package editeurpanovisu;

/** Familles d'icônes personnalisables ; {@code dossier} vaut dans theme/, la bibliothèque et le projet. */
enum TypeIcone {
    PANORAMIQUE("hotspots", "hotspot.png", 256, true),
    PHOTO("photos", "photo2.png", 256, true),
    HTML("html", "html1.png", 256, true),
    PDF("pdf", "pdf1.png", 256, true),
    BOUSSOLE("boussoles", "rose3.png", 512, false);

    final String dossier;
    final String nomDefaut;
    final int tailleMax;
    final boolean accepteGif;

    TypeIcone(String dossier, String nomDefaut, int tailleMax, boolean accepteGif) {
        this.dossier = dossier;
        this.nomDefaut = nomDefaut;
        this.tailleMax = tailleMax;
        this.accepteGif = accepteGif;
    }
}
