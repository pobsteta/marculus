# Kanban de Marculus

> Cinq colonnes (fiche n° 8). Chaque carte porte l'Homme (qui), la Mission (quoi, quand,
> combien) et les Moyens (comment, où, avec qui), et renvoie à sa fiche dans
> `pilotage/missions/`. Elle note aussi depuis quel cycle de `/boucle` elle est dans sa
> colonne ; on change ce numéro chaque fois qu'elle change de colonne.
> **Une carte qui ne bouge pas est souvent la mauvaise nouvelle à dire tout de suite.**

**Dernier cycle :** 10 _(augmenté de 1 à la fin de chaque `/boucle`, même quand elle n'a
rien lancé. Une carte est immobile quand dernier cycle − N ≥ 2.)_

_Modèle de carte :_

```
- [NNN-titre](missions/NNN-titre.md) · depuis le cycle N
  - Homme : qui
  - Mission : quoi, quand, combien
  - Moyens : comment, où, avec qui
```

## Bac à sable

_Relevé du 2026-10-23 dans les boîtes de briefs (`~/dev/briefs/vers-marculus/` est vide ; le
travail en attente est arrivé par `~/dev/surculus/pilotage/briefs/vers-marculus/`) et dans la
spec, § 10. Pas encore de fiche de mission : elles viendront de `/imperatrice:mission`._

