#!/bin/sh
# Mission 398 : règle de version « comme nemeton ». Source unique : appVersionName de gradle.properties.
#   version-stable.sh controle             (arbre courant : forme du numéro et journal ; code 1 si faux)
#   version-stable.sh decision [COMMIT]    (dernière ligne : « publier vAAAA.M.N » ou « rien: <raison> »)
# decision : code 1 si la version stable est incohérente. GH remplace « gh » dans les tests.
DIR="$(cd "$(dirname "$0")" && pwd)"
GH="${GH:-gh}"
FORME='20[0-9][0-9]\.([1-9]|1[0-2])\.[1-9][0-9]*'
refus() { echo "::error::$*" >&2; exit 1; }
lit() { if [ -n "$REF" ]; then git show "$REF:$1"; else cat "$1"; fi; }

controle() {
  V=$(lit gradle.properties | sed -n 's/^appVersionName=//p')
  printf '%s\n' "$V" | grep -qxE "$FORME(\.9000)?" \
    || refus "appVersionName='$V' : attendu AAAA.M.N (stable) ou AAAA.M.N.9000, mois sans zéro"
  case "$V" in *.9000) return 0 ;; esac
  TETE=$(lit CHANGELOG.md | sed -n 's/^## \([^ ]*\).*/\1/p' | head -n 1)
  [ "$TETE" = "$V" ] || refus "version stable $V, mais l'entrée en tête de CHANGELOG.md est '$TETE'"
}

case "$1" in
  controle) REF=""; controle; echo "version $V : ok" ;;
  decision)
    REF=$(git rev-parse --verify -q "${2:-HEAD}^{commit}") || refus "commit ${2:-HEAD} introuvable"
    controle
    case "$V" in *.9000) echo "rien: version de développement $V"; exit 0 ;; esac
    TAG="v$V"
    POSE=$(git rev-parse --verify -q "refs/tags/$TAG^{commit}")
    if [ -n "$POSE" ]; then
      if ERR=$("$GH" release view "$TAG" 2>&1 >/dev/null); then
        [ "$POSE" = "$REF" ] || echo "::warning::main porte encore la version publiée $V : la remettre en $V.9000"
        echo "rien: $TAG déjà publiée"; exit 0
      fi
      case "$ERR" in *"release not found"*) ;; *) refus "release $TAG illisible : $ERR" ;; esac
      if [ "$POSE" != "$REF" ]; then
        echo "::warning::tag $TAG posé sur un autre commit ($POSE) et release absente : à traiter à la main"
        echo "rien: $TAG sans release, tag sur un autre commit"; exit 0
      fi
    else
      ATTENDU=$("$DIR/version-calendaire.sh" "${V%.*}")
      [ "$TAG" = "$ATTENDU" ] || refus "version $V : le numéro suivant du mois est ${ATTENDU#v}"
      DERNIER=$( { git tag --list 'v20*' | grep -xE "v$FORME"; echo "$TAG"; } | sort -V | tail -n 1)
      [ "$DERNIER" = "$TAG" ] || refus "version $V antérieure à la dernière publiée ($DERNIER)"
    fi
    echo "publier $TAG" ;;
  *) echo "usage : version-stable.sh controle | decision [COMMIT]" >&2; exit 2 ;;
esac
