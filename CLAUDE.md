# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Current State (2026-12-31)

**v3.4.23 is released** (tag on `8a7694f0`, build 3756; Windows, macOS and Linux files published). It contains #14, the
repaired full screen button of the published tours and the fixes for lost work when opening, closing or creating a
project. Discussion 24 tells users to generate their older tours again.
Not released yet: the share buttons of the tours (clickable again, X instead of Twitter, Google+ removed), and new default
positions, so that they no longer cover the hide button or the title bar (new projects only). Also the numeric fields
(`BigDecimalField`): in French they stayed empty, and leaving one reset its value to 0. And the right-hand panels, whose
bottom was hidden under the Windows taskbar (`ajusteHauteurPanneaux()`).

Feature requests come from [GitHub Discussions](https://github.com/llang57/editeurPanovisu/discussions), not issues.

| # | Request | Status |
|---|---------|--------|
| 13, 19 | Icon import, movable projects | Released in 3.4.21. Replies posted on 2026-12-30 |
| 18, 20 | HTML image captions, start-up mouse mode | Released in 3.4.20 |
| 15 | PDF hotspot | Released in 3.4.22. Reply posted on 2026-12-30 |
| 14 | Custom page header and footer | Released in 3.4.23. Reply posted on 2026-12-31 |

No request is waiting.

**#14.** `BandePage` holds a band, writes it in the interface template (Base64: that parser breaks on `=`, `;`, `]` and
`image=`) and inserts it in `index.html`; `RubriqueBandePage` is its panel. In the tour each band is an `iframe`, and
the panorama takes the remaining height (`hauteurPano()`). Without a band, `index.html` must stay unchanged.

**How we work.** The maintainer writes in French; answer in French. For a feature: a short design to approve, saved
in `docs/superpowers/specs/`, a plan in `docs/superpowers/plans/`, a `feat/...` branch, then the maintainer tests the
application before the merge into master. Ask before pushing or tagging.

**On a new machine**, create `api-keys.properties` from its template: it is not in git.

Update this section when a request is finished or a version is released.

## Build Commands

```bash
# Compile
mvn clean compile

# Run the application
mvn javafx:run

# Run the test suite
mvn test

# Build fat JAR (shade) + prepare target/app-input for packaging
mvn clean package

# Skip the build-number auto-increment (what CI does)
mvn clean package -DskipTests -Dskip.build.increment=true

# Build Linux portable archive (adds Linux + Windows JavaFX natives)
mvn clean install -Pportable
```

The project requires **Java 25 with `--enable-preview`** — already wired into `maven-compiler-plugin`,
`javafx-maven-plugin`, `maven-surefire-plugin` and the jpackage config in `pom.xml`.

`api-keys.properties` is gitignored but **must exist** at the repo root for map / AI features to work
(`ApiKeysConfig` reads it from the CWD first, then from the classpath). Copy
`api-keys.properties.template`. Every CI workflow generates a stub before building.

### Windows installer

Use `.\build-installer.ps1` — it runs `mvn clean package`, then `jpackage --type app-image`, then Inno
Setup (`installer.iss`) to produce `target/installer/EditeurPanovisu-Setup-X.Y.Z.exe`. It detects the
version by globbing the JAR name, so there is nothing to update inside it.

Do **not** use `mvn jpackage:jpackage`: the `jpackage-maven-plugin` block in `pom.xml` still hardcodes
`<mainJar>editeurPanovisu-3.3.2-SNAPSHOT.jar</mainJar>` and `<appVersion>2.0.0</appVersion>`, so it
fails on any current build.

### Two build traps

- **`target/` is shared with VS Code**: its Java extension rebuilds there while Maven runs, so classes can vanish after a
  `clean` ("cannot find symbol", or 0 tests run). Build a `git archive` copy in another folder to be sure of a result.
- **No very long `.append()` chain**: javac overflows its stack on GitHub's Linux runner (it happened in
  `strGetTemplate()`). To check, compile with `MAVEN_OPTS=-Xss600k`.

### Maven Profiles

| Profile | Use |
|---------|-----|
| `windows` | Windows MSI via jpackage |
| `portable` | Linux portable archive |
| `unix` | Auto-increments build number on Linux/macOS |
| `ci-safe` | Disables auto-increment for CI environments |

### Build Number Auto-increment

