<#
.SYNOPSIS
    Unified build and release packager for OpenIT5 apps.
.DESCRIPTION
    Builds each OpenIT5 ecosystem app by invoking its `build.ps1`, copies the resulting
    `.apk` and `.epk` artifacts into the output directory (default: `release_dist/`),
    generates `SHA256SUMS.txt`, and prints instructions for publishing to GitHub Releases.
.PARAMETER SkipCompanion
    Skips building `openit5_companion` even when its directory is present.
.PARAMETER OutputDir
    Destination directory for release artifacts and `SHA256SUMS.txt`.
    Default: `release_dist` (relative to the repository root).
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
        Name      = "openit5_maps"
        Dir       = "openit5_maps"
        Required  = $true
        Artifacts = @(
            @{ Src = "build\openit5_maps.epk"; Dst = "openit5_maps.epk" },
            @{ Src = "build\openit5_maps.apk"; Dst = "openit5_maps.apk" }
        )
    },
    @{
        Name      = "openit5_weather"
        Dir       = "openit5_weather"
        Required  = $true
        Artifacts = @(
            @{ Src = "build\openit5_weather.epk"; Dst = "openit5_weather.epk" },
            @{ Src = "build\openit5_weather.apk"; Dst = "openit5_weather.apk" }
        )
    },
    @{
        Name      = "openit5_media"
        Dir       = "openit5_media"
        Required  = $true
        Artifacts = @(
            @{ Src = "build\openit5_media.epk"; Dst = "openit5_media.epk" },
            @{ Src = "build\openit5_media.apk"; Dst = "openit5_media.apk" }
        )
    },
    @{
        Name      = "openit5_offroad"
        Dir       = "openit5_offroad"
        Required  = $true
        Artifacts = @(
            @{ Src = "build\openit5_offroad.epk"; Dst = "openit5_offroad.epk" },
            @{ Src = "build\openit5_offroad.apk"; Dst = "openit5_offroad.apk" }
        )
    },
    @{
        Name      = "openit5_launcher"
        Dir       = "openit5_launcher"
        Required  = $true
        Artifacts = @(
            @{ Src = "build\openit5_launcher.epk"; Dst = "openit5_launcher.epk" },
            @{ Src = "build\openit5_launcher.apk"; Dst = "openit5_launcher.apk" }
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
Write-Host "  Companion : $(if ($SkipCompanion) { 'SKIPPED (-SkipCompanion)' } else { 'ENABLED (if present)' })"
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
        Write-Host ">> [$name] Skipped via -SkipCompanion." -ForegroundColor Yellow
        $skippedProjects.Add($name)
        Write-Host ""
        continue
    }

    if (-not (Test-Path $buildScript)) {
        if ($proj.Required) {
            throw "Required build script not found: $buildScript"
        } else {
            Write-Host ">> [$name] Not found ($buildScript); skipped." -ForegroundColor Yellow
            $skippedProjects.Add($name)
            Write-Host ""
            continue
        }
    }

    Write-Host ">> Building $name ($buildScript) ..." -ForegroundColor Green
    & powershell -NoProfile -ExecutionPolicy Bypass -File $buildScript
    if ($LASTEXITCODE -ne 0) {
        throw "Build failed for $name (exit code $LASTEXITCODE)."
    }

    foreach ($art in $proj.Artifacts) {
        $srcPath = Join-Path $projDir $art.Src
        if (-not (Test-Path $srcPath)) {
            throw "Expected artifact not found after building ${name}: $srcPath"
        }
        $dstPath = Join-Path $DistDir $art.Dst
        Copy-Item -Path $srcPath -Destination $dstPath -Force
        $copiedFiles.Add($dstPath)
        Write-Host "   + Copied -> $($art.Dst)"
    }
    Write-Host ""
}

if ($copiedFiles.Count -eq 0) {
    throw "No release artifacts were generated."
}

# Generate alphabetically sorted SHA256SUMS.txt (compatible with sha256sum -c)
$sortedArtifacts = $copiedFiles | Sort-Object { Split-Path -Leaf $_ }
$shaLines = New-Object System.Collections.Generic.List[string]
$summaryRows = New-Object System.Collections.Generic.List[object]

foreach ($filePath in $sortedArtifacts) {
    $item = Get-Item $filePath
    $hash = (Get-FileHash -Path $filePath -Algorithm SHA256).Hash.ToLowerInvariant()
    $shaLines.Add("$hash  $($item.Name)")
    $summaryRows.Add([PSCustomObject]@{
        File   = $item.Name
        Bytes  = $item.Length
        KB     = [math]::Round($item.Length / 1024.0, 2)
        SHA256 = $hash.Substring(0, 16) + "..."
    })
}

$shaFile = Join-Path $DistDir "SHA256SUMS.txt"
$utf8NoBom = New-Object System.Text.UTF8Encoding($false)
[System.IO.File]::WriteAllText($shaFile, (($shaLines -join "`n") + "`n"), $utf8NoBom)

$shaItem = Get-Item $shaFile
$summaryRows.Add([PSCustomObject]@{
    File   = $shaItem.Name
    Bytes  = $shaItem.Length
    KB     = [math]::Round($shaItem.Length / 1024.0, 2)
    SHA256 = "(checksums)"
})

Write-Host "============================================================" -ForegroundColor Cyan
Write-Host "  RELEASE ARTIFACTS SUMMARY" -ForegroundColor Cyan
Write-Host "============================================================" -ForegroundColor Cyan
$summaryRows | Format-Table -AutoSize

if ($skippedProjects.Count -gt 0) {
    Write-Host "Skipped projects: $($skippedProjects -join ', ')" -ForegroundColor Yellow
    Write-Host ""
}

Write-Host "SHA256SUMS.txt written to: $shaFile" -ForegroundColor Green
Write-Host ""
Write-Host "============================================================" -ForegroundColor Cyan
Write-Host "  GITHUB RELEASES UPLOAD INSTRUCTIONS" -ForegroundColor Cyan
Write-Host "============================================================" -ForegroundColor Cyan
Write-Host "Option A — GitHub CLI (gh):"
Write-Host "  gh release create v1.1.0 `"$DistDir\*`" --title `"OpenIT5 v1.1.0`" --notes `"Official OpenIT5 release for Nissan/Infiniti IT Gen 5.`""
Write-Host ""
Write-Host "Option B — GitHub web UI:"
Write-Host "  1. Open your repository on GitHub -> Releases -> Draft a new release."
Write-Host "  2. Create a tag (e.g., v1.1.0) and write release notes."
Write-Host "  3. Drag and drop all files inside '$DistDir' (including SHA256SUMS.txt)."
Write-Host "  4. Publish the release. OpenIT5 Companion will detect the new APKs and SHA-256 checksums automatically."
Write-Host ""
