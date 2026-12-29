param(
 [string]$Database = ".\data\ashkan-ticketing.db",
 [string]$OutputDirectory = ".\backups"
)
$ErrorActionPreference = "Stop"
if (-not (Get-Command sqlite3 -ErrorAction SilentlyContinue)) { throw "Install SQLite CLI and add sqlite3 to PATH." }
New-Item -ItemType Directory -Force -Path $OutputDirectory | Out-Null
$stamp = (Get-Date).ToUniversalTime().ToString("yyyyMMddTHHmmssZ")
$output = Join-Path $OutputDirectory "ashkan-ticketing-$stamp.db"
& sqlite3 $Database ".backup '$output'"
if ($LASTEXITCODE -ne 0) { throw "SQLite backup failed." }
$check = & sqlite3 $output "PRAGMA integrity_check;"
if ($LASTEXITCODE -ne 0 -or $check -ne "ok") { throw "Backup integrity check failed." }
Write-Host "Backup created: $output"
