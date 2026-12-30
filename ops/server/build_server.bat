@echo off
setlocal EnableExtensions EnableDelayedExpansion
chcp 65001 >nul

rem =============================================================================
rem NgocRongBaKhi Game Server Builder (Windows)
rem Usage:
rem   build_server.bat               -> Build nhanh (bo qua unit test)
rem   build_server.bat --with-tests  -> Build kem chay toan bo unit test
rem =============================================================================

set "SCRIPT_DIR=%~dp0"
for %%I in ("%SCRIPT_DIR%..\..\server") do set "SERVER_DIR=%%~fI"
set "JAR_FILE=%SERVER_DIR%\target\NroBaKhiServer.jar"
set "MVN_ARGS=clean package -DskipTests"

if /i "%~1"=="--with-tests" (
    set "MVN_ARGS=clean test package"
)

echo [INFO] Checking Maven...
where mvn >nul 2>&1
if errorlevel 1 (
    echo [ERROR] Maven khong co trong PATH. Vui long cai Apache Maven 3.9+.
    exit /b 1
)

if not exist "%SERVER_DIR%\pom.xml" (
    echo [ERROR] Khong tim thay "%SERVER_DIR%\pom.xml".
    exit /b 1
)

echo [INFO] Building NroBaKhiServer in "%SERVER_DIR%"...
echo [INFO] Command: mvn %MVN_ARGS%

pushd "%SERVER_DIR%"
call mvn %MVN_ARGS%
set "EXIT_CODE=%ERRORLEVEL%"
popd

if not "%EXIT_CODE%"=="0" (
    echo [ERROR] Build that bai voi ma loi %EXIT_CODE%.
    exit /b %EXIT_CODE%
)

if not exist "%JAR_FILE%" (
    echo [ERROR] Build xong nhung khong tim thay "%JAR_FILE%".
    exit /b 1
)

echo [SUCCESS] Build thanh cong: "%JAR_FILE%"
exit /b 0
