@echo off
setlocal EnableExtensions EnableDelayedExpansion
chcp 65001 >nul

rem =============================================================================
rem NgocRongBaKhi Game Server - Build and Run (Windows)
rem Usage:
rem   build_and_run_server.bat               -> Build nhanh roi chay server
rem   build_and_run_server.bat --with-tests  -> Chay test, build roi chay server
rem =============================================================================

set "SCRIPT_DIR=%~dp0"

echo [INFO] Step 1/2: Building NroBaKhiServer...
call "%SCRIPT_DIR%build_server.bat" %*
if errorlevel 1 (
    echo [ERROR] Build that bai. Dung lai, khong khoi dong server.
    exit /b 1
)

echo.
echo [INFO] Step 2/2: Starting NroBaKhiServer...
call "%SCRIPT_DIR%start_server.bat"
exit /b %ERRORLEVEL%
