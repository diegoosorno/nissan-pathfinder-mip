<#
.SYNOPSIS
    Compila y despliega el firmware del ESP32 MIP Emulator (ESP-IDF/PlatformIO o Arduino).

.DESCRIPTION
    Soporta ambos firmwares del repositorio:
      - `-Target Idf` (por defecto): `esp32_mip_idf/` (PlatformIO + ESP-IDF 5.3.1,
        emulador completo de Smartphone: CoD + A2DP + HFP AG + SDP MIP 128-bit).
      - `-Target Arduino`: `esp32_mip_emulator/` (sketch legacy con arduino-cli).

    Lee `OTA_PASSWORD` directamente desde `config.h`, valida el magic byte `0xE9`
    del binario de aplicación antes de subirlo y usa `curl.exe -H "Expect:"` para
    OTA HTTP confiable.

.EXAMPLE
    .\deploy.ps1 -Action Compile
.EXAMPLE
    .\deploy.ps1 -Action UploadUsb -Port COM4
.EXAMPLE
    .\deploy.ps1 -Action OtaHttp -HostAddr 192.168.1.50
.EXAMPLE
    .\deploy.ps1 -Target Arduino -Action Compile
#>
[CmdletBinding()]
param(
    [ValidateSet("Compile", "OtaHttp", "OtaUdp", "UploadUsb", "Status")]
    [string]$Action = "Compile",

    [ValidateSet("Idf", "Arduino")]
    [string]$Target = "Idf",

    [string]$HostAddr = "",

    [string]$Port = "COM4",

    [string]$OtaKey = "",

    [switch]$SkipCompile
)

Set-StrictMode -Version Latest
$ErrorActionPreference = "Stop"

$RepoRoot = Split-Path -Parent $MyInvocation.MyCommand.Path

if ($Target -eq "Idf") {
    $ProjDir     = Join-Path $RepoRoot "esp32_mip_idf"
    $ConfigH     = Join-Path $ProjDir "main\config.h"
    $VersionFile = Join-Path $ProjDir "main\web_server.h"
    $AppBin      = Join-Path $ProjDir ".pio\build\esp32dev\firmware.bin"
} else {
    $ProjDir     = Join-Path $RepoRoot "esp32_mip_emulator"
    $BuildDir    = Join-Path $ProjDir "build"
    $ConfigH     = Join-Path $ProjDir "config.h"
    $VersionFile = Join-Path $ProjDir "esp32_mip_emulator.ino"
    $AppBin      = Join-Path $BuildDir "esp32_mip_emulator.ino.bin"
    # min_spiffs en ESP32 4 MB: dos slots OTA (ota_0 + ota_1) de 1.96 MB cada uno.
    $Fqbn        = "esp32:esp32:esp32:PartitionScheme=min_spiffs"
}

function Find-Pio {
    $cmd = Get-Command pio -ErrorAction SilentlyContinue
    if ($cmd) { return $cmd.Source }
    $fallback = Join-Path $env:USERPROFILE ".platformio\penv\Scripts\pio.exe"
    if (Test-Path $fallback) { return $fallback }
    throw "No se encontró PlatformIO ('pio.exe'). Instálalo o usa -Target Arduino."
}

function Find-ArduinoCli {
    $cmd = Get-Command arduino-cli -ErrorAction SilentlyContinue
    if ($cmd) { return $cmd.Source }
    $fallback = Join-Path $env:TEMP "opencode\arduino-cli-bin\arduino-cli.exe"
    if (Test-Path $fallback) { return $fallback }
    throw "No se encontró 'arduino-cli'. Instálalo o agrégalo al PATH."
}

