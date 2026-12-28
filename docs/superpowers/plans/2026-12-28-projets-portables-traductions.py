"""Ajoute les textes d'une étape après « sauverProjetSous ». Usage : python -X utf8 traductions.py <étape>
Lancer depuis la racine du dépôt. Prépare aussi le commit (git add) sans le numéro de build local."""
import subprocess, sys

DOSSIER = "src/editeurpanovisu/i18n/PanoVisu"
LANGUES = ["", "_en", "_fr", "_de", "_es_ES", "_pt"]
TEXTES = {  # clé : anglais, français, allemand, espagnol, portugais
    1: {"main.fichiersIntrouvables": (
        "These project files were not found:", "Ces fichiers du projet sont introuvables :",
        "Diese Projektdateien wurden nicht gefunden:", "No se encontraron estos archivos del proyecto:",
        "Estes ficheiros do projeto não foram encontrados:")},
    2: {"exporterProjet": (
            "Export project (ZIP)...", "Exporter le projet (ZIP)...", "Projekt exportieren (ZIP)...",
            "Exportar proyecto (ZIP)...", "Exportar projeto (ZIP)..."),
        "main.exportFichiersAbsents": (
            "These files were not found and will be missing from the ZIP. Export anyway?",
            "Ces fichiers sont introuvables et manqueront dans le ZIP. Exporter quand même ?",
            "Diese Dateien wurden nicht gefunden und fehlen in der ZIP-Datei. Trotzdem exportieren?",
            "No se encontraron estos archivos y faltarán en el ZIP. ¿Exportar de todos modos?",
            "Estes ficheiros não foram encontrados e faltarão no ZIP. Exportar mesmo assim?"),
        "main.exportReussi": (
            "Project exported:", "Projet exporté :", "Projekt exportiert:", "Proyecto exportado:",
            "Projeto exportado:"),
        "main.exportErreur": (
            "The project could not be exported.", "Le projet n'a pas pu être exporté.",
            "Das Projekt konnte nicht exportiert werden.", "No se pudo exportar el proyecto.",
            "Não foi possível exportar o projeto.")},
    3: {"importerProjet": (
            "Import project (ZIP)...", "Importer un projet (ZIP)...", "Projekt importieren (ZIP)...",
            "Importar proyecto (ZIP)...", "Importar projeto (ZIP)..."),
        "main.importChoixDossier": (
            "Folder in which to create the project", "Dossier où créer le projet",
            "Ordner, in dem das Projekt angelegt wird", "Carpeta donde crear el proyecto",
            "Pasta onde criar o projeto"),
        "main.importDossierRefuse": (
            "Choose a folder whose path contains none of these characters: [ ] ; # = | < >",
            "Choisissez un dossier dont le chemin ne contient aucun de ces caractères : [ ] ; # = | < >",
            "Wählen Sie einen Ordner, dessen Pfad keines dieser Zeichen enthält: [ ] ; # = | < >",
            "Elija una carpeta cuya ruta no contenga ninguno de estos caracteres: [ ] ; # = | < >",
            "Escolha uma pasta cujo caminho não contenha nenhum destes caracteres: [ ] ; # = | < >"),
        "main.importErreur": (
            "This ZIP could not be imported. It must contain exactly one project (.pvu).",
            "Ce ZIP n'a pas pu être importé. Il doit contenir un seul projet (.pvu).",
            "Diese ZIP-Datei konnte nicht importiert werden. Sie muss genau ein Projekt (.pvu) enthalten.",
            "No se pudo importar este ZIP. Debe contener un solo proyecto (.pvu).",
            "Não foi possível importar este ZIP. Deve conter um único projeto (.pvu).")},
}
COLONNE = {"": 0, "_en": 0, "_fr": 1, "_de": 2, "_es_ES": 3, "_pt": 4}


def ajoute(contenu, langue, etape):
    lignes = []
    for cle, textes in TEXTES[etape].items():
        assert ("\n" + cle + "=").encode() not in contenu, cle
        texte = textes[COLONNE[langue]]
        if langue == "_fr":
            texte = "".join(c if ord(c) < 128 else "\\u%04x" % ord(c) for c in texte)
        lignes.append(f"{cle}={texte}\r\n".encode())
    debut = contenu.index(b"\nsauverProjetSous=") + 1
    fin = contenu.index(b"\n", debut) + 1
    return contenu[:fin] + b"".join(lignes) + contenu[fin:]


if __name__ == "__main__":
    etape = int(sys.argv[1])
    for langue in LANGUES:
        chemin = f"{DOSSIER}{langue}.properties"
        with open(chemin, "rb") as f:
            nouveau = ajoute(f.read(), langue, etape)
        with open(chemin, "wb") as f:
            f.write(nouveau)
        if langue:
            subprocess.run(["git", "add", chemin], check=True)
        else:  # le numéro de build modifié localement reste hors du commit
            valide = ajoute(subprocess.run(["git", "show", f":{chemin}"], check=True, capture_output=True).stdout,
                            langue, etape)
            objet = subprocess.run(["git", "hash-object", "-w", "--no-filters", "--stdin"], input=valide,
                                   check=True, capture_output=True).stdout.decode().strip()
            subprocess.run(["git", "update-index", "--cacheinfo", f"100644,{objet},{chemin}"], check=True)
