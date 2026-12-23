<#
.SYNOPSIS
    Orquestador unificado de compilación y empaquetado de releases para OpenIT5.
.DESCRIPTION
    Compila cada componente del ecosistema OpenIT5 invocando su `build.ps1`, copia los
    artefactos `.apk` y `.epk` resultantes con nombres limpios en el directorio de salida
    (por defecto `release_dist/`), genera `SHA256SUMS.txt` y muestra una tabla resumen
    con instrucciones para publicar en GitHub Releases.
.PARAMETER SkipCompanion
    Omite la compilación de `openit5_companion` aunque el directorio esté presente.
.PARAMETER OutputDir
    Directorio donde se copiarán los artefactos finales y `SHA256SUMS.txt`.
    Por defecto: `release_dist` (relativo a la raíz del repositorio).
#>
[CmdletBinding()]
param(
    [switch]$SkipCompanion,
    [string]$OutputDir = "release_dist"
)

Set-StrictMode -Version Latest
$ErrorActionPreference = "Stop"

$RepoRoot = Split-Path -Parent $MyInvocation.MyCommand.Path
if ([System.IO.Path]::IsPathRooted($OutputDir)) {
    $DistDir = $OutputDir
} else {
    $DistDir = Join-Path $RepoRoot $OutputDir
}

$projects = @(
    @{
        Name      = "openit5_store"
        Dir       = "openit5_store"
        Required  = $true
        Artifacts = @(
            @{ Src = "build\openit5_store.epk"; Dst = "openit5_store.epk" },
            @{ Src = "build\openit5_store.apk"; Dst = "openit5_store.apk" }
        )
    },
    @{
        Name      = "dashboard_r52"
        Dir       = "dashboard_r52"
        Required  = $true
        Artifacts = @(
            @{ Src = "build\dashboard_r52.epk"; Dst = "dashboard_r52.epk" },
            @{ Src = "build\dashboard_r52.apk"; Dst = "dashboard_r52.apk" }
        )
    },
    @{
        Name      = "pathfinder_inspector"
        Dir       = "pathfinder_inspector"
        Required  = $true
        Artifacts = @(
            @{ Src = "build\pathfinder_inspector.epk"; Dst = "pathfinder_inspector.epk" },
            @{ Src = "build\pathfinder_inspector.apk"; Dst = "pathfinder_inspector.apk" }
        )
    },
    @{
        Name      = "openit5_companion"
        Dir       = "openit5_companion"
        Required  = $false
        IsComp    = $true
        Artifacts = @(
            @{ Src = "build\openit5_companion.apk"; Dst = "openit5_companion.apk" }
        )
    }
)

Write-Host "============================================================" -ForegroundColor Cyan
Write-Host "  OpenIT5 Release Orchestrator" -ForegroundColor Cyan
Write-Host "  RepoRoot  : $RepoRoot"
Write-Host "  OutputDir : $DistDir"
Write-Host "  Companion : $(if ($SkipCompanion) { 'OMITIDO (-SkipCompanion)' } else { 'HABILITADO (si existe)' })"
Write-Host "============================================================" -ForegroundColor Cyan
Write-Host ""

if (Test-Path $DistDir) {
    Remove-Item -Path $DistDir -Recurse -Force
}
New-Item -ItemType Directory -Force -Path $DistDir | Out-Null

$copiedFiles = New-Object System.Collections.Generic.List[string]
$skippedProjects = New-Object System.Collections.Generic.List[string]

