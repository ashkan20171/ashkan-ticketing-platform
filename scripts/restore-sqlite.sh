#!/usr/bin/env sh
set -eu
BACKUP="${1:?Usage: restore-sqlite.sh BACKUP_FILE [TARGET_DB]}"
TARGET="${2:-./data/ashkan-ticketing.db}"
mkdir -p "$(dirname "$TARGET")"
sqlite3 "$BACKUP" "PRAGMA integrity_check;" | grep -qx "ok"
if [ -f "$TARGET" ]; then cp "$TARGET" "$TARGET.before-restore-$(date -u +%Y%m%dT%H%M%SZ)"; fi
sqlite3 "$TARGET" ".restore '$BACKUP'"
echo "Restore completed: $TARGET"
