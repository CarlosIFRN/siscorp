$ErrorActionPreference = 'Stop'
$repoRoot = Split-Path -Parent $PSScriptRoot
$envFile = Join-Path $repoRoot '.env'
if (-not (Test-Path -LiteralPath $envFile)) {
    throw 'Copie .env.example para .env e configure DB_PASSWORD e CWOS_JWT_SECRET.'
}

Get-Content -LiteralPath $envFile | ForEach-Object {
    $line = $_.Trim()
    if ($line -eq '' -or $line.StartsWith('#')) { return }
    $parts = $line.Split('=', 2)
    if ($parts.Count -ne 2 -or $parts[0] -notmatch '^[A-Z][A-Z0-9_]*$') {
        throw 'Entrada inválida em .env. Use NOME=valor.'
    }
    if ($parts[0] -notin @('DB_PASSWORD', 'DB_PORT', 'CWOS_JWT_SECRET')) {
        throw 'O .env deve conter apenas DB_PASSWORD, DB_PORT e CWOS_JWT_SECRET. Remova as linhas antigas de senhas de usuários.'
    }
    [Environment]::SetEnvironmentVariable($parts[0], $parts[1].Trim(), 'Process')
}

foreach ($name in @('DB_PASSWORD', 'CWOS_JWT_SECRET')) {
    if ([string]::IsNullOrWhiteSpace([Environment]::GetEnvironmentVariable($name, 'Process'))) {
        throw "Defina $name em .env."
    }
}
if ($env:CWOS_JWT_SECRET.Length -lt 32) { throw 'CWOS_JWT_SECRET deve ter pelo menos 32 caracteres.' }

$dbPort = if ([string]::IsNullOrWhiteSpace($env:DB_PORT)) { '5432' } else { $env:DB_PORT }
if ($dbPort -notmatch '^\d{1,5}$' -or [int]$dbPort -lt 1 -or [int]$dbPort -gt 65535) {
    throw 'DB_PORT deve ser uma porta entre 1 e 65535.'
}

$env:SPRING_PROFILES_ACTIVE = 'db,demo'
$env:DB_URL = "jdbc:postgresql://127.0.0.1:$dbPort/cwos"
$env:DB_USERNAME = 'cwos'
Push-Location (Join-Path $repoRoot 'src/Backend/demo')
try { & .\mvnw.cmd spring-boot:run } finally { Pop-Location }
