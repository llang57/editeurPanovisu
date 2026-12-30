package editeurpanovisu;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.text.Normalizer;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;

/**
 * Copie dans la visite les PDF des hotspots, sous des noms sûrs pour tous les serveurs.
 *
 * @see <a href="https://github.com/llang57/editeurPanovisu/discussions/15">discussion #15</a>
 */
final class FichiersPDF {

    private final Path dossier;
    private final Map<Path, String> publies = new HashMap<>();
    private final Set<String> pris = new HashSet<>();
    private final Set<String> absents = new TreeSet<>();

    FichiersPDF(Path dossier) {
        this.dossier = dossier;
    }

    /** @return le nom du fichier dans le dossier de la visite, ou vide si le PDF est absent du disque */
    Optional<String> publie(String chemin) throws IOException {
        Path source;
        try {
            source = Path.of(chemin).toAbsolutePath().normalize();
        } catch (InvalidPathException ex) {
            absents.add(chemin);
            return Optional.empty();
        }
        if (!Files.isRegularFile(source)) {
            absents.add(chemin);
            return Optional.empty();
        }
        String nom = publies.get(source);
        if (nom == null) {
            nom = nomLibre(source.getFileName().toString());
            Files.createDirectories(dossier);
            Files.copy(source, dossier.resolve(nom), StandardCopyOption.REPLACE_EXISTING);
            publies.put(source, nom);
        }
        return Optional.of(nom);
    }

    /** Chemins demandés mais introuvables. */
    Set<String> absents() {
        return absents;
    }

    private String nomLibre(String fichier) {
        String base = Normalizer.normalize(fichier.replaceFirst("(?i)\\.pdf$", ""), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .replaceAll("[^A-Za-z0-9._-]+", "-")
                .replaceAll("^[-.]+|[-.]+$", "");
        if (base.isEmpty()) {
            base = "document";
        }
        String nom = base + ".pdf";
        for (int i = 2; !pris.add(nom.toLowerCase(Locale.ROOT)); i++) {
            nom = base + "-" + i + ".pdf";
        }
        return nom;
    }
}