function Get-ConfigDefine([string]$FilePath, [string]$DefineName) {
    if (-not (Test-Path $FilePath)) { return "" }
    $content = Get-Content $FilePath -Raw
    $pattern = "(?m)^\s*#define\s+$DefineName\s+`"([^`"]*)`""
    $m = [regex]::Match($content, $pattern)
    if ($m.Success) { return $m.Groups[1].Value }
    return ""
}

# Si no se pasó -HostAddr, leer ESP32_HOST de config.h local (ignorado por Git) o usar mDNS
if (-not $HostAddr) {
    $HostAddr = Get-ConfigDefine $ConfigH "ESP32_HOST"
    if (-not $HostAddr) { $HostAddr = "mip-esp32.local" }
}

function Assert-AppBinary([string]$BinPath) {
    if (-not (Test-Path $BinPath)) {
        throw "No existe el binario de aplicación: $BinPath"
    }
    $bytes = [System.IO.File]::ReadAllBytes($BinPath)
    if ($bytes.Length -lt 1024 -or $bytes[0] -ne 0xE9) {
        $magic = if ($bytes.Length -gt 0) { "0x{0:X2}" -f $bytes[0] } else { "vacío" }
        throw "Binario inválido ($BinPath): primer byte=$magic (esperado 0xE9 de imagen de aplicación)."
    }
    return $bytes.Length
}

function Get-SafeIdfDir([string]$SourceDir) {
    # ESP-IDF/CMake rechaza rutas con espacios (ej. "nissan pathfinder").
    # Creamos un junction NTFS sin espacios en %TEMP%\mip_idf apuntando al proyecto real.
    if ($SourceDir -notmatch '\s') { return $SourceDir }
    $linkPath = Join-Path $env:TEMP "mip_idf"
    if (Test-Path $linkPath) {
        $item = Get-Item $linkPath -Force
        if (-not ($item.Attributes -band [IO.FileAttributes]::ReparsePoint)) {
            throw "Existe $linkPath y no es un junction. Bórralo manualmente."
        }
        $target = ($item.Target | Select-Object -First 1)
        if ($target -ne $SourceDir) {
            cmd /c rmdir "$linkPath" | Out-Null
            cmd /c mklink /J "$linkPath" "$SourceDir" | Out-Null
        }
    } else {
        cmd /c mklink /J "$linkPath" "$SourceDir" | Out-Null
    }
    return $linkPath
}

function Invoke-Compile {
    if (-not (Test-Path $ConfigH)) {
        throw "Falta $ConfigH. Copia el archivo config.h.example correspondiente a config.h y configura tus credenciales."
    }
    $fwVer = Get-ConfigDefine $VersionFile "FW_VERSION"

    if ($Target -eq "Idf") {
        $pio = Find-Pio
        $idfDir = Get-SafeIdfDir $ProjDir
        Write-Host "[BUILD-IDF] Compilando ESP32 MIP Smartphone Emulator v$fwVer con PlatformIO ($idfDir)..." -ForegroundColor Cyan
        & $pio run -d $idfDir
        if ($LASTEXITCODE -ne 0) {
            throw "La compilación PlatformIO/ESP-IDF falló con código $LASTEXITCODE."
        }
    } else {
        $acli = Find-ArduinoCli
        New-Item -ItemType Directory -Force -Path $BuildDir | Out-Null
        Write-Host "[BUILD-ARDUINO] Compilando ESP32 MIP Emulator v$fwVer con arduino-cli..." -ForegroundColor Cyan
        & $acli compile --fqbn $Fqbn $ProjDir --output-dir $BuildDir
        if ($LASTEXITCODE -ne 0) {
            throw "La compilación arduino-cli falló con código $LASTEXITCODE."
        }
    }

    $info = Get-Item $AppBin
    Write-Host ("[BUILD] OK: {0} ({1:N0} bytes)" -f $AppBin, $info.Length) -ForegroundColor Green
}

function Show-RemoteStatus([string]$TargetHost) {
    $url = "http://$TargetHost/api/status"
    Write-Host "[STATUS] GET $url" -ForegroundColor Cyan
    $resp = Invoke-RestMethod -Uri $url -TimeoutSec 8
    Write-Host "  $resp" -ForegroundColor Green
    return $resp
}

# --- Flujo principal ---
if ($Action -eq "Status") {
    Show-RemoteStatus $HostAddr | Out-Null
    exit 0
}

if (-not $SkipCompile) {
    Invoke-Compile
}

if ($Action -eq "Compile") {
    exit 0
}

$expectedVer = Get-ConfigDefine $VersionFile "FW_VERSION"

if ($Action -eq "UploadUsb") {
    if ($Target -eq "Idf") {
        $pio = Find-Pio
        $idfDir = Get-SafeIdfDir $ProjDir
        Write-Host "[USB-IDF] Flasheando en $Port con PlatformIO ($idfDir)..." -ForegroundColor Cyan
        & $pio run -d $idfDir -t upload --upload-port $Port
        if ($LASTEXITCODE -ne 0) {
            throw "El flasheo PlatformIO por USB falló con código $LASTEXITCODE."
        }
    } else {
        $acli = Find-ArduinoCli
        Write-Host "[USB-ARDUINO] Flasheando en $Port..." -ForegroundColor Cyan
        & $acli upload --fqbn $Fqbn -p $Port --input-dir $BuildDir $ProjDir
        if ($LASTEXITCODE -ne 0) {
            throw "El flasheo por USB falló con código $LASTEXITCODE."
        }
    }
    Write-Host "[USB] Flasheo completado." -ForegroundColor Green
    exit 0
}

if ([string]::IsNullOrEmpty($OtaKey)) {
    $OtaKey = Get-ConfigDefine $ConfigH "OTA_PASSWORD"
}
if ([string]::IsNullOrEmpty($OtaKey)) {
    throw "No se pudo determinar OTA_PASSWORD. Pásalo con -OtaKey o defínelo en $ConfigH."
}

$binSize = Assert-AppBinary $AppBin

if ($Action -eq "OtaHttp") {
    # 1) Pausar reconexión BT esperando una ventana libre si corre firmware Arduino
    $paused = $false
    for ($try = 1; $try -le 6; $try++) {
        try {
            $pauseResp = Invoke-RestMethod -Method Post -Uri "http://$HostAddr/api/bt/pause" -TimeoutSec 5
            Write-Host "[OTA-HTTP] Pre-pausa BT OK: $pauseResp" -ForegroundColor Yellow
            $paused = $true
            break
        } catch {
            $statusCode = $null
            if ($_.Exception.Response) {
                $statusCode = [int]$_.Exception.Response.StatusCode
            }
            if ($statusCode -eq 404) {
                Write-Host "[OTA-HTTP] /api/bt/pause no existe; continuando..." -ForegroundColor DarkYellow
                break
            }
            Write-Host "  [OTA-HTTP] Esperando ventana libre de BT ($try/6)..." -ForegroundColor DarkGray
            Start-Sleep -Seconds 4
        }
    }
    if ($paused) { Start-Sleep -Seconds 1 }

    # 2) Subir binario por POST streaming con curl.exe (-H "Expect:" evita Expect: 100-continue)
    $otaUrl = "http://$HostAddr/api/firmware"
    Write-Host ("[OTA-HTTP] Enviando {0:N0} bytes a {1}..." -f $binSize, $otaUrl) -ForegroundColor Cyan

    $curlCmd = Get-Command curl.exe -ErrorAction SilentlyContinue
    if ($curlCmd) {
        $curlOut = & $curlCmd.Source -sS --max-time 90 -w "`nHTTP_STATUS:%{http_code}" `
            -X POST `
            -H "X-Key: $OtaKey" `
            -H "Expect:" `
            -H "Content-Type: application/octet-stream" `
            --data-binary "@$AppBin" `
            $otaUrl
        if ($LASTEXITCODE -ne 0) {
            throw "curl.exe falló con código $LASTEXITCODE durante el OTA HTTP."
        }
        $outText = ($curlOut -join "`n").Trim()
        $httpCode = 0
        if ($outText -match "HTTP_STATUS:(\d+)$") {
            $httpCode = [int]$Matches[1]
            $outText = ($outText -replace "\r?\n?HTTP_STATUS:\d+$", "").Trim()
        }
        if ($httpCode -ne 200) {
            throw "OTA HTTP rechazado (HTTP $httpCode): $outText"
        }
        Write-Host "[OTA-HTTP] Respuesta ESP32 (HTTP 200): $outText" -ForegroundColor Green
    } else {
        [System.Net.ServicePointManager]::Expect100Continue = $false
        $res = Invoke-RestMethod -Method Post -Uri $otaUrl `
            -Headers @{ "X-Key" = $OtaKey } `
            -InFile $AppBin `
            -ContentType "application/octet-stream" `
            -TimeoutSec 90
        Write-Host "[OTA-HTTP] Respuesta ESP32: $res" -ForegroundColor Green
    }

    # 3) Esperar reinicio y confirmar FW_VERSION
    Write-Host "[OTA-HTTP] Esperando reinicio del ESP32 para confirmar v$expectedVer..." -ForegroundColor Cyan
    Start-Sleep -Seconds 5
    $verified = $false
    for ($i = 1; $i -le 10; $i++) {
        try {
            $st = Show-RemoteStatus $HostAddr
            if ($st -match "FW:\s*$([regex]::Escape($expectedVer))(\s|$)") {
                Write-Host "[OTA-HTTP] Verificado: ESP32 corriendo v$expectedVer." -ForegroundColor Green
                $verified = $true
                break
            }
        } catch {
            Write-Host "  Reintento $i/10 esperando reconexión HTTP..." -ForegroundColor DarkGray
        }
        Start-Sleep -Seconds 3
    }
    if (-not $verified) {
        Write-Warning "No se pudo confirmar v$expectedVer tras el reinicio. Revisa manualmente: .\deploy.ps1 -Action Status -HostAddr $HostAddr"
    }
    exit 0
}

if ($Action -eq "OtaUdp") {
    $espota = Join-Path $env:LOCALAPPDATA "Arduino15\packages\esp32\hardware\esp32\3.3.12\tools\espota.exe"
    if (-not (Test-Path $espota)) {
        throw "No se encontró espota.exe en $espota"
    }
    Write-Host "[OTA-UDP] Enviando $AppBin a ${HostAddr}:8266..." -ForegroundColor Cyan
    & $espota -i $HostAddr -p 8266 -a $OtaKey -f $AppBin
    if ($LASTEXITCODE -ne 0) {
        throw "espota.exe falló con código $LASTEXITCODE. Prueba -Action OtaHttp."
    }
    Write-Host "[OTA-UDP] Completado." -ForegroundColor Green
}
