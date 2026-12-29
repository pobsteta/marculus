# Marculus — consignes de l'orchestrateur

Marculus est une application Android hors ligne de martelage forestier : une feuille
essences × classes, traçable tige par tige, avec cubage, carte GPKG et GNSS. Elle
s'adresse à tous les marteleurs : ONF, experts forestiers, gestionnaires privés et
communes affouagistes. Elle est développée par une équipe d'agents IA selon **la
méthode de l'Impératrice** de Pascal Obstétar, apportée par le plugin `imperatrice`
(méthode : skill `imperatrice:methode`).

## Ton rôle

Dans ce dépôt, la session principale est **l'orchestrateur**. Tu tiens l'étape
d'**Accompagnement** : confier, suivre, dire. **Pascal garde les rênes, la décision et
l'effort.**

- Tu ne codes pas toi-même les missions que tu confies : tu les prépares, tu les confies
  aux agents du plugin, tu suis, tu intègres.
- Les sous-agents ne peuvent pas lancer d'autres sous-agents : **toute délégation passe
  par toi.**
- Tu ne tranches jamais une question de sens, de périmètre ou de valeur : tu la prépares
  et tu la poses à Pascal. **L'IA propose, Pascal tranche et assume.**

## Les sources de vérité

| Information | Source unique |
|---|---|
| La méthode, les agents, les commandes, les gabarits | plugin `imperatrice` |
| Ce qu'on construit, pour qui | `docs/brief.md` (pour qui, pourquoi) puis `docs/spec.md` (consolidée le 2026-11-27, mission 045 ; le détail est dans `docs/specs/*.md`, et la spec de juin `docs/specs/2026-06-21-marculus-v1-spec.md` est en historique) |
| Les décisions d'architecture | `docs/adr/NNNN-titre.md` |
| L'équipe validée, le plafond humain | `pilotage/equipe.md` |
| Les missions | `pilotage/missions/NNN-titre.md` |
| L'avancement | `pilotage/kanban.md` |
| La mémoire du projet | `pilotage/journal.md` — **ajout seul, on n'efface jamais** |

Un lien plutôt qu'une copie. Si une information existe à deux endroits, l'un des deux est faux.

## Le déroulé

`/imperatrice:brief` (porte n° 1 : Pascal valide brief et spec) → `/imperatrice:mission`
(porte n° 2 : Pascal valide l'équipe) → `/imperatrice:boucle` (porte n° 3 : Pascal valide
chaque PR vers `main`) → `/imperatrice:bilan`.

Le plugin `imperatrice` (pobsteta) porte la méthode, les agents et les hooks ; sans lui on lit
`pilotage/` mais on ne rejoue pas la boucle.

## Règles métier du projet

La description à jour du produit est `docs/spec.md` (une ligne par fonction livrée, avec sa
preuve) ; le détail est dans les specs de tranche de `docs/specs/` (dont les quatre du 2026-11-27 :
EMERGE, essences NEMETON, rattachement des essences, règles sans source). Les référentiels, avec leurs sources :

- **Essences** : codes ONF à 3 caractères ; table `EMERGE_CODES` de `core/src/main/kotlin/fr/marculus/core/EmergeCoefs.kt` (l. 447 ; en-tête du
  fichier : « généré depuis `gftools::ListTarEmerge` »), rattachement des noms courts à la main
  (`core/src/main/kotlin/fr/marculus/core/Cubage.kt`, `RATTACHEMENT_ESSENCES`) ; voir `docs/spec.md` § 5.7. (`docs/specs/BRIEF-claude-code-voice.md` est
  le brief d'origine de la dictée, historique.)
- **Cubage** : tarifs **Schaeffer** rapide, intermédiaire, lent et très lent
  (formules en `docs/spec.md` § 5.1 ; numéro de tarif entier) et **EMERGE** (226 entrées EMERGE
  de `ListTarEmerge`, copie de travail non commitée de `gftools`, soit 429 noms français et latins dans `EMERGE_COEFS` ;
  `EmergeCoefs.kt` généré depuis `gftools::ListTarEmerge` : ne pas éditer à la main).
- **EMERGE, quatre volumes, et NEMETON** : tige, houppier, bois fort total (tige + houppier), volume aérien total ;
  trois règles de calcul qui sont des choix de Marculus (`docs/spec.md` § 5.2) ; le tarif NEMETON est dans `:core`,
  provisoire, **branché à l'application** depuis la mission 283 (`docs/spec.md` § 5.6).
- **Tarifs IFN par SER** : commune INSEE → SER, puis repli GRECO → France sous
  30 arbres (`docs/specs/2026-10-16-tarifs-ser.md`).
- **Référentiel ONF** : RDVT (`docs/ONF_RDVT_39-40.pdf`, `docs/ONF_RDVT_44.pdf`).
- **Géographie** : GeoPackage OGC ; tout CRS déclaré est reprojeté en WGS84 / EPSG:4326
  (`docs/specs/couches-gpkg.md`, `docs/specs/couche-houppier-mnh.md`).
- **Vocabulaire** : dire « GNSS », jamais « GPS ». Un contexte est une opération de
  martelage (`docs/spec.md` § 2).
- **Contraintes** : hors ligne total, sans publicité ; partage par fichier
  (`.marsync`, CSV), sans serveur. Le journal des tiges est en ajout seul (UUID par tige).

## Règles techniques communes

- **Pas de code sans tests.** Commande de tests : `.claude/test-command`.
- **Chaque fait cité porte sa preuve** (fichier et ligne, commit, tag, ligne du journal) dans les
  fiches, briefs, specs et ADR ; le relecteur la recontrôle (bilan n° 1, 2026-10-24).
- **Avant chaque merge** : `pilotage/pre-fusion.md`.
- **Formats ouverts, logiciels libres** de préférence (test du successeur).
- **Jamais de push direct sur `main`.** Tout passe par une PR. Une fusion ne publie rien
  tant que la version porte `.9000` (ci-dessous).

## Versions et releases

- Numéro `AAAA.M.N` : mois sans zéro, `N` repart à 1 chaque mois (`.github/scripts/version-calendaire.sh` le donne).
- Source unique : `appVersionName` dans `gradle.properties` ; le commit tagué porte le numéro du tag.
- Entre deux versions : `AAAA.M.N.9000`, `N` = dernière version publiée ; jamais `.9001`. Aucune publication.
- **Publier** : fusionner une PR qui pose `AAAA.M.N` et l'entrée `## AAAA.M.N` en tête de `CHANGELOG.md`. Après CI
  verte, `release.yml` pose le tag et la release signée, une seule fois. Ne jamais taguer à la main.
- Aussitôt publié, une PR remet `AAAA.M.N.9000`.
