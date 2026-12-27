#!/usr/bin/env bash
set -euo pipefail
BACKUP_DIR="$(dirname "$0")/../database/backups"
mkdir -p "$BACKUP_DIR"
STAMP="$(date +%Y%m%d_%H%M%S)"
OUT="$BACKUP_DIR/smart_student_management_${STAMP}.sql"
docker exec ssms-postgres pg_dump -U "${POSTGRES_USER:-ssms_user}" "${POSTGRES_DB:-smart_student_management}" > "$OUT"
echo "Database backup saved to: $OUT"