foreach ($proj in $projects) {
    $name = $proj.Name
    $projDir = Join-Path $RepoRoot $proj.Dir
    $buildScript = Join-Path $projDir "build.ps1"

    if ($proj.ContainsKey("IsComp") -and $proj.IsComp -and $SkipCompanion) {
        Write-Host ">> [$name] Omitido por -SkipCompanion." -ForegroundColor Yellow
        $skippedProjects.Add($name)
        Write-Host ""
        continue
    }

    if (-not (Test-Path $buildScript)) {
        if ($proj.Required) {
            throw "No se encontró el script requerido: $buildScript"
        } else {
            Write-Host ">> [$name] No encontrado ($buildScript); omitido." -ForegroundColor Yellow
            $skippedProjects.Add($name)
            Write-Host ""
            continue
        }
    }

    Write-Host ">> Compilando $name ($buildScript) ..." -ForegroundColor Green
    & powershell -NoProfile -ExecutionPolicy Bypass -File $buildScript
    if ($LASTEXITCODE -ne 0) {
        throw "Falló la compilación de $name (exit code $LASTEXITCODE)."
    }

    foreach ($art in $proj.Artifacts) {
        $srcPath = Join-Path $projDir $art.Src
        if (-not (Test-Path $srcPath)) {
            throw "Artefacto esperado no encontrado tras compilar ${name}: $srcPath"
        }
        $dstPath = Join-Path $DistDir $art.Dst
        Copy-Item -Path $srcPath -Destination $dstPath -Force
        $copiedFiles.Add($dstPath)
        Write-Host "   + Copiado -> $($art.Dst)"
    }
    Write-Host ""
}

if ($copiedFiles.Count -eq 0) {
    throw "No se generó ningún artefacto de release."
}

# Generar SHA256SUMS.txt ordenado alfabéticamente (formato estándar compatible con sha256sum -c)
$sortedArtifacts = $copiedFiles | Sort-Object { Split-Path -Leaf $_ }
$shaLines = New-Object System.Collections.Generic.List[string]
$summaryRows = New-Object System.Collections.Generic.List[object]

foreach ($filePath in $sortedArtifacts) {
    $item = Get-Item $filePath
    $hash = (Get-FileHash -Path $filePath -Algorithm SHA256).Hash.ToLowerInvariant()
    $shaLines.Add("$hash  $($item.Name)")
    $summaryRows.Add([PSCustomObject]@{
        Archivo = $item.Name
        Bytes   = $item.Length
        KB      = [math]::Round($item.Length / 1024.0, 2)
        SHA256  = $hash.Substring(0, 16) + "..."
    })
}

$shaFile = Join-Path $DistDir "SHA256SUMS.txt"
$utf8NoBom = New-Object System.Text.UTF8Encoding($false)
[System.IO.File]::WriteAllText($shaFile, (($shaLines -join "`n") + "`n"), $utf8NoBom)

$shaItem = Get-Item $shaFile
$summaryRows.Add([PSCustomObject]@{
    Archivo = $shaItem.Name
    Bytes   = $shaItem.Length
    KB      = [math]::Round($shaItem.Length / 1024.0, 2)
    SHA256  = "(checksums)"
})

Write-Host "============================================================" -ForegroundColor Cyan
Write-Host "  RESUMEN DE ARTEFACTOS DE RELEASE" -ForegroundColor Cyan
Write-Host "============================================================" -ForegroundColor Cyan
$summaryRows | Format-Table -AutoSize

if ($skippedProjects.Count -gt 0) {
    Write-Host "Proyectos omitidos: $($skippedProjects -join ', ')" -ForegroundColor Yellow
    Write-Host ""
}

Write-Host "SHA256SUMS.txt generado en: $shaFile" -ForegroundColor Green
Write-Host ""
Write-Host "============================================================" -ForegroundColor Cyan
Write-Host "  INSTRUCCIONES PARA SUBIR A GITHUB RELEASES" -ForegroundColor Cyan
Write-Host "============================================================" -ForegroundColor Cyan
Write-Host "Opción A — Usando GitHub CLI (gh):"
Write-Host "  gh release create v1.0.0 `"$DistDir\*`" --title `"OpenIT5 v1.0.0`" --notes `"Release oficial de OpenIT5 para Nissan/Infiniti IT Gen 5.`""
Write-Host ""
Write-Host "Opción B — Interfaz web de GitHub:"
Write-Host "  1. Abre tu repositorio en GitHub -> Releases -> Draft a new release."
Write-Host "  2. Crea el tag (ej. v1.0.0) y redacta las notas de la versión."
Write-Host "  3. Arrastra todos los archivos dentro de '$DistDir' (incluyendo SHA256SUMS.txt)."
Write-Host "  4. Publica el release. OpenIT5 Companion detectará los nuevos .apk y SHA-256 automáticamente."
Write-Host ""
