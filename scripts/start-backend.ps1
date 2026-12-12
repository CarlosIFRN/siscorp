$ErrorActionPreference = 'Stop'
$repoRoot = Split-Path -Parent $PSScriptRoot
$envFile = Join-Path $repoRoot '.env'
if (-not (Test-Path -LiteralPath $envFile)) {
    throw 'Copie .env.example para .env e configure DB_PASSWORD, CWOS_JWT_SECRET e a conta inicial.'
}

Get-Content -LiteralPath $envFile | ForEach-Object {
    $line = $_.Trim()
    if ($line -eq '' -or $line.StartsWith('#')) { return }
    $parts = $line.Split('=', 2)
    if ($parts.Count -ne 2 -or $parts[0] -notmatch '^[A-Z][A-Z0-9_]*$') {
        throw 'Entrada inválida em .env. Use NOME=valor.'
    }
    [Environment]::SetEnvironmentVariable($parts[0], $parts[1].Trim(), 'Process')
}

foreach ($name in @('DB_PASSWORD', 'CWOS_JWT_SECRET', 'CWOS_ADMIN_EMAIL', 'CWOS_ADMIN_PASSWORD')) {
    if ([string]::IsNullOrWhiteSpace([Environment]::GetEnvironmentVariable($name, 'Process'))) {
        throw "Defina $name em .env."
    }
}
if ($env:CWOS_JWT_SECRET.Length -lt 32) { throw 'CWOS_JWT_SECRET deve ter pelo menos 32 caracteres.' }
if ($env:CWOS_ADMIN_PASSWORD.Length -lt 8) { throw 'CWOS_ADMIN_PASSWORD deve ter pelo menos 8 caracteres.' }

$env:SPRING_PROFILES_ACTIVE = 'db,demo'
$env:DB_URL = 'jdbc:postgresql://127.0.0.1:5432/cwos'
$env:DB_USERNAME = 'cwos'
Push-Location (Join-Path $repoRoot 'src/Backend/demo')
try { & .\mvnw.cmd spring-boot:run } finally { Pop-Location }
