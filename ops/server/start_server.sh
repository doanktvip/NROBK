#!/usr/bin/env bash
set -euo pipefail

# =============================================================================
# NgocRongBaKhi Game Server Launcher (Linux)
# Supports foreground (systemd) or PID tracking + graceful SIGTERM shutdown.
# =============================================================================

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
SERVER_DIR="$(cd "${SCRIPT_DIR}/../../server" && pwd)"
JAR_FILE="${SERVER_DIR}/target/NroBaKhiServer.jar"
CONFIG_FILE="${SERVER_DIR}/Config.properties"
PID_FILE="${PID_FILE:-${SCRIPT_DIR}/nrobakhi-server.pid}"

JVM_XMS="${JVM_XMS:-1G}"
JVM_XMX="${JVM_XMX:-4G}"
JVM_GC="${JVM_GC:--XX:+UseZGC -XX:+ZGenerational}"

if ! command -v java >/dev/null 2>&1; then
    echo "[ERROR] java not found in PATH. Install OpenJDK 21+." >&2
    exit 1
fi

JAVA_VER="$(java -version 2>&1 | awk -F '"' '/version/ {print $2}')"
JAVA_MAJOR="${JAVA_VER%%.*}"
if [[ -z "${JAVA_MAJOR}" || ! "${JAVA_MAJOR}" =~ ^[0-9]+$ || "${JAVA_MAJOR}" -lt 21 ]]; then
    echo "[ERROR] Java 21+ required. Detected: ${JAVA_VER:-unknown}" >&2
    exit 1
fi

if [[ ! -f "${CONFIG_FILE}" ]]; then
    echo "[ERROR] Missing ${CONFIG_FILE}. Copy from Config.properties.example and configure DB + admin.api.secret." >&2
    exit 1
fi

if [[ ! -f "${JAR_FILE}" ]]; then
    echo "[ERROR] Missing ${JAR_FILE}. Build first with: cd server && mvn clean package" >&2
    exit 1
fi

mkdir -p "${SERVER_DIR}/logs"

CHILD_PID=""
cleanup() {
    if [[ -n "${CHILD_PID}" ]] && kill -0 "${CHILD_PID}" 2>/dev/null; then
        echo "[INFO] Forwarding SIGTERM to NroBaKhiServer (PID ${CHILD_PID})..."
        kill -TERM "${CHILD_PID}" 2>/dev/null || true
        wait "${CHILD_PID}" 2>/dev/null || true
    fi
    rm -f "${PID_FILE}"
}
trap cleanup SIGINT SIGTERM

cd "${SERVER_DIR}"
echo "[INFO] Starting NroBaKhiServer (Java ${JAVA_VER}, -Xms${JVM_XMS} -Xmx${JVM_XMX}, ${JVM_GC})..."

# shellcheck disable=SC2086
java \
    -Xms"${JVM_XMS}" \
    -Xmx"${JVM_XMX}" \
    ${JVM_GC} \
    -XX:+HeapDumpOnOutOfMemoryError \
    -XX:HeapDumpPath=logs/oom_heap.hprof \
    -Dfile.encoding=UTF-8 \
    -Dstdout.encoding=UTF-8 \
    -Dstderr.encoding=UTF-8 \
    -jar "${JAR_FILE}" &

CHILD_PID=$!
echo "${CHILD_PID}" > "${PID_FILE}"
wait "${CHILD_PID}"
EXIT_CODE=$?
rm -f "${PID_FILE}"
exit "${EXIT_CODE}"
