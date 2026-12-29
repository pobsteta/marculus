# ADR 0014 — La version est écrite dans le dépôt ; une fusion ne publie que sur version stable

- **Date :** 2026-12-30 · **Statut :** acceptée (mission 398, validée par Pascal le 2026-12-29, fiche de l'orchestrateur de nemetonplateforme)
- **Remplace :** l'ADR 0008 (release conditionnelle) et, dans l'ADR 0013, le calcul du numéro par la CI et le mois sur deux chiffres.

## Décision

La règle de `CLAUDE.md`, « Versions et releases » (celle de `nemeton`). Source : `appVersionName` de `gradle.properties`.

## Pourquoi

Chaque fusion touchant l'application publiait seule (`release.yml` avant la mission 398). On publie désormais quand on le décide,
et le commit tagué porte son numéro.

## Choix

- `versionCode` reste `github.run_number` de `release.yml` (ne pas renommer ni recréer ce workflow) ; contrôlé contre la dernière APK.
- La décision porte sur le commit testé, même si `main` a avancé : remettre `.9000` pendant la CI ne perd pas la version.
- Une version qui n'est pas la suivante de son mois, ou antérieure à la dernière publiée, fait échouer la publication.
