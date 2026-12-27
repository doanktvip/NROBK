#!/usr/bin/env bash
set -euo pipefail

# =============================================================================
# NgocRongBaKhi — Automated MySQL/MariaDB Backup (Linux Cron)
# Backs up nrobakhi_common and nrobakhi_sv1 to .sql.gz and rotates old backups.
# =============================================================================

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
REPO_ROOT="$(cd "${SCRIPT_DIR}/../.." && pwd)"
ENV_FILE="${ENV_FILE:-${SCRIPT_DIR}/../backup.env}"

if [[ ! -f "${ENV_FILE}" ]]; then
    echo "[ERROR] Missing ${ENV_FILE}. Copy ops/backup.env.example to ops/backup.env and configure DB credentials." >&2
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
BACKUP_DIR="${BACKUP_DIR:-${REPO_ROOT}/ops/backups}"
RETENTION_DAYS="${RETENTION_DAYS:-14}"

for bin in mysqldump gzip find; do
    if ! command -v "${bin}" >/dev/null 2>&1; then
        echo "[ERROR] Required command not found: ${bin}" >&2
        exit 1
    fi
done

mkdir -p "${BACKUP_DIR}"
TIMESTAMP="$(date +%Y%m%d_%H%M%S)"

export MYSQL_PWD="${DB_PASS}"
trap 'unset MYSQL_PWD' EXIT

backup_db() {
    local db_name="$1"
    local out_file="${BACKUP_DIR}/${db_name}_${TIMESTAMP}.sql.gz"
    local tmp_file="${out_file}.tmp"

    echo "[INFO] Dumping ${db_name} -> ${out_file}..."
    mysqldump \
        --host="${DB_HOST}" \
        --port="${DB_PORT}" \
        --user="${DB_USER}" \
        --single-transaction \
        --quick \
        --routines \
        --triggers \
        --hex-blob \
        --default-character-set=utf8mb4 \
        "${db_name}" | gzip -9 > "${tmp_file}"

    if [[ ! -s "${tmp_file}" ]] || ! gzip -t "${tmp_file}"; then
        rm -f "${tmp_file}"
        echo "[ERROR] Backup verification failed for ${db_name}" >&2
        exit 1
    fi

    mv -f "${tmp_file}" "${out_file}"
    chmod 600 "${out_file}"
    echo "[OK] Verified ${out_file} ($(du -h "${out_file}" | awk '{print $1}'))"
}

backup_db "${DB_COMMON_NAME}"
backup_db "${DB_SERVER_NAME}"

echo "[INFO] Rotating backups older than ${RETENTION_DAYS} days in ${BACKUP_DIR}..."
find "${BACKUP_DIR}" -maxdepth 1 -type f -name "*.sql.gz" -mtime +"${RETENTION_DAYS}" -print -delete

echo "[DONE] Backup completed at $(date '+%Y-%m-%d %H:%M:%S')"
