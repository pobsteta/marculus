# Marculus

[![CI](https://github.com/pobsteta/marculus/actions/workflows/ci.yml/badge.svg)](https://github.com/pobsteta/marculus/actions/workflows/ci.yml)
[![Release](https://github.com/pobsteta/marculus/actions/workflows/release.yml/badge.svg)](https://github.com/pobsteta/marculus/actions/workflows/release.yml)
[![Version](https://img.shields.io/github/v/release/pobsteta/marculus?label=version)](https://github.com/pobsteta/marculus/releases)
![Couverture](.github/badges/jacoco.svg)
![Kotlin](https://img.shields.io/badge/Kotlin-2.2.10-7F52FF?logo=kotlin&logoColor=white)
![Android](https://img.shields.io/badge/Android-min%2026%20%C2%B7%20cible%2036-3DDC84?logo=android&logoColor=white)
![Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)
[![Site](https://img.shields.io/badge/site-GitHub%20Pages-2e7d32?logo=github)](https://pobsteta.github.io/marculus/)
[![Licence](https://img.shields.io/badge/licence-GPL--3.0-blue)](LICENSE)
![Méthode](https://img.shields.io/badge/m%C3%A9thode-Imp%C3%A9ratrice-8d6e63)

Application Android de **martelage forestier** (smartphones et tablettes), inspirée des
compteurs multi-catégories mais transposée en véritable **feuille de martelage** : une
matrice **essences × classes de diamètre/circonférence**, traçable via un journal
d'événements *append-only* (chaque tige possède un UUID).

**Où lire** : la spécification à jour est [`docs/spec.md`](docs/spec.md) ; l'avancement est dans
[`pilotage/kanban.md`](pilotage/kanban.md) ; les décisions d'architecture dans [`docs/adr/`](docs/adr/README.md) ;
la mémoire du projet dans [`pilotage/journal.md`](pilotage/journal.md) ; la version courante sur la page
[Releases](https://github.com/pobsteta/marculus/releases).

---

## Fonctionnalités

### Saisie & feuille de martelage
- Matrice **essences × classes** défilable ; cellule `valeur / − / + / H / Q`.
- Incrément configurable, **annulation** conservée dans le journal (traçabilité).
- **Hauteur** par tige (analyse tolérante : `27-6AB4CD`) et **qualité** (chips de référentiel).
- Saisie/édition d'une **tige libre** (essence hors matrice) depuis le menu et l'historique.
- **Comptage par boutons de volume** ; **retour sensoriel** (vibration / son).
- **Annonces vocales** (TTS, voix choisie) : nombre, étiquette, et **alertes d'avis −/+**
  (« limite inférieure non atteinte » / « limite supérieure dépassée »).
- Affichage du **code essence ONF (3 car.) en gros** (auto-dimensionné) pour la lisibilité.

### Dictée vocale des tiges (hors ligne)
- **« hêtre quarante cinq chablis »** → tige Hêtre/45 de qualité Chablis, avec confirmation
  vocale ; la classe seule enchaîne sur l'essence courante (**mode rafale**), « annule » et
  « repete » sont des commandes. La qualité se dit avec le **libellé du référentiel** ; un
  référentiel en codes (A/B/C/D) s'épelle en alphabet radio (« bravo » → B).
- Reconnaissance **Vosk** hors ligne à **grammaire fermée** : seules les essences du contexte, les
  classes de l'axe et les qualités du référentiel sont dictables — tout le reste est **rejeté**
  (vibration double + « non compris »), jamais deviné.
- Deux déclencheurs *push-to-talk* indépendants : **bouton micro à l'écran** ou **volume bas
  maintenu** (l'appui court reste le comptage).
- **Hauteur et découpe** : « hauteur vingt sept six alpha bravo » écrit `27-6AB` au format exact de
  la saisie manuelle — seule elle annote la dernière tige, **enchaînée derrière une tige**
  (« hêtre quarante cinq hauteur vingt sept ») elle est enregistrée avec elle, en une insertion.
  Une qualité dite seule (« chablis ») fait le travail du bouton Q — de quoi qualifier sans
  regarder l'écran une tige comptée au doigt.
- Modèle français **téléchargé à la demande** depuis les Paramètres (~42 Mo, Apache 2.0) : l'APK
  reste léger et la dictée fonctionne ensuite sans réseau. L'application **lit le vocabulaire du
  modèle** et n'affiche que des formes qu'il sait décoder (« Volis », inconnu de lui, devient
  « victor »).
- Voir `docs/specs/2026-08-21-tranche-dictee-vocale.md` (formes à dicter, recette de terrain).

### Cubage (volumes)
- **Schaeffer** rapide / intermédiaire / lent / très lent (une entrée, diamètre), **tarif et
  numéro par essence**. Numéro **proposé** par sylvoécorégion à partir de la commune
  (données IFN © IGN, méthode PPtools, hors ligne) — voir `docs/specs/2026-10-16-tarifs-ser.md`.
- **EMERGE** (deux entrées, projet ANR/IGN, d'après C. Deleuze – RDV Techniques ONF 44) :
  **volume bois fort tige**, **houppier**, **bois fort total** et **volume aérien total** affichés séparément
  (`docs/spec.md` § 5.2).
  Table complète : **226 entrées EMERGE** (`ListTarEmerge`, copie de travail non commitée du package R `gftools`), soit 429 noms français et latins dans `EMERGE_COEFS`,
  repli par groupe feuillus/résineux, puis **coefficient de forme** réglable par contexte.
- **Surface terrière** (g = π/4·D²) à tous les niveaux.

### Carte & foncier (GeoPackage)
- Import d'un **GeoPackage** par contexte (parcelles + orthophoto reprojetée en Web Mercator).
- Fonds **OSM / satellite / ortho**, contrôles de zoom Material, sur-zoom.
- **Rattachement spatial** point-dans-polygone (figé dans la tige au martelage).
- **Acquisition GNSS** continue ou **ponctuelle** (au clic) ; permission demandée à l'exécution.
  Une tige hors parcelle reste **affichée** sur la carte (comptée « Hors parcelle »).

### Statut, historique & exports
- Statut par essence (donut), **par parcelle** hiérarchique
  (Propriétaire → Forêt → Parcelle → Essence) avec nombre, surface terrière et volumes.
- Historique éditable (la position GNSS est préservée en correction).
- Exports **CSV** (contexte et foncier, colonnes G et volumes tige/houppier/total).

### Organisation des contextes
- **Recherche** (nom / commentaire / date) et **date de martelage** par contexte.
- **Vue Kanban** (activable dans les Paramètres) à 5 colonnes
  **Proposée · Validée · Planifiée · Réalisée · Abandonnée**, **glisser-déposer**.
  Règle de plancher : ≥ 1 tige ⇒ mini *Planifiée*, export ⇒ mini *Réalisée* (sans rétrogradation).
- Liste triée par **date de martelage décroissante**.

### Synchronisation multi-opérateurs
- **Ouvrir avec Marculus** : un `.marsync` reçu (Bluetooth, gestionnaire de fichiers, courriel)
  s'ouvre directement dans Marculus, avec une boîte de confirmation avant la fusion (mission 016,
  PR #36). Comportement détaillé : spec § 8, `docs/specs/2026-06-21-marculus-v1-spec.md`.
- Partage **par contexte** d'un fichier `<contexte>-<opérateur>-<horodatage>.marsync`
  (Android share / Quick Share). Identité opérateur = UUID de l'appareil (ou nom saisi).
- Fusion par **union sur l'UUID** des tiges, idempotente ; conflit résolu en
  **« dernière écriture gagne »** via l'horodatage `modifie`.

### Internationalisation
- Français (défaut) et anglais, bascule de langue dans les Paramètres.

---

## Architecture

| Module    | Rôle |
|-----------|------|
| **`:core`** | Domaine Kotlin pur (testé JVM) : modèle, axe des classes, cubage (Schaeffer + EMERGE), analyse des hauteurs, grammaire et parseur de la dictée vocale. |
| **`:data`** | Persistance **Room** (journal `tige`, `contexte`, configs) + **DataStore** (réglages), `GpkgRepository`, sauvegarde/synchro JSON. |
| **`:app`**  | UI **Jetpack Compose / Material 3** : liste, création, feuille, carte (osmdroid), statut, paramètres. |

Pile technique (Kotlin, AGP, Compose, Room, osmdroid, Vosk, `terrain`…) : versions dans
[`gradle/libs.versions.toml`](gradle/libs.versions.toml), seule source ; minSdk 26 / compileSdk 36.

NMEA, NTRIP, géodésie (aires, point dans polygone) et projections viennent de la bibliothèque
commune [`terrain`](https://github.com/pobsteta/terrain) (`terrain-gnss`, paquets
`fr.nemeton.terrain.gnss` et `.geo`), la règle de fusion de la synchronisation
(`terrain-journal`, `fr.nemeton.terrain.journal.Fusion`) et la lecture des couches vecteur du
GeoPackage (`terrain-gpkg`, en SQL simple sur le SQLite d'Android ; Lambert-93, WGS 84 ou Web
Mercator — l'ortho tuilée reste lue par NGA geopackage-android) et les briques génériques de
la dictée (`terrain-voix` : push-to-talk, nombres, alphabet radio, grammaire fermée, vocabulaire
et installation du modèle Vosk) et les briques de la carte (`terrain-carte` : couches WMTS de la
Géoplateforme, attributions, échelle, grille Web Mercator). Bibliothèque utilisée par Marculus et
par Surculus (`terrain-voix` et `terrain-style` : `settings.gradle.kts` l. 20-21 et
`gradle/libs.versions.toml` l. 37-38 et 77-78 de Surculus, relevés le 2026-11-18) ; Groma doit
l'adopter (sa branche principale ne la déclare pas, non revérifié le 2026-11-18 ; à mettre à jour
quand Groma l'adopte). Le **style commun** (`terrain-style`, même version que les autres
modules `terrain`) donne le `ColorScheme` de Marculus, rôle par rôle
(`ui/theme/Theme.kt`, vérifié par `ThemeTest`). Publiée par tag sur JitPack ; version dans `gradle/libs.versions.toml`. Une correction de ces briques se fait là-bas.

---

## Déployer et publier

*Section ajoutée le 2026-10-24 (mission 014). Preuves : `.github/workflows/release.yml`, `.claude/test-command`.*

**Compiler et tester.** Le JRE système n'a pas `javac` : pointer `JAVA_HOME` sur un JDK 21 complet
(Adoptium 21, par exemple celui que Gradle télécharge dans `~/.gradle/jdks/`).

```bash
export JAVA_HOME=/chemin/vers/un/jdk-21
./gradlew :app:assembleDebug           # APK debug local
.claude/test-command                   # tests : :core:test :data:testDebugUnitTest :app:testDebugUnitTest
./gradlew :app:mergeReleaseResources   # avant de pousser des chaînes (apostrophes)
```

Rapport de couverture : `core/build/reports/jacoco/html/index.html`.

**Publier.** Jamais de push direct sur `main` : tout passe par une pull request. **Une fusion ne publie
rien** tant que `appVersionName` (`gradle.properties`) porte `.9000`. Pour publier, fusionner une PR qui pose
`AAAA.M.N` et l'entrée de `CHANGELOG.md` ; après CI verte, `release.yml` pose le tag et publie l'APK signé,
une seule fois. Puis une PR remet `AAAA.M.N.9000`. Règle complète : `CLAUDE.md`, « Versions et releases ».

**Installer sur un téléphone.** Le téléphone de Pascal tourne sur l'APK **release** signé par la CI.
Un build debug local ne s'installe pas par-dessus (signature différente, `versionCode` plus bas).

```bash
gh release download vAAAA.M.N -R pobsteta/marculus -p '*.apk'
adb install -r marculus-vAAAA.M.N-*.apk     # -r : mise à jour, données conservées
```

Sur le téléphone de Pascal : `adb install` et captures d'écran seulement, jamais de taps `adb`
à l'aveugle.

**Retour arrière.** Pas de désinstallation (elle efface les données) : annuler le commit fautif
par un *revert* sur une branche, PR, merge, puis publier une version corrigée comme ci-dessus.

**Clé de signature.** Elle vit dans les secrets de dépôt (voir « Signature des releases ») et dans
le fichier `marculus-release.keystore` à la racine, ignoré par git (`.gitignore` : `*.keystore`).
Empreinte SHA-256 du certificat des releases : `7b0f7fd14a6c51eae8dbf44ec14cb35a88cf1a6e053695686aca1cf024fb2efc`
(relevée sur l'APK v0.65.0, `apksigner verify --print-certs`). **Mots de passe et alias : non
retrouvés au 2026-10-24** (GitHub ne relit pas ses secrets). Sauvegarde hors de ce poste : **à
compléter par Pascal**.

---

## Versionnement & releases automatiques

La règle est dite une fois dans `CLAUDE.md`, « Versions et releases » (décision `docs/adr/0014-version-dans-le-depot.md`).
La décision de publier est prise par `.github/scripts/version-stable.sh`, testée par `test-version-stable.sh`.
Le `versionCode` Android reste le numéro d'exécution du workflow `release.yml` ; la publication échoue s'il ne
dépasse pas celui de la dernière APK publiée.

> **Secrets / prérequis** : `GITHUB_TOKEN` (fourni automatiquement) suffit pour les tags et
> releases. Le badge de couverture est généré et commité par la CI (aucun service externe requis).

### Signature des releases

L'APK release est signé avec une **clé stable** pour permettre les **mises à jour in-place**
(« Mettre à jour » sans désinstaller). La clé est fournie à la CI via 4 secrets de dépôt :

| Secret                      | Contenu                                  |
|-----------------------------|------------------------------------------|
| `RELEASE_KEYSTORE_BASE64`   | keystore (`.keystore`) encodé en base64  |
| `RELEASE_KEYSTORE_PASSWORD` | mot de passe du keystore                 |
| `RELEASE_KEY_ALIAS`         | alias de la clé                          |
| `RELEASE_KEY_PASSWORD`      | mot de passe de la clé                   |

Sans `RELEASE_KEYSTORE_BASE64`, `release.yml` s'arrête avant la construction et le tag : rien n'est publié.
En build local sans clé, l'APK retombe sur la **signature debug**
(les mises à jour ne fonctionnent qu'entre APK signés par la **même** clé). Le fichier `.keystore`
n'est **pas** versionné (cf. `.gitignore`) : le perdre rend toute future mise à jour impossible —
le sauvegarder hors dépôt.

### Fiche pour IzzyOnDroid (mission 035)

`fastlane/metadata/android/{fr-FR,en-US}/` : titre, descriptions courte (80 caractères au plus) et longue,
icône 512 × 512 et quatre captures (liste, feuille, par lot, carte), au format Fastlane que lit
[IzzyOnDroid](https://izzyondroid.org/docs/general/Fastlane/). Le test `FicheFastlaneTest` vérifie
présence et longueurs. Captures prises sur émulateur, avec des données d'exemple : à refaire quand
l'écran change.

---

## Site & documentation

- **Version et releases** : [page Releases](https://github.com/pobsteta/marculus/releases)
  (la source ; pas de numéro recopié ici). **Avancement** : [`pilotage/kanban.md`](pilotage/kanban.md).
- **Site GitHub Pages** : <https://pobsteta.github.io/marculus/> — page d'accueil + lien APK +
  **rapport de couverture HTML** (`/coverage/`), republié à chaque push par `pages.yml`.
- Spécification : [`docs/spec.md`](docs/spec.md) (consolidée le 2026-11-27) ; la spec de juin,
  [`docs/specs/2026-06-21-marculus-v1-spec.md`](docs/specs/2026-06-21-marculus-v1-spec.md), reste en historique.

> Pour activer la publication : **Settings → Pages → Source = GitHub Actions** (une fois).
> Note : GitHub Pages sur un dépôt **privé** nécessite un plan payant (Pro/Team).

---

## Licence

Copyright © 2026 Pascal Obstétar.

Marculus est un logiciel libre : vous pouvez le redistribuer et/ou le modifier selon les termes de
la **GNU General Public License version 3** (ou, à votre choix, toute version ultérieure) publiée
par la Free Software Foundation. Il est distribué **sans aucune garantie**. Voir [`LICENSE`](LICENSE).

Composants tiers : Vosk et le modèle vosk-model-small-fr-0.22 (Apache 2.0), osmdroid (Apache 2.0),
GeoPackage NGA (MIT) — licences compatibles avec la GPL-3.0. La police New Rocker (OFL-1.1, `google/fonts`)
sert seulement à générer l'icône (`app/icone/generer_icone.py`) : téléchargée par le script, non
versionnée, absente de l'APK.
