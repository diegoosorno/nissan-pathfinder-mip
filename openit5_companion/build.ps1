<#
.SYNOPSIS
    Compila `openit5_companion` (Android moderno minSdk 26 / targetSdk 34, Java puro)
    para teléfonos Android 8–16 sin requerir Gradle ni Android Studio.
#>
[CmdletBinding()]
param(
    [string]$JavaHome   = "C:\Program Files\Microsoft\jdk-17.0.20.101-hotspot",
    [string]$AndroidSdk = (Join-Path $env:LOCALAPPDATA "Android\Sdk")
)

Set-StrictMode -Version Latest
$ErrorActionPreference = "Stop"

$AppDir   = Split-Path -Parent $MyInvocation.MyCommand.Path
$BuildDir = Join-Path $AppDir "build"
$ClsDir   = Join-Path $BuildDir "classes"
$DexDir   = Join-Path $BuildDir "dex"

$BtDir    = Join-Path $AndroidSdk "build-tools\34.0.0"
$AndJar   = Join-Path $AndroidSdk "platforms\android-34\android.jar"
$Javac    = Join-Path $JavaHome "bin\javac.exe"
$Keytool  = Join-Path $JavaHome "bin\keytool.exe"
$Aapt     = Join-Path $BtDir "aapt.exe"
$Zipalign = Join-Path $BtDir "zipalign.exe"
$Apksign  = Join-Path $BtDir "apksigner.bat"
$D8       = Join-Path $BtDir "d8.bat"

foreach ($req in @($Javac, $Aapt, $D8, $Zipalign, $Apksign, $AndJar)) {
    if (-not (Test-Path $req)) { throw "Falta herramienta requerida: $req" }
}

$env:JAVA_HOME = $JavaHome
$vc = [int][double]::Parse((Get-Date -UFormat %s))

if (Test-Path $BuildDir) { Remove-Item $BuildDir -Recurse -Force }
New-Item -ItemType Directory -Force $ClsDir, $DexDir | Out-Null

Write-Host "== [1/5] javac (--release 8, Android API 34) =="
$javaFiles = @(Get-ChildItem (Join-Path $AppDir "src") -Recurse -Filter "*.java" | ForEach-Object { $_.FullName })
& $Javac -encoding UTF-8 --release 8 -g -d $ClsDir -classpath $AndJar @javaFiles
if ($LASTEXITCODE -ne 0) { throw "javac falló" }

Write-Host "== [2/5] d8 -> classes.dex (min-api 26) =="
$classFiles = @(Get-ChildItem $ClsDir -Recurse -Filter "*.class" | ForEach-Object { $_.FullName })
& $D8 --min-api 26 --lib $AndJar --output $DexDir @classFiles
if ($LASTEXITCODE -ne 0) { throw "d8 falló" }

Write-Host "== [3/5] aapt package (versionCode=$vc) =="
$manifestSrc = Get-Content (Join-Path $AppDir "AndroidManifest.xml") -Raw
$manifestOut = Join-Path $BuildDir "AndroidManifest.xml"
($manifestSrc -replace 'android:versionCode="[0-9]+"', "android:versionCode=`"$vc`"") | Set-Content -Encoding UTF8 $manifestOut

$unsignedApk = Join-Path $BuildDir "openit5_companion.unsigned.apk"
& $Aapt package -f -M $manifestOut -S (Join-Path $AppDir "res") -I $AndJar -F $unsignedApk
if ($LASTEXITCODE -ne 0) { throw "aapt package falló" }

Push-Location $DexDir
try {
    & $Aapt add $unsignedApk classes.dex | Out-Null
    if ($LASTEXITCODE -ne 0) { throw "aapt add classes.dex falló" }
} finally {
    Pop-Location
}

Write-Host "== [4/5] zipalign =="
$alignedApk = Join-Path $BuildDir "openit5_companion.aligned.apk"
& $Zipalign -f -p 4 $unsignedApk $alignedApk
if ($LASTEXITCODE -ne 0) { throw "zipalign falló" }

Write-Host "== [5/5] apksigner (v2+v3 para Android 10-16) =="
$ks = Join-Path $AppDir "keystore.ks"
if (-not (Test-Path $ks)) {
    & $Keytool -genkeypair -keystore $ks -alias openit5companion -keyalg RSA -keysize 2048 `
        -validity 10000 -storepass android -keypass android -dname "CN=OpenIT5Companion" | Out-Null
}
$signedApk = Join-Path $BuildDir "openit5_companion.apk"
& $Apksign sign --ks $ks --ks-pass pass:android --key-pass pass:android `
    --min-sdk-version 26 --v1-signing-enabled true --v2-signing-enabled true --v3-signing-enabled true `
    --out $signedApk $alignedApk
if ($LASTEXITCODE -ne 0) { throw "apksigner falló" }

Write-Host ""
Write-Host "LISTO -> $signedApk"
Get-Item $signedApk | Select-Object Name, Length | Format-Table -AutoSize
