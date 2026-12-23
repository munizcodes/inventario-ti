Set-Location $PSScriptRoot
if (!(Test-Path .env)) {
    "DB_PASSWORD=$([guid]::NewGuid().ToString('N'))" | Set-Content .env -Encoding ascii
}
docker compose up -d app
if ($LASTEXITCODE -ne 0) { exit 1 }
for ($i=0; $i -lt 120; $i++) {
    try {
        Invoke-RestMethod http://127.0.0.1:5091/api/equipamentos -TimeoutSec 3 | Out-Null
        Write-Host 'Inventario pronto em http://127.0.0.1:5091'
        exit 0
    } catch { Start-Sleep 2 }
}
docker compose logs --tail 25 app
exit 1
