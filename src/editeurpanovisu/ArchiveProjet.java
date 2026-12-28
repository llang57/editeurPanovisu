package editeurpanovisu;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import java.util.zip.Deflater;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

/**
 * Projet complet dans un ZIP : le .pvu, tous les fichiers qu'il cite et ses icônes importées.
 * Sans dépendance à JavaFX.
 *
 * @see <a href="https://github.com/llang57/editeurPanovisu/discussions/19">discussion #19</a>
 */
final class ArchiveProjet {

    /** Séparateurs du format .pvu : un dossier qui en contient rendrait le projet illisible. */
    private static final Pattern INTERDITS = Pattern.compile("[\\[\\];#=|<>]");
    private static final Pattern FACE_CUBE = Pattern.compile("(.*_)[fbudrl]");

    /** Texte du projet aux chemins relatifs, fichiers à placer dans le ZIP et fichiers absents du disque. */
    record Contenu(String texte, Map<String, Path> fichiers, Set<String> introuvables) {
    }

    private ArchiveProjet() {
    }

    /** @param texte projet aux chemins absolus */
    static Contenu prepare(String texte) {
        Map<String, Path> fichiers = new LinkedHashMap<>();
        Set<String> introuvables = new TreeSet<>();
        Set<String> pris = new HashSet<>();
        Map<String, String> dejaPlaces = new HashMap<>();
        String relatif = ReferencesProjet.transforme(texte, (categorie, chemin)
                -> dejaPlaces.computeIfAbsent(categorie + '\n' + chemin, cle -> {
                    Path fichier;
                    try {
                        fichier = Path.of(chemin).toAbsolutePath().normalize();
                    } catch (InvalidPathException ex) {
                        introuvables.add(chemin);
                        return chemin;
                    }
                    if (!Files.isRegularFile(fichier)) {
                        introuvables.add(chemin);
                        return chemin;
                    }
                    List<Path> groupe = avecCompagnons(categorie, fichier);
                    String dossier = dossierLibre(categorie, groupe, pris);
                    for (Path membre : groupe) {
                        String entree = dossier + "/" + membre.getFileName();
                        pris.add(entree.toLowerCase(Locale.ROOT));
                        fichiers.put(entree, membre);
                    }
                    return dossier + "/" + fichier.getFileName();
                }));
        return new Contenu(relatif, fichiers, introuvables);
    }

    /** Fichiers que l'éditeur lit à côté du fichier cité, sans qu'ils figurent dans le projet. */
    private static List<Path> avecCompagnons(String categorie, Path fichier) {
        String nom = fichier.getFileName().toString();
        int point = nom.lastIndexOf('.');
        String base = point < 0 ? nom : nom.substring(0, point);
        String extension = point < 0 ? "" : nom.substring(point);
        List<String> noms = new ArrayList<>();
        if (categorie.equals(ReferencesProjet.PANOS)) {
            noms.add(base + "Vignette.jpg");
            var face = FACE_CUBE.matcher(base);
            if (face.matches()) {
                for (String suffixe : List.of("f", "b", "u", "d", "r", "l")) {
                    noms.add(face.group(1) + suffixe + extension);
                }
            }
        } else if (categorie.equals(ReferencesProjet.BARRE)) {
            noms.add(base + ".shp");
        }
        List<Path> groupe = new ArrayList<>(List.of(fichier));
        for (String compagnon : noms) {
            Path voisin = fichier.resolveSibling(compagnon);
            if (!compagnon.equals(nom) && Files.isRegularFile(voisin)) {
                groupe.add(voisin);
            }
        }
        return groupe;
    }

    /** « images », puis « images/2 »… : les homonymes gardent leur nom, que d'autres champs citent aussi. */
    private static String dossierLibre(String categorie, List<Path> groupe, Set<String> pris) {
        for (int i = 1;; i++) {
            String dossier = i == 1 ? categorie : categorie + "/" + i;
            if (groupe.stream().noneMatch(
                    f -> pris.contains((dossier + "/" + f.getFileName()).toLowerCase(Locale.ROOT)))) {
                return dossier;
            }
        }
    }

