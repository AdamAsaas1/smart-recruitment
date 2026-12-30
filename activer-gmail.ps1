$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
$secret = Read-Host "Mot de passe d'application Google (16 caracteres)" -AsSecureString
$password = [System.Net.NetworkCredential]::new('', $secret).Password.Replace(' ', '')
if ($password -notmatch '^[a-zA-Z0-9]{16}$') { throw 'Code attendu : 16 caracteres.' }
$settings = Get-Content -LiteralPath .env
$settings = $settings -replace '^SMTP_HOST=.*$', 'SMTP_HOST=smtp.gmail.com' -replace '^SMTP_PORT=.*$', 'SMTP_PORT=587'
$settings = $settings -replace '^SMTP_AUTH=.*$', 'SMTP_AUTH=true' -replace '^SMTP_TLS=.*$', 'SMTP_TLS=true'
$settings = $settings -replace '^SMTP_PASSWORD=.*$', ('SMTP_PASSWORD=' + $password)
Set-Content -LiteralPath .env -Value $settings -Encoding ASCII
docker compose up -d --no-deps notification-service
exit $LASTEXITCODE
