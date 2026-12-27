@echo off
setlocal EnableExtensions EnableDelayedExpansion
chcp 65001 >nul

rem =============================================================================
rem NgocRongBaKhi Game Server Launcher (Windows)
rem =============================================================================

set "SCRIPT_DIR=%~dp0"
for %%I in ("%SCRIPT_DIR%..\..\server") do set "SERVER_DIR=%%~fI"
set "JAR_FILE=%SERVER_DIR%\target\NroBaKhiServer.jar"
set "CONFIG_FILE=%SERVER_DIR%\Config.properties"

if "%JVM_XMS%"=="" set "JVM_XMS=1G"
if "%JVM_XMX%"=="" set "JVM_XMX=4G"
if "%JVM_GC%"=="" set "JVM_GC=-XX:+UseZGC -XX:+ZGenerational"

echo [INFO] Checking Java runtime...
where java >nul 2>&1
if errorlevel 1 (
    echo [ERROR] Java khong co trong PATH. Vui long cai JDK 21+.
    exit /b 1
)

for /f "tokens=3" %%V in ('java -version 2^>^&1 ^| findstr /i "version"') do (
    set "RAW_VER=%%~V"
)
for /f "delims=." %%M in ("%RAW_VER%") do set "JAVA_MAJOR=%%M"
if not defined JAVA_MAJOR (
    echo [WARN] Khong xac dinh duoc phien ban Java tu "%RAW_VER%".
) else if %JAVA_MAJOR% LSS 21 (
    echo [ERROR] Yeu cau Java 21 tro len. Phien ban hien tai: %RAW_VER%
    exit /b 1
)
echo [INFO] Java version: %RAW_VER%

if not exist "%CONFIG_FILE%" (
    echo [ERROR] Khong tim thay "%CONFIG_FILE%".
    echo         Hay copy tu "%SERVER_DIR%\Config.properties.example" va dien thong tin DB + admin.api.secret.
    exit /b 1
)

if not exist "%JAR_FILE%" (
    echo [ERROR] Khong tim thay "%JAR_FILE%".
    echo         Hay chay "cd server && mvn clean package" truoc khi khoi dong.
    exit /b 1
)

if not exist "%SERVER_DIR%\logs" mkdir "%SERVER_DIR%\logs"

echo [INFO] Starting NroBaKhiServer from "%SERVER_DIR%"...
echo [INFO] Heap: -Xms%JVM_XMS% -Xmx%JVM_XMX% ^| GC: %JVM_GC%

pushd "%SERVER_DIR%"
java ^
    -Xms%JVM_XMS% ^
    -Xmx%JVM_XMX% ^
    %JVM_GC% ^
    -XX:+HeapDumpOnOutOfMemoryError ^
    -XX:HeapDumpPath=logs/oom_heap.hprof ^
    -Dfile.encoding=UTF-8 ^
    -Dstdout.encoding=UTF-8 ^
    -Dstderr.encoding=UTF-8 ^
    -jar "%JAR_FILE%"
set "EXIT_CODE=%ERRORLEVEL%"
popd

echo [INFO] NroBaKhiServer exited with code %EXIT_CODE%.
exit /b %EXIT_CODE%
