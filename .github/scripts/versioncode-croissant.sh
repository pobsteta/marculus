#!/bin/sh
# Mission 398 : le versionCode à publier doit dépasser celui de la dernière APK publiée.
# Usage : versioncode-croissant.sh NOUVEAU PRECEDENT
for n in "$1" "$2"; do
  case "$n" in ''|*[!0-9]*) echo "::error::versionCode illisible : '$n'" >&2; exit 1 ;; esac
done
[ "$1" -gt "$2" ] || { echo "::error::versionCode $1 non supérieur au dernier publié ($2)" >&2; exit 1; }
echo "versionCode $1 > $2 : ok"
