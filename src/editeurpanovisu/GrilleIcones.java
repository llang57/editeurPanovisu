package editeurpanovisu;

import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.function.Consumer;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Pane;

/** Grille d'icônes cliquables, à laquelle on peut ajouter une icône après sa création. */
final class GrilleIcones extends Pane {

    private final int colonnes;
    private final double pas;
    private final double hauteurIcone;
    private final Consumer<String> auChoix;
    private final Set<String> noms = new LinkedHashSet<>();

    /**
     * @param colonnes     nombre d'icônes par ligne
     * @param pas          distance en pixels entre deux icônes
     * @param hauteurIcone hauteur d'affichage d'une icône
     * @param auChoix      reçoit le nom de l'icône cliquée
     */
    GrilleIcones(int colonnes, double pas, double hauteurIcone, Consumer<String> auChoix) {
        this.colonnes = colonnes;
        this.pas = pas;
        this.hauteurIcone = hauteurIcone;
        this.auChoix = auChoix;
    }

    /** Ajoute une icône en fin de grille ; sans effet si elle y est déjà. */
    void ajoute(String nom, Path fichier) {
        if (!noms.add(nom)) {
            return;
        }
        int rang = noms.size() - 1;
        Pane caseIcone = new Pane(new ImageView(
                new Image(fichier.toUri().toString(), 0, hauteurIcone, true, true, true)));
        caseIcone.setPickOnBounds(true);
        caseIcone.setPrefSize(pas, pas);
        caseIcone.setLayoutX(5 + (rang % colonnes) * pas);
        caseIcone.setLayoutY(5 + (rang / colonnes) * pas);
        caseIcone.setOnMouseClicked(e -> auChoix.accept(nom));
        getChildren().add(caseIcone);
        setPrefHeight(10 + (rang / colonnes + 1) * pas);
    }

    Set<String> getNoms() {
        return Set.copyOf(noms);
    }
}
