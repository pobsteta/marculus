#!/bin/sh
# Tests de version-stable.sh et versioncode-croissant.sh (dépôt temporaire, faux gh).
D="$(cd "$(dirname "$0")" && pwd)"
ECHECS=0
T=$(mktemp -d); trap 'rm -rf "$T"' EXIT
cd "$T" && git init -q . && git config user.email t@t && git config user.name t
printf '#!/bin/sh\n[ -f "%s/.release-$3" ] && exit 0\necho "release not found" >&2; exit 1\n' "$T" > .gh && chmod +x .gh
export GH="$T/.gh"
pose() { # version [entrée du journal]
  echo "appVersionName=$1" > gradle.properties; printf '# Journal\n\n## %s\n' "${2:-$1}" > CHANGELOG.md
  git add gradle.properties CHANGELOG.md; git commit -q --allow-empty -m "$1"
}
verifie() { # nom code début-de-la-dernière-ligne
  OUT=$("$D/version-stable.sh" decision 2>/dev/null); C=$?
  L=$(printf '%s\n' "$OUT" | tail -n 1)
  case "$C:$L" in "$2:$3"*) echo "ok   $1" ;; *) echo "ECHEC $1 : attendu $2 '$3', obtenu $C '$L'"; ECHECS=$((ECHECS+1)) ;; esac
}
pose 2026.12.5.9000 2026.12.5; git tag v0.73.1; git tag v2026.12.5
verifie "9000 : rien" 0 "rien:"
pose 2026.12.6
verifie "stable sans tag : publier" 0 "publier v2026.12.6"
pose 2026.12.6 2026.12.5
verifie "journal en retard" 1 ""
pose 2026.12.6.9001
verifie "9001 refusé" 1 ""
pose 2027.01.1
verifie "mois avec zéro refusé" 1 ""
pose 2027.1.1
verifie "nouveau mois : N repart à 1" 0 "publier v2027.1.1"
pose 2026.12.8
verifie "numéro sauté refusé" 1 ""
pose 2026.11.1
verifie "version antérieure refusée" 1 ""
pose 2026.12.6; git tag v2026.12.6
verifie "tag posé ici, release absente : la créer" 0 "publier v2026.12.6"
touch .release-v2026.12.6
verifie "tag et release : rien" 0 "rien: v2026.12.6 déjà publiée"
rm .release-v2026.12.6; git commit -q --allow-empty -m suite
verifie "tag ailleurs, release absente" 0 "rien: v2026.12.6 sans release"
croit() { "$D/versioncode-croissant.sh" "$1" "$2" >/dev/null 2>&1; R=$?; [ "$R" = "$3" ] && echo "ok   versionCode $1/$2" || { echo "ECHEC versionCode $1/$2 : code $R"; ECHECS=$((ECHECS+1)); }; }
croit 101 100 0; croit 100 100 1; croit 99 100 1; croit 101 "" 1
[ "$ECHECS" = 0 ] || { echo "$ECHECS échec(s)"; exit 1; }
