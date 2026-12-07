# Deixa o Level Up acessível pela internet a partir deste PC, por um túnel da Cloudflare.
# Uso (na raiz do repositório):  powershell -ExecutionPolicy Bypass -File scripts\apresentar-pelo-pc.ps1
# Pré-requisitos: PostgreSQL rodando, backend\.env.local com DB_PASSWORD e o cloudflared instalado
# (winget install --id Cloudflare.cloudflared). Detalhes em DEPLOY.md, seção "Plano B".

$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
Set-Location $root

function Test-Port($port) { [bool](Get-NetTCPConnection -LocalPort $port -State Listen -ErrorAction SilentlyContinue) }

$cloudflared = (Get-Command cloudflared -ErrorAction SilentlyContinue).Source
if (-not $cloudflared) {
    $cloudflared = @("${env:ProgramFiles(x86)}\cloudflared\cloudflared.exe", "$env:ProgramFiles\cloudflared\cloudflared.exe") | Where-Object { Test-Path $_ } | Select-Object -First 1
}
if (-not $cloudflared) {
    Write-Host "O cloudflared não está instalado. Rode: winget install --id Cloudflare.cloudflared" -ForegroundColor Red
    exit 1
}
$tunnelLog = Join-Path $env:TEMP "levelup-tunel.log"

# 1. Backend (porta 8080), numa janela própria
if (Test-Port 8080) {
    Write-Host "Backend já está rodando na porta 8080."
} else {
    if (-not $env:JAVA_HOME) {
        $jdk = Get-ChildItem "C:\Program Files\Java" -Directory -Filter "jdk-*" -ErrorAction SilentlyContinue | Sort-Object Name -Descending | Select-Object -First 1
        if (-not $jdk) { Write-Host "JDK não encontrado. Defina JAVA_HOME." -ForegroundColor Red; exit 1 }
        $env:JAVA_HOME = $jdk.FullName
    }
    $dbLine = Get-Content "backend\.env.local" | Where-Object { $_ -like "DB_PASSWORD=*" }
    $env:DB_PASSWORD = ($dbLine -replace '^DB_PASSWORD=', '').Trim()
    $env:SHOW_SQL = "false"
    Write-Host "Iniciando o backend..."
    Start-Process powershell -ArgumentList "-NoExit", "-Command", "Set-Location '$root\backend'; .\mvnw.cmd -B -ntp spring-boot:run" -WindowStyle Minimized
    for ($i = 0; $i -lt 120 -and -not (Test-Port 8080); $i++) { Start-Sleep -Seconds 2 }
    if (-not (Test-Port 8080)) { Write-Host "O backend não subiu. Veja a janela minimizada." -ForegroundColor Red; exit 1 }
}

# 2. Site em modo "tunnel" (chama a API pelo mesmo endereço) na porta 4173
Write-Host "Gerando o site..."
npx vite build --mode tunnel
if ($LASTEXITCODE -ne 0) { exit 1 }
if (-not (Test-Port 4173)) {
    Start-Process powershell -ArgumentList "-NoExit", "-Command", "Set-Location '$root'; npx vite preview --port 4173 --strictPort" -WindowStyle Minimized
    for ($i = 0; $i -lt 30 -and -not (Test-Port 4173); $i++) { Start-Sleep -Seconds 1 }
}

# 3. Túnel: o endereço público aparece abaixo, numa linha com "trycloudflare.com"
Write-Host ""
Write-Host "Abrindo o túnel. Procure abaixo o endereço https://....trycloudflare.com e abra no outro computador." -ForegroundColor Green
Write-Host "Deixe esta janela aberta. Para encerrar, aperte Ctrl+C." -ForegroundColor Green
Write-Host "O endereço também fica salvo em $tunnelLog" -ForegroundColor Green
Remove-Item $tunnelLog -ErrorAction SilentlyContinue
& $cloudflared tunnel --url http://localhost:4173 --logfile $tunnelLog