Maven's `initialize` phase runs `increment-build.ps1` (profile `windows`) or `increment-build.sh`
(profile `unix`) — selected automatically by OS family. The script:
- Reads / increments `build.num` (3756 at v3.4.23)
- Rewrites `build.numero=` in `src/editeurpanovisu/i18n/PanoVisu.properties`
- Rewrites `Application.buildnumber=` in `src/project.properties`

Do not hand-edit `build.num` or those two generated entries. Suppress with `-Dskip.build.increment=true`.

### Release versioning

When bumping the version, update these 4 files — everything else resolves the version at runtime or by glob:

| File | Key |
|------|-----|
| `pom.xml` | `<version>` |
| `installer.iss` | `#define MyAppVersion` |
| `src/project.properties` | `project.version` (major.minor only — read at runtime for the About box) |
| `src/editeurpanovisu/i18n/PanoVisu.properties` | `# Version` comment line (cosmetic) |

`build-installer.ps1` and `create-linux-portable.sh` detect the JAR name via glob. The release workflow
reads the GitHub release body from `RELEASE_NOTES_vX.Y.Z.md`, so create that file before tagging.

Then push master and an annotated tag (`git tag -a vX.Y.Z -m "EditeurPanovisu vX.Y.Z"`): the tag starts
`build-release.yml`, which builds and publishes everything. The release notes are in French, for users.

If the interface changed, redo the matching screenshots in `aide/images/` (light blue theme
`MINIMALISTE_BLEU_CLAIR`), which `aide/aide.md` shows in the F1 help.

**Line endings and encodings**: sources are CRLF in the working tree. `PanoVisu.properties` has a BOM and is stored with
CRLF in git; `PanoVisu_fr.properties` is ASCII with `\uXXXX` escapes. Check `git diff --stat` after a scripted edit.

## Project Layout Quirks

This is **not** a standard Maven layout. `pom.xml` sets `<sourceDirectory>src</sourceDirectory>`:

