#!/usr/bin/env bash
# Haalt de Belgische gids van open-epg.com op en filtert ze tot de zenders in
# epg/flanders.channels.xml. Resultaat: build/guide.xml.
#
# Afspraken van open-epg: hoogstens één download per dag (limiet 20 per bestand per dag),
# best rond 20:00 CET, wanneer de gids vernieuwd is. Het script downloadt daarom
# hoogstens één keer per kalenderdag en filtert anders de bestaande download opnieuw.
# Gebruik: scripts/update-guide.sh [--force]
set -euo pipefail

URL=https://www.open-epg.com/files/belgium.xml.gz
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
BUILD="$ROOT/build"
SRC="$BUILD/belgium.xml.gz"
STAMP="$BUILD/belgium.xml.gz.date"
TODAY="$(TZ=Europe/Brussels date +%F)"
mkdir -p "$BUILD"

if [ "${1:-}" = "--force" ] || [ "$(cat "$STAMP" 2>/dev/null)" != "$TODAY" ]; then
  curl -fsS -A "TellyGrid.be (https://github.com/S-V-D-V)" -o "$SRC.part" "$URL"
  mv "$SRC.part" "$SRC"
  echo "$TODAY" > "$STAMP"
  echo "Gedownload: $URL"
else
  echo "Vandaag al gedownload, ik gebruik $SRC"
fi

python3 "$ROOT/scripts/filter-guide.py" "$ROOT/epg/flanders.channels.xml" "$SRC" "$BUILD/guide.xml"
