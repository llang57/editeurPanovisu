package editeurpanovisu;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.text.Normalizer;
import java.util.Collection;
import java.util.HexFormat;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import net.coobird.thumbnailator.Thumbnails;

/**
 * Icônes livrées avec l'application (theme/) et icônes importées par l'utilisateur (bibliothèque).
 * Sans dépendance à JavaFX.
 *
 * @see <a href="https://github.com/llang57/editeurPanovisu/discussions/13">discussion #13</a>
 */
final class BibliothequeIcones {

    /** Dossier des icônes importées, à côté du fichier .pvu. */
    static final String DOSSIER_PROJET = "icones";

    private static final String NOM_IMPORTE = "[A-Za-z0-9_-]+-[0-9a-f]{8}\\.(png|gif)";

    private final Path theme;
    private final Path bibliotheque;

    BibliothequeIcones(Path theme, Path bibliotheque) {
        this.theme = theme;
        this.bibliotheque = bibliotheque;
    }

    /**
     * Copie une image dans la bibliothèque, réduite si besoin.
     *
     * @return nom de l'icône, dérivé du nom et du contenu du fichier
     * @throws IOException fichier illisible ou format refusé ; la bibliothèque est inchangée
     */
    String importe(TypeIcone type, Path source) throws IOException {
        String format = format(source);
        if (!format.equals("png") && !(format.equals("gif") && type.accepteGif)) {
            throw new IOException("Format non accepté : " + source.getFileName());
        }
        BufferedImage image = ImageIO.read(source.toFile());
        if (image == null) {
            throw new IOException("Image illisible : " + source.getFileName());
        }
        byte[] contenu = Files.readAllBytes(source);
        String nom = nomPropre(source) + "-" + empreinte(contenu) + "." + format;
        Path cible = bibliotheque.resolve(type.dossier).resolve(nom);
        if (Files.exists(cible)) {
            return nom;
        }
        Files.createDirectories(cible.getParent());
        if (format.equals("png") && Math.max(image.getWidth(), image.getHeight()) > type.tailleMax) {
            BufferedImage reduite = Thumbnails.of(image).size(type.tailleMax, type.tailleMax)
                    .imageType(BufferedImage.TYPE_INT_ARGB).asBufferedImage();
            ImageIO.write(reduite, "png", cible.toFile());
        } else {
            Files.write(cible, contenu);
        }
        return nom;
    }

    /**
     * Cherche une icône dans theme/, puis dans la bibliothèque. Les hotspots photo et HTML sont
     * aussi cherchés parmi les icônes panoramiques, seul dossier que lisaient les versions ≤ 3.4.20.
     */
    Optional<Path> trouve(TypeIcone type, String nom) {
        if (nom == null || nom.isBlank() || nom.contains("/") || nom.contains("\\") || nom.contains(":")) {
            return Optional.empty();
        }
        for (Path racine : List.of(theme, bibliotheque)) {
            Path fichier = racine.resolve(type.dossier).resolve(nom);
            if (Files.isRegularFile(fichier)) {
                return Optional.of(fichier);
            }
        }
        return type == TypeIcone.PHOTO || type == TypeIcone.HTML
                ? trouve(TypeIcone.PANORAMIQUE, nom) : Optional.empty();
    }

    /** Fichier de l'icône, ou de l'icône par défaut du type si elle est introuvable. */
    Path trouveOuDefaut(TypeIcone type, String nom) {
        return trouve(type, nom).orElse(theme.resolve(type.dossier).resolve(type.nomDefaut));
    }

    /** Noms des icônes importées d'un type, triés. */
    List<String> importees(TypeIcone type) throws IOException {
        return nomsImportes(bibliotheque.resolve(type.dossier));
    }

    /** Copie à côté du projet les icônes importées qu'il utilise ; celles de theme/ sont ignorées. */
    void copieVersProjet(Path dossierProjet, Map<TypeIcone, ? extends Collection<String>> utilisees)
            throws IOException {
        for (var entree : utilisees.entrySet()) {
            for (String nom : entree.getValue()) {
                Optional<Path> fichier = trouve(entree.getKey(), nom).filter(f -> f.startsWith(bibliotheque));
                if (fichier.isPresent()) {
                    copieSiAbsente(fichier.get(), dossierProjet.resolve(DOSSIER_PROJET)
                            .resolve(bibliotheque.relativize(fichier.get())));
                }
            }
        }
    }

    /** Ajoute à la bibliothèque les icônes d'un projet venu d'un autre poste. */
    void recupereDuProjet(Path dossierProjet) throws IOException {
        for (TypeIcone type : TypeIcone.values()) {
            Path dossier = dossierProjet.resolve(DOSSIER_PROJET).resolve(type.dossier);
            for (String nom : nomsImportes(dossier)) {
                copieSiAbsente(dossier.resolve(nom), bibliotheque.resolve(type.dossier).resolve(nom));
            }
        }
    }

    private static void copieSiAbsente(Path source, Path cible) throws IOException {
        if (!Files.exists(cible)) {
            Files.createDirectories(cible.getParent());
            Files.copy(source, cible);
        }
    }

    private static List<String> nomsImportes(Path dossier) throws IOException {
        if (!Files.isDirectory(dossier)) {
            return List.of();
        }
        try (Stream<Path> fichiers = Files.list(dossier)) {
            return fichiers.filter(Files::isRegularFile).map(f -> f.getFileName().toString())
                    .filter(n -> n.matches(NOM_IMPORTE)).sorted().toList();
        }
    }

    /** Format réel du fichier, lu dans son contenu et non dans son extension ; vide si inconnu. */
    private static String format(Path source) throws IOException {
        try (ImageInputStream flux = ImageIO.createImageInputStream(source.toFile())) {
            Iterator<ImageReader> lecteurs = flux == null ? null : ImageIO.getImageReaders(flux);
            return lecteurs != null && lecteurs.hasNext()
                    ? lecteurs.next().getFormatName().toLowerCase(Locale.ROOT) : "";
        }
    }

    /** Nom sans accent ni ponctuation : « : » et « ; » sont des séparateurs du format .pvu. */
    private static String nomPropre(Path source) {
        String nom = source.getFileName().toString().replaceFirst("\\.[^.]*$", "");
        nom = Normalizer.normalize(nom, Normalizer.Form.NFD).replaceAll("\\p{M}", "")
                .replaceAll("[^A-Za-z0-9_-]+", "-").replaceAll("^-+|-+$", "");
        return nom.isEmpty() ? "icone" : nom.substring(0, Math.min(40, nom.length()));
    }

    private static String empreinte(byte[] contenu) {
        try {
            byte[] sha = MessageDigest.getInstance("SHA-256").digest(contenu);
            return HexFormat.of().formatHex(sha, 0, 4);
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException(impossible);
        }
    }
}
