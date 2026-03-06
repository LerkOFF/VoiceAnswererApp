# Скрипт отключения Vulkan в Android Emulator (устраняет краш с RTSS/vulkan-1.dll)
# Запуск: правый клик -> "Выполнить с помощью PowerShell" или: powershell -ExecutionPolicy Bypass -File fix-emulator-vulkan.ps1

$androidHome = $env:USERPROFILE + "\.android"
$iniPath = Join-Path $androidHome "advancedFeatures.ini"

if (-not (Test-Path $androidHome)) {
    New-Item -ItemType Directory -Path $androidHome -Force | Out-Null
}

$content = @"
# Vulkan off for emulator (fixes crash with RTSS/vulkan-1.dll). Created by fix-emulator-vulkan.ps1
Vulkan = off
GLDirectMem = on
"@

Set-Content -Path $iniPath -Value $content -Encoding UTF8
Write-Host "OK: $iniPath" -ForegroundColor Green
Write-Host "Vulkan disabled. Restart the emulator (close all emulator windows and run again)." -ForegroundColor Yellow
