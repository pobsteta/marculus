#!/bin/sh
# Missions 036 et 398 : numéro suivant « vAAAA.M.N » (mois sans zéro, N = dernier tag du mois + 1).
# Usage : version-calendaire.sh [AAAA.M]   (défaut : mois courant, UTC). Sortie : le tag, ex. v2027.1.1.
MOIS="${1:-$(date -u +%Y.%-m)}"
case "$MOIS" in
  [0-9][0-9][0-9][0-9].[1-9]|[0-9][0-9][0-9][0-9].1[0-2]) ;;
  *) echo "mois invalide : '$MOIS' (attendu AAAA.M)" >&2; exit 2 ;;
esac
DERNIER=$(git tag --list "v$MOIS.*" | sed -n "s/^v$MOIS\.\([0-9][0-9]*\)$/\1/p" | sort -n | tail -n 1)
echo "v$MOIS.$(( ${DERNIER:-0} + 1 ))"