- Java sources live in `src/editeurpanovisu/**` (flat — there is no `src/main/java`); tests live in
  `src/test/java`, which the main compile excludes — see [Tests](#tests)
- Runtime resources are copied in from eight *root-level* directories declared as `<resources>`:
  `aide/`, `configPV/`, `css/`, `diaporama/`, `images/`, `pagesHTML/`, `templates/`, `theme/`, plus
  `doc/**/*.md` and the non-Java files under `src/`
- `panovisu/` (the JS viewer, see below) is **not** a Maven resource — `maven-antrun-plugin` copies it
  into `target/app-input/panovisu` during `package`
- `lib/jmapviewer-2.18.jar` is a `system`-scope dependency (not on Maven Central)

## Architecture

### Entry Points

- **`editeurpanovisu.Launcher`** — jpackage / shade main class; calls `Application.launch(EditeurPanovisu.class)`
- **`editeurpanovisu.EditeurPanovisu`** — the actual `javafx.application.Application` (~780 KB, ~15 000 lines)

### The two monoliths

Almost all behaviour lives in two files, and they communicate through **static global state**
(`EditeurPanovisu` alone declares ~385 static members; other classes `import static` its getters, e.g.
`getPanoramiquesProjet()`, `getiPanoActuel()`):

- **`EditeurPanovisu.java`** — lifecycle, `.pvu` project I/O, the whole HTML/XML export pipeline, menu/toolbar wiring
- **`GestionnaireInterfaceController.java`** (~740 KB) — panorama editing surface, hotspot placement, property panels

Despite the `*Controller` naming, the UI is built **programmatically**, not from FXML — only
`ModelsConfig.fxml` and `popUpAccueil.fxml` exist, and `FXMLLoader` is used in just two classes.

### Domain Model

| Class | Role |
|-------|------|
| `Panoramique.java` | A panoramic scene (sphere or cube); fixed 100-slot arrays for each hotspot kind |
| `HotSpot.java` | Navigation marker: spherical coords (lon/lat), animation type, custom icon / colour |
| `HotspotImage` / `HotspotDiaporama` / `HotspotHTML` | Other hotspot flavours, each with its own export writer |
| `HotspotHTML` with `isPDF()` | A PDF hotspot: same list as the HTML ones, but its own dialog (`DialoguePDF`), icons (`TypeIcone.PDF`, `theme/pdf/`), interface section and numbering |
| `Diaporama.java` | Slideshow model (image sequence, background, opacity) |
| `Plan.java` | Floor plan / interactive map overlay |

### `.pvu` project format

**Not XML and not JAXB** (there is no JAXB anywhere in the codebase). `EditeurPanovisu` builds one big
`String` and writes it UTF-8 through a `BufferedWriter` (save routine around
`EditeurPanovisu.java:4800-4940`). The format is line- and block-oriented:

```
[hotspot==>longitude:12.5;latitude:-3.2;image:foo.png;typeAnimation:pulse;...]
```

`:` separates key from value and `;` separates fields, so payload text is escaped as **`&dp`** (`:`),
**`&pv`** (`;`) and **`&nl`** (newline). Any new field must honour this on both the write and the parse
side, or previously saved projects break.

**File paths are relative on disk, absolute in memory.** `ReferencesProjet` rewrites them in the project text:
`ecrit()` just before saving, `lit()` just before parsing. Files outside the project folder stay absolute. Any new
field that holds a user file path must be added to its patterns, otherwise it breaks when the project is moved.
Versions up to 3.4.20 cannot find the images of a project saved with relative paths.

**Moving a project.** `ArchiveProjet` writes and reads the project ZIP (*Exporter / Importer le projet*), which is not
the ZIP of the published tour. `BibliothequeIcones` manages imported icons: they stay available to every project, and a
copy is saved in `icones/` next to the `.pvu`.

**Hotspot icons are rebuilt after the whole file is parsed** (`reconstruireIconesHotspots()`). Doing it earlier lost the
custom colours in the generated tour when the project was the first one opened.

### Export pipeline (editor → published visit)

The editor is essentially a generator for the **`panovisu/` HTML5 viewer** (Three.js + jQuery,
`panovisu.js`), which is shipped alongside the app rather than compiled. `EditeurPanovisu` /
`EditeurHTML` emit, by string concatenation, into a temp directory:

- `xml/panovisu<i>.xml` — one scene descriptor per panorama (hotspots, map points, thumbnails), read by the viewer at runtime
- `panos/` — panorama tiles / cube faces plus `…Vignette.jpg` thumbnails
- `index.html` — page with inlined JS bootstrapping `panovisu.js`
- `.htaccess` — aggressive anti-recompression rules (mod_pagespeed, CloudFlare Polish/Mirage, mod_deflate
  all disabled), because CDN image "optimisation" visibly destroys panorama seams

The result is then either copied to a chosen directory or zipped.

**PDF hotspots.** `FichiersPDF` copies the documents into `pdf/` under web-safe names; a missing file is reported and its
hotspot is left out. In `panovisu.js`, `pdfEnFenetre()` chooses: a window on a computer, a new tab on a phone, a tablet
or a browser that has no PDF viewer. The tab must be opened from `click`, not `touchstart`, or browsers block it.

### Image Processing

- **`TransformationsPanoramique.java`** — CPU equirectangular ↔ cube-face conversion
- **`TransformationsPanoramiqueGPU.java`** / **`gpu/ImageResizeGPU.java`** — OpenCL (JOCL) equivalents
- **`gpu/GPUManager.java`** — singleton owning the OpenCL context / queue; device priority is
  NVIDIA > AMD > rusticl (Mesa 3.0) > Intel > others > Clover, with CPU fallback via `isGPUAvailable()`
- OpenCL kernels are **`src/editeurpanovisu/gpu/*.cl`** (`equi2cube`, `cube2equi`, `resize_bicubic`,
  `resize_lanczos3`), loaded from classpath `/editeurpanovisu/gpu/` by `gpu/GPUKernelLoader.java`.
  (`src/kernels/` and `src/editeurpanovisu/kernels/` are empty leftovers — ignore them.)

### Map / Navigation / Preview

- **`NavigateurCarte.java`** — Leaflet in a `WebView`; the LocationIQ key is injected via `executeScript`
  from a `LoadWorker` listener *after* the page loads, and `setOnMapReady()` defers callers — this
  ordering works around the JavaFX WebEngine "texture is null" crash
- **`NavigateurOpenLayers.java`** / **`NavigateurCarteGluon.java`** — alternative map backends
- **`NavigateurPanoramique.java`** — in-editor 360° preview
- **`PanoramicCube.java`** — JavaFX 3D cube preview built from `TriangleMesh` quads (not `Box`) so each
  face gets its own correct UV mapping
- **`util/LocalHTTPServer.java`** — preview server built on the JDK's `com.sun.net.httpserver.HttpServer`,
  probing upward from port 8080 for a free port. (Javalin is declared in `pom.xml` but **never imported**.)

### AI Integration

`OllamaService.java` (~72 KB, static API, talks to `http://localhost:11434`) generates panorama
descriptions, with `HuggingFaceClient` / `OpenRouterClient` as remote fallbacks.

**The model catalogues are the single source of truth** — `configPV/ollama-models.json` and
`configPV/openrouter-models.json` carry every id, price, size and quality rating. Do not reintroduce
hardcoded model lists in the UI: `ConfigDialogController` used to hold a parallel `if/else` chain that
silently drifted (ids removed by the provider, prices off by 4×).

`ModelConfigManager` loads a catalogue in three steps: the file in `configPV/` (user-editable), else
the **copy embedded in the JAR** at `/configPV/*.json`, which it then writes back into `configPV/` to
stay editable. That fallback is required — `installer.iss` excludes `configPV` (it may hold API keys),
so the directory does not exist on a fresh install. `.gitignore` ignores `configPV/*` but explicitly
re-includes the two catalogues, so they ship in the JAR.

**Order the catalogue by quality, not by price.** A description costs between 0 and 1.5 centimes (~1500 prompt tokens, ~300 completion); a 14-panorama tour costs at most 21 centimes with the best model available. The catalogue was once ordered by ascending price, which made the *weakest* model the default in order to save a fraction of a centime — on the one feature whose whole difficulty is factual accuracy. Note that `claude-sonnet-5` ($2/M) is cheaper than `claude-sonnet-4.5` ($3/M): moving up a generation lowers the bill.

The `quality` field is a judgement, not a measurement — there is no benchmark behind it.

**The Ollama catalogue order comes from a 25-generation benchmark** (5 places x 5 models), counting explicit rule violations. Result: `gemma4`, `qwen3.5` and `mistral-nemo` are **tied within noise** (4 violations each); `qwen2.5:14b` follows (5, mostly meta-sentences); `phi4` is clearly worst (7, including the banned superlative "emblématique" and an invented "Cap"). Most flags are *true but unsupplied* administrative tiers ("Finistère", "Auvergne-Rhône-Alpes") — the detector working as intended, not models lying.

**Do not rank on two samples.** An earlier two-case comparison put `qwen2.5:14b` first and `qwen3.5` near-last; the 25-generation run reversed both. Neither generation number nor a couple of runs predicts instruction adherence.

**Local Ollama models follow the prompt only loosely.** Measured on qwen3.5 (9.7B) and qwen2.5:14b: both still slip meta-sentences into the output ("this description is limited to the data provided"), despite an explicit rule forbidding it, reformulated twice. Three prompt iterations moved the failure around rather than removing it — do not spend a fourth. A 7-10B model simply does not hold a ten-rule prompt. Cloud models handle it far better, which is another reason the catalogue leads with them; Ollama remains the free, private fallback.

**Reasoning models need `"think": false`.** Ollama puts the chain of thought in a separate `thinking` field and it consumes the whole `num_predict` budget: qwen3.5 returned an *empty* description (`done_reason: length`, 400 tokens spent, `response` empty). The flag is harmless on non-reasoning models (verified on qwen2.5 and mistral-nemo) and is now sent unconditionally.

When refreshing models, verify ids and prices against the live catalogue rather than from memory:

```bash
curl -s https://openrouter.ai/api/v1/models   # 380+ entries, ids + pricing per million tokens
curl -s http://localhost:11434/api/tags       # models actually installed locally
```

### Theming

`ThemeManager.java` exposes **27 themes** in a single enum across four providers (AtlantaFX, MaterialFX,
FlatLaf, custom CSS), falling back to Primer light/dark when a provider fails to load.
`util/SvgIconLoader.java` rasterises SVG → PNG at runtime with Apache Batik, recolouring `currentColor`
per theme; it reaches `ThemeManager` **by reflection** to avoid a package cycle.

### Secondary Controllers

| Controller | Role |
|-----------|------|
| `GestionnaireDiaporamaController.java` | Slideshow editor |
| `GestionnairePlanController.java` | Floor plan / map editor |
| `AideDialogController.java` | F1 help viewer (CommonMark Markdown) |
| `ConfigDialogController.java` | Application settings dialog |

### Runtime Configuration

User/app state is persisted under `configPV/` (project root, not under `src/`):

| File | Content |
|------|---------|
| `panovisu.cfg` | Application configuration |
| `preferences.cfg` | User preferences |
| `derniersprojets.cfg` | Recent projects list |
| `ollama-models.json` | Local LLM model list |
| `openrouter-models.json` | Remote API model list |

### Internationalization

`src/editeurpanovisu/i18n/PanoVisu.properties` (default bundle, English text) plus `_fr`, `_en`, `_de`,
`_es_ES`, `_pt`. The build script rewrites `build.numero` in the default bundle — leave that line alone.

## Tests

JUnit Jupiter 5 tests live in **`src/test/java`**, declared explicitly as `<testSourceDirectory>`.
`--enable-preview` reaches them via `maven-surefire-plugin`.

```bash
mvn test                                   # run the suite
mvn test -Dtest=OrdrePanoramiqueDimensionTest   # one class
```

**The layout needs two cooperating settings.** `<sourceDirectory>` is `src`, so everything under
`src/` — including `src/test/java` — would otherwise compile as *main* source, duplicating the test
classes into the shipped JAR. The `default-compile` execution therefore excludes `test/**`. Change
one without the other and tests either fail to compile or get shipped.

107 tests. Most are plain logic (`ReferencesProjetTest`, `ArchiveProjetTest`, `BibliothequeIconesTest`,
`ModeSourisDemarrageTest`, `FragmentImageHTMLTest`, `OrdrePanoramiqueDimensionTest`...).

These start the JavaFX toolkit and need a display: `BigDecimalFieldTest`, `DialoguePDFTest`, `RubriqueBandePageTest`, `BandesModeleInterfaceTest`, `OrdrePanoramiqueRenduTest`, `GrilleIconesTest`,
`IconesModeleInterfaceTest`, `ModeSourisModeleInterfaceTest`, `PositionsIconesTest`, `SuppressionImageTest`. `linux-ci.yml` runs the suite under
`xvfb-run -a`, so they **execute** in CI; without a display they degrade to skipped (via `assumeTrue`) rather than fail.

Keep that fallback: `linux-ci.yml` treats a test failure as fatal, so a UI-dependent test must
degrade to skipped — never fail — if the virtual display is ever unavailable.

**Manual GUI harnesses, not tests** — no `@Test`, so Surefire ignores them:

- `src/test/java/test/SvgIconLoaderTest.java`, `TestThemeDetection.java` — `Application` subclasses;
  run with `java -cp target/test-classes:target/classes --enable-preview test.SvgIconLoaderTest`
- `editeurpanovisu.gpu.Test*` and `editeurpanovisu.TestAIClients` — moved to `src/test/java` so
  they no longer ship in the production JAR. They match Surefire's `Test*.java` pattern but carry no
  `@Test`, so the JUnit 5 provider simply ignores them.

## CI (`.github/workflows/`)

| Workflow | Trigger | Does |
|----------|---------|------|
| `build-release.yml` | tag push / manual | Windows installer via `build-installer.ps1`, macOS DMG, Linux portable archive, then the GitHub release |
| `linux-ci.yml` | push / PR | compile + package on Ubuntu with Intel OpenCL installed |
| `pr-check.yml` | PR | quick `mvn clean compile`; test step is explicitly non-blocking |
| `javadoc.yml` / `docs.yml` / `pages.yml` | push | Javadoc and Doxygen → GitHub Pages |

All of them stub `api-keys.properties` and pass `-Dskip.build.increment=true`.

## Key Dependencies

| Library | Version | Use |
|---------|---------|-----|
| JavaFX | 19.0.2.1 | GUI (controls, fxml, web, swing) |
| Apache Batik | 1.17 | SVG → PNG at runtime |
| JOCL | 2.0.5 | OpenCL GPU bindings |
| AtlantaFX / MaterialFX / FlatLaf | 2.0.1 / 11.17.0 / 3.6.2 | Themes |
| CommonMark | 0.22.0 | In-app Markdown help viewer (F1) |
| commons-imaging / thumbnailator / metadata-extractor | — | Image I/O, EXIF / XMP |
| JMapViewer | 2.18 | Local `system`-scope JAR in `lib/` |
| Gson | 2.11.0 | AI model config JSON |
| Javalin | 6.3.0 | **Declared but unused** — safe to drop |