    /**
     * Écrit le ZIP ; un ZIP existant n'est remplacé qu'une fois le nouveau complet.
     *
     * @param dossierIcones dossier qui contient « icones/ », rempli par la bibliothèque d'icônes
     */
    static void exporte(Contenu contenu, String nomPvu, Path dossierIcones, Path zip) throws IOException {
        Path provisoire = Files.createTempFile(zip.toAbsolutePath().getParent(), "export", ".part");
        try {
            try (ZipOutputStream sortie = new ZipOutputStream(Files.newOutputStream(provisoire))) {
                // Les images sont déjà compressées : le niveau rapide suffit.
                sortie.setLevel(Deflater.BEST_SPEED);
                sortie.putNextEntry(new ZipEntry(nomPvu));
                sortie.write(contenu.texte().getBytes(StandardCharsets.UTF_8));
                sortie.closeEntry();
                for (Map.Entry<String, Path> fichier : contenu.fichiers().entrySet()) {
                    ajoute(sortie, fichier.getKey(), fichier.getValue());
                }
                try (Stream<Path> icones = Files.walk(dossierIcones)) {
                    for (Path icone : icones.filter(Files::isRegularFile).toList()) {
                        ajoute(sortie, dossierIcones.relativize(icone).toString().replace('\\', '/'), icone);
                    }
                }
            }
            Files.move(provisoire, zip, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(provisoire);
        }
    }

    private static void ajoute(ZipOutputStream sortie, String entree, Path fichier) throws IOException {
        sortie.putNextEntry(new ZipEntry(entree));
        Files.copy(fichier, sortie);
        sortie.closeEntry();
    }

    static boolean cheminUtilisable(Path dossier) {
        return !INTERDITS.matcher(dossier.toAbsolutePath().toString()).find();
    }

    /**
     * Extrait le projet dans un nouveau sous-dossier, qui porte le nom du ZIP.
     *
     * @return le fichier .pvu extrait
     * @throws IOException archive illisible, sans projet ou avec plusieurs, ou contenant un chemin interdit
     */
    static Path importe(Path zip, Path parent) throws IOException {
        try (var archive = new ZipFile(zip.toFile())) {
            Path dossier = nouveauDossier(zip, parent);
            Map<Path, ZipEntry> cibles = new LinkedHashMap<>();
            List<Path> projets = new ArrayList<>();
            for (ZipEntry entree : archive.stream().filter(e -> !e.isDirectory()).toList()) {
                Path cible = cible(dossier, entree.getName());
                cibles.put(cible, entree);
                if (entree.getName().toLowerCase(Locale.ROOT).endsWith(".pvu")) {
                    projets.add(cible);
                }
            }
            if (projets.size() != 1) {
                throw new IOException(zip.getFileName() + " : " + projets.size() + " .pvu");
            }
            Files.createDirectory(dossier);
            try {
                for (Map.Entry<Path, ZipEntry> e : cibles.entrySet()) {
                    Files.createDirectories(e.getKey().getParent());
                    try (InputStream entree = archive.getInputStream(e.getValue())) {
                        Files.copy(entree, e.getKey());
                    }
                }
            } catch (IOException | RuntimeException ex) {
                supprime(dossier);
                throw ex;
            }
            return projets.get(0);
        }
    }

    private static Path cible(Path dossier, String nom) throws IOException {
        try {
            Path cible = dossier.resolve(nom).normalize();
            if (cible.startsWith(dossier) && !cible.equals(dossier)) {
                return cible;
            }
        } catch (InvalidPathException ex) {
            // Refusé ci-dessous, comme un chemin qui sort du dossier.
        }
        throw new IOException(nom);
    }

    private static Path nouveauDossier(Path zip, Path parent) {
        String nom = INTERDITS.matcher(zip.getFileName().toString().replaceFirst("(?i)\\.zip$", ""))
                .replaceAll("_").replaceFirst("[. ]+$", "");
        if (nom.isBlank()) {
            nom = "projet";
        }
        Path base = parent.toAbsolutePath().normalize();
        Path dossier = base.resolve(nom);
        for (int i = 2; Files.exists(dossier); i++) {
            dossier = base.resolve(nom + "-" + i);
        }
        return dossier;
    }

    /** Efface un dossier créé par l'éditeur : import interrompu ou icônes provisoires. */
    static void supprime(Path dossier) throws IOException {
        try (Stream<Path> contenu = Files.walk(dossier)) {
            for (Path chemin : contenu.sorted(Comparator.reverseOrder()).toList()) {
                Files.delete(chemin);
            }
        }
    }
}
