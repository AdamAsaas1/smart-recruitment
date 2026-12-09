# Demarre l'application en local : base + RabbitMQ dans Docker, puis chaque service dans sa propre fenetre.
# Usage (depuis la racine du projet) :  .\scripts\demarrer-local.ps1
$root = Split-Path -Parent $PSScriptRoot
Set-Location $root

Write-Host "1) PostgreSQL + RabbitMQ (Docker)..." -ForegroundColor Cyan
docker compose up -d postgres rabbitmq

function Start-Module($module, $wait) {
    $name = Split-Path $module -Leaf
    Write-Host "   -> $name" -ForegroundColor Green
    Start-Process powershell -ArgumentList "-NoExit", "-Command", "`$host.UI.RawUI.WindowTitle='$name'; Set-Location '$root'; .\mvnw.cmd -pl $module spring-boot:run"
    Start-Sleep -Seconds $wait
}

Write-Host "2) Services (une fenetre par service)..." -ForegroundColor Cyan
Start-Module "infrastructure/discovery-server" 25
Start-Module "infrastructure/config-server" 25
Start-Module "infrastructure/api-gateway" 8
Start-Module "services/auth-service" 8
Start-Module "services/recruiter-service" 8
Start-Module "services/job-offer-service" 8
Start-Module "services/candidate-service" 8
Start-Module "services/application-service" 8
Start-Module "services/interview-service" 8
Start-Module "services/notification-service" 8

Write-Host "Termine. Eureka : http://localhost:8761  |  Gateway : http://localhost:8080" -ForegroundColor Yellow