_Mise à jour du 2026-11-27 (mission 045 ; corrige, sans l'effacer, le relevé ci-dessus, « vide » en date du 2026-10-23) :_
_`~/dev/briefs/vers-marculus/` contenait 4 briefs en attente depuis le 2026-11-20 et le 2026-11-24 (journal l. 399) ; chacun_
_porte maintenant en tête une ligne « vu le 2026-11-27 par Marculus » : le badge « méthode » est traité (README) et son brief_
_déplacé dans `~/dev/briefs/traites/` ; le titre des releases est traité (mission 047, PR #96) ; les deux briefs de `terrain` sont_
_portés par la carte « Monter `terrain` » ci-dessous. La spec est `docs/spec.md` : « spec § 10 » dans les cartes ci-dessous se_
_lit `docs/spec.md` § 15 (reste à faire)._

- Lire l'échelon **forêt** de `tarifsProposes` (lots Nemeton) : il prime sur la table
  embarquée, tout autre niveau est ignoré · décision de Pascal du 2026-10-23 · réponse à
  nemetonshiny : `~/dev/briefs/vers-nemetonshiny/2026-10-23-marculus-tarifs-proposes-niveau-foret.md`
  (§ 4 : combien d'essences atteignent la forêt ?) · depuis le cycle 0
- Recettes terrain : affouage, dictée (7 cas, bruit, gants) · spec § 10 · depuis le cycle 0
- `web/index.html` l. 44 (`sort=semver`) et spec l. 305 (« releases SemVer ») à aligner sur les versions calendaires ; tag sans release si le build échoue après l'envoi du tag (défaut hérité : supprimer le tag puis relancer) · relecteur de la 036, 2026-11-11 · depuis le cycle 8
  - _Ajout du 2026-11-27 (045) : la spec de juin porte maintenant un erratum daté sur les « releases SemVer » (`docs/specs/2026-06-21-marculus-v1-spec.md` § 9) et `docs/spec.md` § 13 dit les versions calendaires ; `web/index.html` l. 44 (`sort=semver`) relu à `a215c0a` : toujours là, non corrigé._
- Captures de la fiche IzzyOnDroid à refaire avec un chantier d'exemple (barre de titre coupée sur la liste et la carte, carte sans parcelles, badge « Sans position » sur la feuille) · décision de Pascal du 2026-11-11 · depuis le cycle 8
- Traçabilité des hauteurs estimées (MNH) contre mesurées · spec § 10 · depuis le cycle 0
- [006](missions/006-theme-terrain-style.md) · **suspendue** jusqu'à `terrain-style` v0.6.1 (ADR 0005 ; décision de Pascal du 2026-11-10, journal) : adopter la palette `terrain-style` = couleurs actuelles, sans changement visible · depuis le cycle 7
- Champ « % houpp. » à 2 décimales, ligne de source à 1 (« 7,41 » / « 7,4 % ») ; coefficient de forme encore « 0.5 » en français · décision de Pascal du 2026-11-10 : au bac à sable · depuis le cycle 8
- Release en double possible si l'on relance la CI d'un ancien commit suivi de pilotage seul (même code, jamais moins ; relecteur de la 031) · depuis le cycle 8
- GitHub Actions n'a pas déclenché la CI de la PR #67 ni du push fe01907 (2026-11-10) : à surveiller · depuis le cycle 8
- ~~Statut dit combien de tiges EMERGE n'ont pas de volume faute de hauteur~~ : fait par la PR #103 (mission 283, fusionnée le 2026-12-19)
- Brancher NEMETON dans l'application (tarif d'un contexte, écran Statut, exports, lots d'affouage), à partir du moteur (039) et de la table des essences décidée (037) · questions de sens à Pascal : volumes montrés quand une sortie manque (pas de bois fort tige des feuillus, pas de bois fort total des résineux), parts tige / houppier d'un lot, mention « provisoire », « hauteur impossible » à l'écran ; ADR 0011 ; « À propos » : citer la source d'EMERGE (Deleuze et al. 2014) et le tarif NEMETON (version du paquet, « provisoire ») — absentes en v2026.11.5, capture du 2026-11-27, décision de Pascal du 2026-11-27 · depuis le cycle 9
- Brief vers `nemeton` : son port R (`~/dev/nemeton/R/ifn_tarifs.R` l. 131 et l. 140) copie les règles 1,4 m et 0,95 → 0,8 de Marculus ; à écrire après la fusion de 042 · depuis le cycle 10
- EMERGE : volume aérien total négatif pour les perches très élancées (hêtre C 10 cm, H 45 m : −0,00488 m³ ; terme c·H/c13 de formTot, pas la règle 2) · testeur de la 041, 2026-11-27 · depuis le cycle 10
- Monter `terrain` en v2026.11.2 · mission 369, PR ouverte, à relire ; reste l'essai sur le téléphone (NTRIP, dictée, installation du modèle) · briefs `~/dev/briefs/vers-marculus/2026-11-20-terrain-*.md` · depuis le cycle 10
  - _Ajout du 2026-11-27 (045), question pour Pascal, **non tranchée** : le brief `~/dev/briefs/vers-marculus/2026-11-20-terrain-version-calendaire.md` annonce pour `terrain` la notation `vAAAA.M.N` de la plateforme (mois sans zéro, `v2026.11.1`), alors que Marculus écrit `vAAAA.MM.N` (mois sur deux chiffres, `.github/scripts/version-calendaire.sh` l. 1-12, ADR 0013). Les deux coïncident d'octobre à décembre et diffèrent de janvier à septembre (`v2027.1.1` contre `v2027.01.1`) : laquelle Marculus garde-t-il ?_
  - _Ajout du 2026-11-27 : tranché par Pascal, « On reste sur le mois sur 2 caractères » : Marculus garde `vAAAA.MM.N` (ADR 0013)._
  - _Note du 2026-12-30 (mission 398) : remplacé, le mois s'écrit sans zéro, `vAAAA.M.N` (ADR 0014, `docs/adr/0014-version-dans-le-depot.md`)._
- Synchro réseau, foncier structuré, bouton Flic 2 · spec § 10 · hors périmètre actuel

## Validé


## Planifié





- Couleurs écrites en dur hors du thème (19 `Color(0x…)`) : à passer aux jetons ou à `reussi`/`alerte` · décision de Pascal du 2026-10-24 : hors de 006 · essai au soleil clos le 2026-10-24 (thèmes actuels conformes) : la carte attend la palette `terrain-style` · depuis le cycle 1

## Terminé

- 289 (mission de nemetonplateforme) · « % houppier » masqué en EMERGE comme en NEMETON
  - Homme : dev (sonnet), donner
  - Livré : PR vers `main` en relecture (fusion par l'orchestrateur) ; preuve `LotEssenceTest`
- 284 (mission de nemetonplateforme) · suites NEMETON : pluriels, « % houppier », format 11, classe hors grille, voix
  - Homme : dev (sonnet), donner
  - Livré : PR vers `main` en relecture (fusion par l'orchestrateur, sur délégation de Pascal) ; preuve `NemetonSuitesTest`

- 283 (mission de nemetonplateforme, temps 2) · NEMETON à l'écran, aux lots et aux exports
  - Homme : dev (sonnet), donner ; captures du Statut par l'orchestrateur
  - Mission : décisions de Pascal du 2026-12-18 (sortie absente, lots T/H, provisoire, refus) et du 2026-12-19 (tige sans hauteur, lignes générales masquées en tout NEMETON)
  - Livré : PR #103 fusionnée le 2026-12-19 (c3331ad) sur délégation de Pascal, release v2026.12.2 installée sur le téléphone le 2026-12-19 (avertissements de refus et hors domaine vus sur l'appareil) ; brief vers nemetonshiny (CSV format 10)
  - Reste (cartes) : sorties par arbre à exporter ? ; classe hors grille acceptée à la saisie libre ; avertir sur une hauteur MNH ? ; avertissement dit à voix haute ? ; « sur 1 tiges » ; champ « % houppier » affiché pour NEMETON ; contexte verrouillé impossible à supprimer après remise à zéro


- [044](missions/044-regle-source-relue.md) · [045](missions/045-spec-consolidee.md) · [046](missions/046-adr-nemeton-emerge-versions.md) · [047](missions/047-titre-release-sans-nom.md) · depuis le cycle 10 (bilan n° 3)
  - Homme : archiviste ×3 (sonnet), dev (sonnet)
  - Mission : règle de preuve, `docs/spec.md` consolidée, ADR 0011-0013, titre des releases
  - Livré : PR #97 (044), #98 (046), #96 (047, release v2026.11.7 titrée sans « Marculus »), #100 (045, afca80e) fusionnées le 2026-11-27/28 sur accord de Pascal ; brief vers la méthode déposé
- [041](missions/041-tests-plafond-fct-emerge.md) + [042](missions/042-plafond-fct-emerge.md) · depuis le cycle 10
  - Homme : testeur (sonnet) puis dev (sonnet), donner
  - Mission : EMERGE, plafond continu `min(fct, 0,95)` (provisoire) au lieu de 0,8 ; règles 1 et 3 gardées
  - Livré : PR #90 fusionnée le 2026-11-27 (795079e) sur accord de Pascal, release v2026.11.6 ; relecteur « prêt avec réserves », contrôle terrain corrigé (C 25 à H 18 puis H 19)
- [043](missions/043-brief-tarif-nemeton.md) · depuis le cycle 10
  - Homme : archiviste (sonnet), donner
  - Mission : brief vers `tarif-nemeton` (refus des entrées impossibles, repli D5 à confirmer)
  - Livré : déposé le 2026-11-27 dans `~/dev/briefs/vers-tarif-nemeton/` (boîte créée) après 2 allers-retours et l'accord de Pascal ; réponse attendue

- [037](missions/037-essences-nemeton.md) · depuis le cycle 9
  - Homme : acquereur (sonnet), donner
  - Mission : table de revue essences de Marculus → codes IFN pour NEMETON
  - Livré : PR #85 fusionnée le 2026-11-27 (04c5bf2), 11 lignes ouvertes tranchées par Pascal une à une
- [038](missions/038-tests-nemeton.md) + [039](missions/039-moteur-nemeton.md) · depuis le cycle 9
  - Homme : testeur (sonnet) puis dev (opus, plan d'abord), donner
  - Mission : moteur NEMETON dans `:core`, 1 032 sorties du jeu de contrôle recalculées
  - Livré : PR #87 fusionnée le 2026-11-27 (79d2f22) ; tolérance max(1e-6 relatif, 5e-9 absolu) et refus des entrées impossibles décidés par Pascal ; pas encore branché à l'écran
- [040](missions/040-emerge-points-secondaires.md) · depuis le cycle 9
  - Homme : acquereur (sonnet), donner
  - Mission : sources des trois règles EMERGE sans source
  - Livré : PR #86 fusionnée le 2026-11-27, avec l'erratum du relecteur (3 allers-retours) ; règle 0,95 → 0,8 sans source connue (Pascal ne sait pas d'où elle vient)

- [036](missions/036-version-calendaire.md) · depuis le cycle 8
  - Homme : dev (sonnet), lâcher
  - Mission : versions calendaires `vAAAA.MM.N`, compteur par mois, comme nemeton
  - Moyens : `.github/scripts/version-calendaire.sh` et ses 13 tests, branché dans `release.yml`
  - Livré : PR #77 fusionnée (a28dc2d), v2026.11.1 (tag annoté sur a28dc2d), installée sur le téléphone
- [035](missions/035-fiche-izzyondroid.md) · depuis le cycle 8
  - Homme : afficheur (sonnet), appuyer
  - Mission : fiche Fastlane (fr-FR, en-US) pour la demande d'inclusion sur IzzyOnDroid
  - Moyens : émulateur, pages d'IzzyOnDroid, test `FicheFastlaneTest`
  - Livré : PR #73 fusionnée (2afeef7), v0.73.3 (APK inchangé, fiche dans le tag) ; demande sur Codeberg à ouvrir par Pascal

- [034](missions/034-virgule-decimale.md) · depuis le cycle 8
  - Homme : afficheur (sonnet), appuyer
  - Mission : virgule décimale dans « % houpp. » en français
  - Moyens : formatage et lecture du champ, captures avant relecture
  - Livré : PR #69 fusionnée (ad3103d), v0.73.2

- [033](missions/033-tige-au-singulier.md) · depuis le cycle 8
  - Homme : afficheur (sonnet), appuyer
  - Mission : « 1 tige », « 1 essence » au singulier sur la carte de la liste
  - Moyens : `plurals` FR/EN, captures avant relecture
  - Livré : PR #68 fusionnée (b7aafc8), v0.73.1

- [031](missions/031-release-tete-de-main.md) · depuis le cycle 8
  - Homme : dev (sonnet), lâcher
  - Mission : pas de version si le commit n'est plus la tête de `main`, ni pour des tests seuls
  - Moyens : `release-necessaire.sh` et ses tests, `release.yml`
  - Livré : PR #67 fusionnée (fe01907), lâchée ; publiée avec la 033 en v0.73.1

- [030](missions/030-tarif-ifn-autres-feuillus-resineux.md) · depuis le cycle 8
  - Homme : testeur puis dev (sonnet), appuyer
  - Mission : proposition IFN pour « Autres feuillus » / « Autres résineux » = moyenne pondérée des feuillus / résineux de la SER hors essences du contexte ; lignes négatives écartées
  - Moyens : `TarifsIfn`, table embarquée, note 029
  - Livré : PR #62 fusionnée le 2026-11-10 (609910f), v0.73.0, vu sur le téléphone par Pascal

- [029](missions/029-ifn-autres-feuillus-resineux.md) · depuis le cycle 8
  - Homme : acquéreur (sonnet), appuyer
  - Mission : que valent les codes IFN `29AF` et `68CE`, pour une proposition de tarif aux « Autres feuillus » et « Autres résineux »
  - Moyens : `tarifs_ser.csv`, spec des tarifs SER, sources IGN ; note dans `docs/sources/`
  - Livré : PR #57 (1cd8a7f), note `docs/sources/2026-11-10-ifn-29AF-68CE.md` ; décision de Pascal : pas de lien, mission 030

- [028](missions/028-doc-lot-par-essence.md) · depuis le cycle 8
  - Homme : archiviste (sonnet), appuyer, plan d'abord
  - Mission : la règle écrite une fois (spec affouage, ADR 0009, format 8), brief à nemetonshiny
  - Moyens : `docs/`, `~/dev/briefs/vers-nemetonshiny/` ; après 026 et 027
  - Livré : PR #61 fusionnée le 2026-11-10 (0904b94), ADR 0009, brief à nemetonshiny

- [027](missions/027-cases-tige-houppier-ecran.md) · depuis le cycle 8
  - Homme : afficheur (sonnet), appuyer
  - Mission : les deux cases par essence à l'écran du contexte quand « Affouage » est coché
  - Moyens : `CreationContexteScreen.kt`, captures avant relecture ; après la 026
  - Livré : PR #60 fusionnée le 2026-11-10 (85030ff), avec la 026

- [026](missions/026-lot-tige-houppier-par-essence.md) · depuis le cycle 8
  - Homme : testeur (sonnet) puis dev (opus), tenir
  - Mission : le lot d'affouage compte les parties cochées (tige, houppier) de chaque essence ; défaut les deux cochées
  - Moyens : `:core`, `:data` (migration 17 → 18), `.marsync`, CSV format 8 ; plan du dev validé par Pascal
  - Livré : PR #58 fusionnée le 2026-11-10 (07b5870), v0.72.0 avec la 027, vu sur le téléphone par Pascal

- [025](missions/025-egalite-des-totaux.md) · depuis le cycle 7
  - Homme : testeur (sonnet), lâcher
  - Mission : un test qui échoue si deux écrans ou CSV donnent des totaux différents pour un même journal
  - Moyens : 18 tests (15 `:core`, 3 `:data`), 8 journaux, 3 contextes ; 3 exceptions décidées (la 3e, l'orpheline hors Par lot, par Pascal le 2026-11-10) ; relecteur prêt (4 règles divergentes réintroduites → rouge)
  - Livré : PR #55 fusionnée le 2026-11-10 (7f66180) par l'orchestrateur (genre lâché), v0.70.5 (même APK que v0.70.4)

- [024](missions/024-archivage-016-023.md) · depuis le cycle 7
  - Homme : archiviste (sonnet), appuyer, plan d'abord
  - Mission : spec et README à jour du livré 016-023 avec preuves, ADR 0007 et 0008, Redite vides, état de la 006
  - Moyens : spec v1 § 6, § 7, § 8, spec affouage, README, ADR 0001/0007/0008, 5 Redite ; 3 tours de relecture (prêt sur a1d6082)
  - Livré : PR #56, fusionnée par Pascal

- [023](missions/023-release-sans-pilotage.md) · depuis le cycle 6
  - Homme : dev (sonnet), lâcher
  - Mission : pas de release quand rien de l'APK n'a changé depuis la dernière (comparer au dernier tag)
  - Moyens : `release.yml`, script de décision testé, historique des tags
  - Livré : PR #51 fusionnée le 2026-11-10 (f440e2c) par l'orchestrateur (genre lâché), v0.70.4

- [022](missions/022-une-regle-annulation.md) · depuis le cycle 6
  - Homme : testeur puis dev (sonnet), appuyer
  - Mission : `VolumesMartelage.totaux` part de `JournalNet.tiges`, une seule règle d'annulation, aucun résultat changé
  - Moyens : `:core` ; tests 2d94c5b (16, verts), dev d381c40 (`VolumesMartelage` sur `JournalNet`) ; extension à `AffouageLots.etat` (tests d6d4f75, dev 0109aa8) ; relecteur prêt
  - Livré : PR #49 fusionnée le 2026-11-10 (76bd939) par l'orchestrateur (genre lâché), v0.70.2

- [021](missions/021-volume-sans-position.md) · depuis le cycle 6
  - Homme : afficheur (sonnet), appuyer
  - Mission : volume des tiges sans position sur la ligne « sans position » de Par parcelle
  - Moyens : `ParParcelle.volumesSansPosition` (c924db7) ; part de main après la fusion de la #43
  - Livré : PR #46 fusionnée le 2026-11-10 (a800bb8)

- [020](missions/020-onglets-statut-sans-coupure.md) · depuis le cycle 6
  - Homme : afficheur (sonnet), appuyer
  - Mission : onglets de Statut / historique sans mot coupé (360 dp, police 1,0 et 1,3)
  - Moyens : rangée d'onglets de `StatutHistoriqueScreen.kt`, émulateur à 450 dpi
  - Livré : PR #44 fusionnée le 2026-11-10 (02fc671)

- [019](missions/019-parcelle-tiges-nettes.md) · depuis le cycle 6
  - Homme : testeur puis dev (sonnet), appuyer
  - Mission : « Par parcelle » et le CSV foncier retirent les tiges annulées (`JournalNet.tiges`)
  - Moyens : `StatutHistoriqueScreen.kt`, tests 90fce2a, dev c4de624 + c924db7 ; relecteur prêt ; PR #43
  - Livré : PR #43 fusionnée le 2026-11-10 (53e446c)

- [018](missions/018-liste-tiges-nettes.md) · depuis le cycle 6
  - Homme : testeur puis dev (sonnet), appuyer
  - Mission : la liste des contextes affiche le nombre net de tiges, comme Statut
  - Moyens : `Daos.kt`, `ResumeContexte`, tests bf65185, dev df418c8 + 692329c ; relecteur prêt ; PR #42
  - Livré : PR #42 fusionnée le 2026-11-10 (07a2245)

- [017](missions/017-steres-statut-historique.md) · depuis le cycle 5
  - Homme : testeur puis afficheur (sonnet), appuyer
  - Mission : stères « m³ (st) » à 2 décimales dans les 4 onglets de Statut / historique et au CSV du bilan par lot (affouage à maximum renseigné) ; en-tête « Houppier » sans coupure
  - Moyens : `Steres.kt`, `StatutHistoriqueScreen.kt`, `ExportBilanLots.kt`, émulateur
  - Livré : PR #35 fusionnée le 2026-11-09 (0130bd6), v0.67.0, vérifiée sur le téléphone de Pascal

- [016](missions/016-ouvrir-avec-marculus.md) · depuis le cycle 5
  - Homme : testeur, dev, afficheur (sonnet), appuyer
  - Mission : « Ouvrir avec » / « Partager » → Marculus fusionne un `.marsync` après une confirmation qui dit quoi (contexte, tiges nettes, opérateur) ; une seule instance (`singleTask`)
  - Moyens : manifeste, `MainActivity`, `FichierMarsync`, `ReceptionMarsync`, émulateur
  - Livré : PR #36 fusionnée le 2026-11-09 (dbad43c), v0.68.0 ; essai A → B fait le 2026-11-10 (téléphone → émulateur, v0.70.5), confirmé par Pascal

- [015](missions/015-release-apres-tests.md) · depuis le cycle 4
  - Homme : dev (sonnet), appuyer
  - Mission : la release attend les tests verts de `main`
  - Moyens : `release.yml`, `ci.yml`
  - Livré : PR #27 fusionnée le 2026-10-24, release v0.65.6 après CI verte

- [013](missions/013-test-migration-theme.md) · depuis le cycle 4
  - Homme : testeur (sonnet), appuyer
  - Mission : test de la reprise de l'ancienne clé `theme_sombre`
  - Moyens : `data/src/test/`, une PR
  - Livré : PR #25 fusionnée le 2026-10-24

- [014](missions/014-docs-a-jour.md) · depuis le cycle 4
  - Homme : archiviste (sonnet), appuyer
  - Mission : README « Déployer et publier », brief à jour, ligne du plugin dans CLAUDE.md
  - Moyens : README, `docs/brief.md`, `release.yml`
  - Livré : PR #23 fusionnée le 2026-10-24

- [012](missions/012-adr-decisions.md) · depuis le cycle 4
  - Homme : archiviste (sonnet), appuyer
  - Mission : ADR 0001 à 0006 des décisions déjà prises
  - Moyens : journal, specs, gabarit `adr-france.md`
  - Livré : PR #24 fusionnée le 2026-10-24

- [011](missions/011-theme-liste-deroulante.md) · depuis le cycle 3
  - Homme : dev (sonnet), appuyer, sans testeur
  - Mission : choix du thème en liste déroulante, choix courant coché
  - Livré : PR #20 fusionnée le 2026-10-24, release v0.65.0

- [010](missions/010-numero-hors-schaeffer.md) · depuis le cycle 3
  - Homme : dev (sonnet), appuyer
  - Mission : numéro à 0 hors Schaeffer à l'enregistrement, à l'import et à l'export
  - Moyens : `Modeles.kt`, `ExportCsv.kt`, `CreationContexteScreen.kt`, `SauvegardeRepository.kt`
  - Livré : PR #18 fusionnée le 2026-10-24, release v0.64.9

- [009](missions/009-test-numero-hors-schaeffer.md) · depuis le cycle 3
  - Homme : testeur (sonnet), appuyer
  - Mission : tests du numéro de tarif à 0 hors Schaeffer (modèle et CSV)
  - Moyens : `:core:test`, une PR commune avec 010
  - Livré : PR #18 fusionnée le 2026-10-24, release v0.64.9

- [003](missions/003-spec-a-jour.md) · depuis le cycle 3
  - Homme : archiviste (sonnet), appuyer, plan d'abord
  - Mission : remettre la spec v1 à jour du livré (v0.63.6)
  - Moyens : `docs/specs/`, preuves par commit ou release, une PR
  - Livré : PR #17 fusionnée le 2026-10-24

- [008](missions/008-choix-theme.md) · depuis le cycle 3
  - Homme : dev (sonnet), appuyer
  - Mission : remplacer la case « Thème sombre » par Système / Clair / Sombre
  - Moyens : `Reglages.kt`, `ReglagesRepository.kt`, `ParametresScreen.kt`, `MainActivity.kt`
  - Livré : PR #15 fusionnée le 2026-10-24, release v0.64.6

- [007](missions/007-test-choix-theme.md) · depuis le cycle 3
  - Homme : testeur (sonnet), appuyer
  - Mission : tests du choix du thème Système / Clair / Sombre
  - Moyens : `:core:test`, une PR commune avec 008
  - Livré : PR #15 fusionnée le 2026-10-24, release v0.64.6



- [004](missions/004-brief-formats-6-7.md) · depuis le cycle 1
  - Homme : archiviste (sonnet), appuyer, brouillon relu
  - Mission : brief à `nemetonshiny` sur `FormatCsv;6` et `;7`
  - Moyens : `ExportCsv.kt` et ses tests ; dépôt par l'orchestrateur après accord de Pascal, pas de PR
  - Livré : déposé dans `~/dev/briefs/vers-nemetonshiny/2026-10-24-marculus-csv-formats-6-7.md` le 2026-10-24

- [002](missions/002-readme-terrain.md) · depuis le cycle 1
  - Homme : archiviste (sonnet), appuyer
  - Mission : README : ne nommer comme utilisateurs de `terrain` que les applications qui la déclarent
  - Moyens : `README.md` + statut en tête du brief Surculus, une PR
  - Livré : PR #8 fusionnée le 2026-10-24

- [001](missions/001-ci-tests-data.md) · depuis le cycle 1
  - Homme : dev (sonnet), appuyer
  - Mission : faire lancer par la CI les tests JVM de `:data`
  - Moyens : `.github/workflows/ci.yml`, une PR
  - Livré : PR #7 fusionnée le 2026-10-24

## Abandonné

- [032](missions/032-proposition-au-changement-de-tarif.md) · depuis le cycle 8
  - Homme : testeur puis dev (sonnet), appuyer
  - Mission : choisir ou changer le tarif après la commune propose le numéro IFN (défaut à reproduire d'abord)
  - Moyens : `CreationContexteScreen.kt`, émulateur (seul agent d'écran)
  - Close le 2026-11-10 : défaut non reproduit à l'émulateur, décision de Pascal (« Clore, non reproduit »)

_Avec la raison, en une ligne._

- [005](missions/005-test-theme-terrain-style.md) · depuis le cycle 2
  - Homme : testeur (sonnet), appuyer
  - Mission : test d'égalité des `ColorScheme` clair et sombre avec `terrain-style` v0.6.0
  - Moyens : JitPack, `~/dev/terrain/terrain-style/`, une PR commune avec 006
  - Raison : test retiré avec le revert de #9 (#12) ; à réécrire avec 006 quand la v0.6.1 sera là

## Livraisons

_Une ligne par cycle, ajoutée sous la précédente à la fin de chaque `/boucle`, et une
par `/bilan` : la livraison que Pascal a retenue, pour qui, et ce qu'elle apporte de plus
que la précédente du même rythme. Un cycle sans livraison neuve livre sa mauvaise
nouvelle, car
« une mauvaise nouvelle est une livraison sur laquelle on apprend » (Pascal) : on
l'inscrit avec ce qu'elle nous apprend._

```
- cycle N · livraison · pour qui · ce qu'elle apporte de plus que la précédente
- cycle N · mauvaise nouvelle : … · pour qui · ce qu'elle nous apprend
- bilan du AAAA-MM-JJ · livraison · pour qui · ce qu'elle apporte de plus que la précédente
- bilan du AAAA-MM-JJ · mauvaise nouvelle : … · pour qui · ce qu'elle nous apprend
```

- cycle 1 · contrat des CSV `FormatCsv;6` et `;7` (brief du 2026-10-24) · pour nemetonshiny, consommateur des données · première description de ces formats envoyée ; rien de neuf pour les marteleurs sur le téléphone
- cycle 2 · Marculus v0.64.0 : thème aux jetons de `terrain-style` (texte 7:1, mêmes couleurs que Surculus et Groma) · pour les marteleurs · première livraison sur le téléphone depuis la méthode ; à juger au soleil le 2026-10-30 (proposée par l’orchestrateur)
- cycle 2 · mauvaise nouvelle : le thème `terrain-style` v0.6.0 efface le vert (vu par Pascal sur le téléphone), annulé en v0.64.2 · pour les marteleurs · un test d'égalité ne voit pas la couleur : le nuancier se montre à Pascal avant de publier, et l'aspect se juge à l'écran avant la fusion
- cycle 3 · Marculus v0.64.6 : choix du thème Système / Clair / Sombre · pour les marteleurs · le thème clair au soleil même sur un téléphone en sombre (proposée par l’orchestrateur)
- cycle 3 · Marculus v0.64.9 et v0.65.0 : CSV sans faux numéro de tarif (`EMERGE:0`), thème en liste déroulante · pour nemetonshiny et les marteleurs · données justes en aval ; v0.65.0 jugée « parfaite » au soleil par Pascal
- bilan du 2026-10-24 · Marculus v0.65.0 lisible au soleil (clair et sombre vérifiés par Pascal), unité du lot lisible en portrait, thème en deux appuis ; contrat des formats 6-7 et CSV justes · pour les marteleurs et nemetonshiny · premier bilan : pas de livraison de bilan antérieure
- cycle 5 · Marculus v0.68.0 : « Ouvrir avec » / « Partager » → fusion d'un `.marsync` d'un appui, après confirmation (contexte, tiges nettes, opérateur) ; stères « m³ (st) » dans Statut / historique et le CSV du bilan par lot · pour les marteleurs d'affouage et les équipes à plusieurs opérateurs · première livraison qui change le travail à plusieurs sur le terrain (le cycle 3 changeait l'aspect) ; retenue par Pascal
- cycle 6 · Marculus v0.70.0 (et v0.70.2, sans changement visible) : mêmes nombres de tiges et mêmes volumes sur la liste des contextes, Statut, Par lot, Par parcelle et le CSV foncier malgré les annulations ; onglets lisibles sur le téléphone ; volume des tiges sans position · pour les marteleurs, d'affouage surtout · premiers chiffres cohérents d'un écran à l'autre (le cycle 5 changeait le travail à plusieurs) ; une seule règle d'annulation dans le code ; plus de version sans changement de l'application (023) ; retenue par Pascal (« clos le cycle 6 »)
- bilan du 2026-11-10 · Marculus v0.70.4 : fusion d'un `.marsync` d'un appui après confirmation, stères dans Statut / historique, mêmes nombres de tiges et mêmes volumes sur tous les écrans et CSV malgré les annulations · pour les marteleurs d'affouage et les équipes à plusieurs opérateurs · le bilan n° 1 changeait l'aspect (lisible au soleil), celui-ci change le travail à plusieurs et la confiance dans les chiffres ; retenue par Pascal (« je valide »)
- cycle 7 · mauvaise nouvelle : rien de neuf en main pour un bénéficiaire du brief ; v0.70.5 est le même APK que v0.70.4 · pour les marteleurs d'affouage et les propriétaires · la CI tient maintenant l'égalité des totaux livrée au cycle 6 (025) et un successeur peut reprendre la doc (024), mais deux cycles de consolidation d'affilée sont la limite : le cycle 8 sort une carte du bac à sable vers le terrain, à partir de la phrase du problème du produit dans `docs/brief.md` ; lecture acceptée par Pascal (« j'accepte »)
- cycle 8 · Marculus v0.72.0 → v0.73.2 : le lot d'affouage compte les parties cochées T et H de chaque essence ; proposition IFN pour Autres feuillus et Autres résineux ; « 1 tige » au singulier et virgule décimale ; plus de version fantôme (tests seuls, commit dépassé) · pour les marteleurs d'affouage et les communes · le cycle 7 n'avait rien livré en main ; celui-ci rend le partage du lot réglable par la commune et propose un tarif pour toutes les essences ; retenue par Pascal (« D'accord »)
- cycle 9 · Marculus v2026.11.5 : moteur NEMETON 0.2.2-provisoire embarqué dans `:core`, prouvé sur les 1 032 sorties du jeu de contrôle, et table des essences de Marculus → codes IFN décidée ligne à ligne · pour Pascal, porteur du tarif NEMETON · premier calcul NEMETON dans Marculus (le cycle 8 livrait le lot d'affouage par parties) ; rien de visible pour les marteleurs dans ce cycle : leur seule nouveauté du jour, les quatre volumes EMERGE (v2026.11.4), vient d'une session hors boucle ; retenue par Pascal (« je valide »)
- cycle 10 · v2026.11.6 · marteleurs qui cubent en EMERGE · le volume de tige des perches et tiges minces ne fait plus de saut quand l'arbre grandit (plafond continu 0,95 provisoire au lieu de 0,8) ; phrase ajoutée en tête de la note de version
- bilan du 2026-11-27 · Marculus v2026.11.6 : lot d'affouage par parties cochées (tige, houppier) de chaque essence, tarif proposé pour toutes les essences (IFN Autres feuillus / résineux), quatre volumes EMERGE et tige des perches sans saut · pour les marteleurs d'affouage, les communes et les marteleurs en EMERGE · le bilan n° 2 rendait les chiffres sûrs à plusieurs ; celui-ci rend le partage du lot réglable et le cubage complet sur toutes les essences ; retenue par Pascal (« Oui »)
