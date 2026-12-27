#!/usr/bin/env bash
set -euo pipefail

# =============================================================================
# NgocRongBaKhi — Safe MySQL/MariaDB Restore Script (Linux)
# Usage: ./ops/db/restore_mysql.sh <db_name> <path/to/backup.sql.gz>
# =============================================================================

if [[ $# -ne 2 ]]; then
    echo "Usage: $0 <db_name> <backup_file.sql.gz>" >&2
    exit 1
fi

TARGET_DB="$1"
BACKUP_FILE="$2"

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ENV_FILE="${ENV_FILE:-${SCRIPT_DIR}/../backup.env}"

if [[ ! -f "${ENV_FILE}" ]]; then
    echo "[ERROR] Missing ${ENV_FILE}. Copy ops/backup.env.example to ops/backup.env first." >&2
    exit 1
fi

# shellcheck disable=SC1090
source "${ENV_FILE}"

DB_HOST="${DB_HOST:-127.0.0.1}"
DB_PORT="${DB_PORT:-3306}"
DB_USER="${DB_USER:?DB_USER is required in backup.env}"
DB_PASS="${DB_PASS:-}"
DB_COMMON_NAME="${DB_COMMON_NAME:-nrobakhi_common}"
DB_SERVER_NAME="${DB_SERVER_NAME:-nrobakhi_sv1}"

if [[ "${TARGET_DB}" != "${DB_COMMON_NAME}" && "${TARGET_DB}" != "${DB_SERVER_NAME}" ]]; then
    echo "[ERROR] Refusing to restore unknown database '${TARGET_DB}'." >&2
    echo "        Allowed targets from backup.env: ${DB_COMMON_NAME}, ${DB_SERVER_NAME}" >&2
    exit 1
fi

if [[ ! -f "${BACKUP_FILE}" ]]; then
    echo "[ERROR] Backup file not found: ${BACKUP_FILE}" >&2
    exit 1
fi

for bin in mysql gunzip gzip; do
    if ! command -v "${bin}" >/dev/null 2>&1; then
        echo "[ERROR] Required command not found: ${bin}" >&2
        exit 1
    fi
done

echo "[INFO] Verifying gzip integrity of ${BACKUP_FILE}..."
gzip -t "${BACKUP_FILE}"

echo "====================================================================="
echo " WARNING: THIS WILL OVERWRITE DATABASE '${TARGET_DB}' ON ${DB_HOST}:${DB_PORT}"
echo " Source file: ${BACKUP_FILE}"
echo " Make sure NroBaKhiServer is STOPPED before restoring ${DB_SERVER_NAME}!"
echo "====================================================================="
read -r -p "Type 'RESTORE ${TARGET_DB}' to confirm: " CONFIRM

if [[ "${CONFIRM}" != "RESTORE ${TARGET_DB}" ]]; then
    echo "[ABORTED] Confirmation did not match. No changes were made."
    exit 1
fi

export MYSQL_PWD="${DB_PASS}"
trap 'unset MYSQL_PWD' EXIT

echo "[INFO] Restoring ${TARGET_DB} from ${BACKUP_FILE}..."
gunzip -c "${BACKUP_FILE}" | mysql \
    --host="${DB_HOST}" \
    --port="${DB_PORT}" \
    --user="${DB_USER}" \
    --default-character-set=utf8mb4 \
    "${TARGET_DB}"

echo "[OK] Database '${TARGET_DB}' restored successfully at $(date '+%Y-%m-%d %H:%M:%S')"
