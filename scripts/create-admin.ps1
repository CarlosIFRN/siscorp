$ErrorActionPreference = 'Stop'
$repoRoot = Split-Path -Parent $PSScriptRoot

$email = (Read-Host 'E-mail do primeiro administrador').Trim().ToLowerInvariant()
if ($email -notmatch '^[^\s@]+@[^\s@]+\.[^\s@]+$' -or $email.Length -gt 100) {
    throw 'Informe um e-mail válido com no máximo 100 caracteres.'
}

$senhaSegura = Read-Host 'Senha do primeiro administrador' -AsSecureString
$ponteiro = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($senhaSegura)
try {
    $senha = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($ponteiro)
} finally {
    [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($ponteiro)
}
if ($senha.Length -lt 8) { throw 'A senha deve ter pelo menos 8 caracteres.' }
if ([Text.Encoding]::UTF8.GetByteCount($senha) -gt 72) { throw 'A senha deve ter no máximo 72 bytes em UTF-8.' }

# Delimitador aleatório evita que caracteres da senha virem comandos SQL.
$delimitador = '$cwos_' + [Guid]::NewGuid().ToString('N') + '$'
while ($email.Contains($delimitador) -or $senha.Contains($delimitador)) {
    $delimitador = '$cwos_' + [Guid]::NewGuid().ToString('N') + '$'
}
$emailSql = "${delimitador}${email}${delimitador}"
$senhaSql = "${delimitador}${senha}${delimitador}"
$sql = @'
CREATE EXTENSION IF NOT EXISTS pgcrypto;
DO $setup$
BEGIN
    IF EXISTS (SELECT 1 FROM usuarios WHERE tipo_usuario = 'Admin' AND ativo) THEN
        RAISE EXCEPTION 'Ja existe um administrador ativo. Cadastre as demais contas pela pagina Usuarios.';
    END IF;
END
$setup$;
INSERT INTO empresas (nome_empresa, cnpj)
VALUES ('Lava Jato CWOS Demo', '99.999.999/0001-99')
ON CONFLICT (cnpj) DO NOTHING;
INSERT INTO usuarios (nome_usuario, email_usuario, senha_hash, telefone, ativo, tipo_usuario, id_empresa)
SELECT 'Administrador', {0}, crypt({1}, gen_salt('bf', 10)), '00000000000', TRUE, 'Admin', id_empresa
FROM empresas WHERE cnpj = '99.999.999/0001-99';
'@
$sql = [string]::Format($sql, $emailSql, $senhaSql)
$senha = $null
$senhaSql = $null

Push-Location $repoRoot
try {
    $OutputEncoding = [Console]::OutputEncoding = [Text.UTF8Encoding]::new($false)
    $sql | docker compose exec -T db psql -X -q -v ON_ERROR_STOP=1 -U cwos -d cwos
    if ($LASTEXITCODE -ne 0) { throw 'Falha ao cadastrar o administrador no PostgreSQL.' }
    Write-Host 'Administrador criado. Agora entre pelo frontend e cadastre os demais usuarios na pagina Usuarios.'
} finally {
    $sql = $null
    Pop-Location
}
