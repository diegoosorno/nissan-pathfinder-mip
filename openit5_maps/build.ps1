<#
.SYNOPSIS
    Compiles `openit5_maps` (pure Java Android 2.3.7 API 10) and packages it as `.apk` and `.epk`
    for Nissan / Infiniti IT Gen 5 (App Garage / InTouch).
#>
[CmdletBinding()]
param(
    [string]$JavaHome   = "C:\Program Files\Microsoft\jdk-17.0.20.101-hotspot",
    [string]$AndroidSdk = (Join-Path $env:LOCALAPPDATA "Android\Sdk")
)

Set-StrictMode -Version Latest
$ErrorActionPreference = "Stop"

$AppDir   = Split-Path -Parent $MyInvocation.MyCommand.Path
$RepoRoot = Split-Path -Parent $AppDir
$BuildDir = Join-Path $AppDir "build"
$ClsDir   = Join-Path $BuildDir "classes"
$DexDir   = Join-Path $BuildDir "dex"

$BtDir    = Join-Path $AndroidSdk "build-tools\34.0.0"
$AndJar   = Join-Path $AndroidSdk "platforms\android-34\android.jar"
$Javac    = Join-Path $JavaHome "bin\javac.exe"
$Jar      = Join-Path $JavaHome "bin\jar.exe"
$Keytool  = Join-Path $JavaHome "bin\keytool.exe"
$Aapt     = Join-Path $BtDir "aapt.exe"
$Zipalign = Join-Path $BtDir "zipalign.exe"
$Apksign  = Join-Path $BtDir "apksigner.bat"
$D8       = Join-Path $BtDir "d8.bat"

$EpkTool  = Join-Path $RepoRoot "appgarage-dash\tools\epk_tool.py"
$ObuCert  = Join-Path $RepoRoot "appgarage-dash\keys\obu_cert.pem"

foreach ($req in @($Javac, $Aapt, $D8, $Zipalign, $Apksign, $AndJar, $EpkTool, $ObuCert)) {
    if (-not (Test-Path $req)) { throw "Falta herramienta requerida: $req" }
}

$env:JAVA_HOME = $JavaHome
$vc = [int][double]::Parse((Get-Date -UFormat %s))

if (Test-Path $BuildDir) { Remove-Item $BuildDir -Recurse -Force }
New-Item -ItemType Directory -Force $ClsDir, $DexDir | Out-Null

Write-Host "== [1/6] javac (--release 8, API 10) =="
$javaFiles = @(Get-ChildItem (Join-Path $AppDir "src") -Recurse -Filter "*.java" | ForEach-Object { $_.FullName })
& $Javac -encoding UTF-8 --release 8 -g -d $ClsDir -classpath $AndJar @javaFiles
if ($LASTEXITCODE -ne 0) { throw "javac falló" }

Write-Host "== [2/6] d8 -> classes.dex (min-api 10) =="
$classesJar = Join-Path $BuildDir "classes.jar"
& $Jar cf $classesJar -C $ClsDir .
if ($LASTEXITCODE -ne 0) { throw "jar falló" }
& $D8 --min-api 10 --lib $AndJar --output $DexDir $classesJar
if ($LASTEXITCODE -ne 0) { throw "d8 falló" }

Write-Host "== [3/6] aapt package (versionCode=$vc) =="
$manifestSrc = Get-Content (Join-Path $AppDir "AndroidManifest.xml") -Raw
$manifestOut = Join-Path $BuildDir "AndroidManifest.xml"
($manifestSrc -replace 'android:versionCode="[0-9]+"', "android:versionCode=`"$vc`"") | Set-Content -Encoding UTF8 $manifestOut

$unsignedApk = Join-Path $BuildDir "openit5_maps.unsigned.apk"
& $Aapt package -f -M $manifestOut -S (Join-Path $AppDir "res") -I $AndJar -F $unsignedApk
if ($LASTEXITCODE -ne 0) { throw "aapt package falló" }

Push-Location $DexDir
try {
    & $Aapt add $unsignedApk classes.dex | Out-Null
    if ($LASTEXITCODE -ne 0) { throw "aapt add classes.dex falló" }
} finally {
    Pop-Location
}

Write-Host "== [4/6] zipalign =="
$alignedApk = Join-Path $BuildDir "openit5_maps.aligned.apk"
& $Zipalign -f -p 4 $unsignedApk $alignedApk
if ($LASTEXITCODE -ne 0) { throw "zipalign falló" }

Write-Host "== [5/6] apksigner (v1 para Android 2.3.7 API 10) =="
$ks = Join-Path $AppDir "keystore.ks"
if (-not (Test-Path $ks)) {
    & $Keytool -genkeypair -keystore $ks -alias openit5maps -keyalg RSA -keysize 2048 `
        -validity 10000 -storepass android -keypass android -dname "CN=OpenIT5Maps" | Out-Null
}
$signedApk = Join-Path $BuildDir "openit5_maps.apk"
& $Apksign sign --ks $ks --ks-pass pass:android --key-pass pass:android `
    --min-sdk-version 10 --v1-signing-enabled true --v2-signing-enabled true `
    --out $signedApk $alignedApk
if ($LASTEXITCODE -ne 0) { throw "apksigner falló" }

Write-Host "== [6/6] epk_tool.py -> openit5_maps.epk =="
$epkOut = Join-Path $BuildDir "openit5_maps.epk"
python $EpkTool build $signedApk $epkOut --cert $ObuCert
if ($LASTEXITCODE -ne 0) { throw "epk_tool.py falló" }

Write-Host ""
Write-Host "LISTO -> $epkOut"
Get-Item $signedApk, $epkOut | Select-Object Name, Length | Format-Table -AutoSize
