#!/usr/bin/env sh
set -eu
DB="${1:-./data/ashkan-ticketing.db}"
OUT_DIR="${2:-./backups}"
mkdir -p "$OUT_DIR"
STAMP="$(date -u +%Y%m%dT%H%M%SZ)"
OUT="$OUT_DIR/ashkan-ticketing-$STAMP.db"
sqlite3 "$DB" ".backup '$OUT'"
sqlite3 "$OUT" "PRAGMA integrity_check;" | grep -qx "ok"
echo "Backup created: $OUT"
