#Requires -Version 5.1
<#
.SYNOPSIS
    Automated MySQL/MariaDB backup for NgocRongBaKhi (Windows Task Scheduler).
.DESCRIPTION
    Reads credentials from ops/backup.env (never hardcoded), dumps nrobakhi_common
    and nrobakhi_sv1, compresses each dump into a .zip archive, and rotates backups
    older than RETENTION_DAYS (default 14).
#>
[CmdletBinding()]
param(
    [string]$EnvFile = ""
)

Set-StrictMode -Version Latest
$ErrorActionPreference = "Stop"

$ScriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$RepoRoot = (Resolve-Path (Join-Path $ScriptDir "..\..")).Path
if ([string]::IsNullOrWhiteSpace($EnvFile)) {
    $EnvFile = Join-Path $ScriptDir "..\backup.env"
}

if (-not (Test-Path -LiteralPath $EnvFile)) {
    Write-Error "Missing '$EnvFile'. Copy ops\backup.env.example to ops\backup.env and configure DB credentials."
    exit 1
}

# Parse KEY=VALUE lines from backup.env
$Config = @{}
foreach ($rawLine in Get-Content -LiteralPath $EnvFile -Encoding UTF8) {
    $line = $rawLine.Trim()
    if ([string]::IsNullOrEmpty($line) -or $line.StartsWith("#")) {
        continue
    }
    $eqIdx = $line.IndexOf("=")
    if ($eqIdx -gt 0) {
        $key = $line.Substring(0, $eqIdx).Trim()
        $val = $line.Substring($eqIdx + 1).Trim()
        if (($val.StartsWith('"') -and $val.EndsWith('"')) -or ($val.StartsWith("'") -and $val.EndsWith("'"))) {
            $val = $val.Substring(1, $val.Length - 2)
        }
        $Config[$key] = $val
    }
}

$DbHost        = if ($Config.ContainsKey("DB_HOST") -and $Config["DB_HOST"]) { $Config["DB_HOST"] } else { "127.0.0.1" }
$DbPort        = if ($Config.ContainsKey("DB_PORT") -and $Config["DB_PORT"]) { $Config["DB_PORT"] } else { "3306" }
$DbUser        = if ($Config.ContainsKey("DB_USER")) { $Config["DB_USER"] } else { "" }
$DbPass        = if ($Config.ContainsKey("DB_PASS")) { $Config["DB_PASS"] } else { "" }
$DbCommonName  = if ($Config.ContainsKey("DB_COMMON_NAME") -and $Config["DB_COMMON_NAME"]) { $Config["DB_COMMON_NAME"] } else { "nrobakhi_common" }
$DbServerName  = if ($Config.ContainsKey("DB_SERVER_NAME") -and $Config["DB_SERVER_NAME"]) { $Config["DB_SERVER_NAME"] } else { "nrobakhi_sv1" }
$BackupDir     = if ($Config.ContainsKey("BACKUP_DIR") -and $Config["BACKUP_DIR"]) { $Config["BACKUP_DIR"] } else { Join-Path $RepoRoot "ops\backups" }
$RetentionDays = if ($Config.ContainsKey("RETENTION_DAYS") -and $Config["RETENTION_DAYS"]) { [int]$Config["RETENTION_DAYS"] } else { 14 }
$MysqlBinDir   = if ($Config.ContainsKey("MYSQL_BIN_DIR")) { $Config["MYSQL_BIN_DIR"] } else { "" }

if ([string]::IsNullOrWhiteSpace($DbUser)) {
    Write-Error "DB_USER is required in '$EnvFile'."
    exit 1
}

if (-not [System.IO.Path]::IsPathRooted($BackupDir)) {
    $BackupDir = Join-Path $RepoRoot $BackupDir
}
if (-not (Test-Path -LiteralPath $BackupDir)) {
    New-Item -ItemType Directory -Path $BackupDir -Force | Out-Null
}

$MysqldumpExe = ""
if (-not [string]::IsNullOrWhiteSpace($MysqlBinDir)) {
    $candidate = Join-Path $MysqlBinDir "mysqldump.exe"
    if (Test-Path -LiteralPath $candidate) {
        $MysqldumpExe = $candidate
    }
}
if ([string]::IsNullOrEmpty($MysqldumpExe)) {
    $cmd = Get-Command mysqldump -ErrorAction SilentlyContinue
    if ($cmd) {
        $MysqldumpExe = $cmd.Source
    }
}
if ([string]::IsNullOrEmpty($MysqldumpExe)) {
    Write-Error "mysqldump.exe not found in PATH or MYSQL_BIN_DIR. Set MYSQL_BIN_DIR in ops\backup.env."
    exit 1
}

$Timestamp = Get-Date -Format "yyyyMMdd_HHmmss"

function Invoke-DbBackup {
    param([string]$DbName)

    $sqlPath = Join-Path $BackupDir ("{0}_{1}.sql" -f $DbName, $Timestamp)
    $zipPath = Join-Path $BackupDir ("{0}_{1}.zip" -f $DbName, $Timestamp)

    Write-Host "[INFO] Dumping $DbName -> $zipPath..."
    $dumpArgs = @(
        "--host=$DbHost",
        "--port=$DbPort",
        "--user=$DbUser",
        "--single-transaction",
        "--quick",
        "--routines",
        "--triggers",
        "--hex-blob",
        "--default-character-set=utf8mb4",
        "--result-file=$sqlPath",
        $DbName
    )

    & $MysqldumpExe @dumpArgs
    if ($LASTEXITCODE -ne 0) {
        if (Test-Path -LiteralPath $sqlPath) { Remove-Item -LiteralPath $sqlPath -Force }
        throw "mysqldump failed for '$DbName' with exit code $LASTEXITCODE"
    }

    if (-not (Test-Path -LiteralPath $sqlPath) -or (Get-Item -LiteralPath $sqlPath).Length -eq 0) {
        if (Test-Path -LiteralPath $sqlPath) { Remove-Item -LiteralPath $sqlPath -Force }
        throw "Empty SQL dump produced for '$DbName'"
    }

    Compress-Archive -LiteralPath $sqlPath -DestinationPath $zipPath -CompressionLevel Optimal -Force
    Remove-Item -LiteralPath $sqlPath -Force

    $zipSizeKb = [math]::Round((Get-Item -LiteralPath $zipPath).Length / 1KB, 1)
    Write-Host "[OK] Created $zipPath ($zipSizeKb KB)"
}

$prevMysqlPwd = $env:MYSQL_PWD
try {
    $env:MYSQL_PWD = $DbPass
    Invoke-DbBackup -DbName $DbCommonName
    Invoke-DbBackup -DbName $DbServerName
} finally {
    if ($null -eq $prevMysqlPwd) {
        Remove-Item Env:\MYSQL_PWD -ErrorAction SilentlyContinue
    } else {
        $env:MYSQL_PWD = $prevMysqlPwd
    }
}

$cutoff = (Get-Date).AddDays(-$RetentionDays)
Write-Host "[INFO] Rotating .zip backups older than $RetentionDays days in '$BackupDir'..."
Get-ChildItem -LiteralPath $BackupDir -Filter "*.zip" -File |
    Where-Object { $_.LastWriteTime -lt $cutoff } |
    ForEach-Object {
        Write-Host "[ROTATE] Removing $($_.FullName)"
        Remove-Item -LiteralPath $_.FullName -Force
    }

Write-Host "[DONE] Backup completed at $(Get-Date -Format 'yyyy-MM-dd HH:mm:ss')"
