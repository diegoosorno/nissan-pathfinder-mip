<#
.SYNOPSIS
    Crea una imagen 1:1 (raw) de la SD del head unit Nissan Pathfinder y
    conserva una copia maestra intacta + una copia de trabajo para
    ingenieria inversa de mapas.

.DESCRIPTION
    Lee la SD completa (todas las particiones, via disco fisico) sin modificarla,
    guarda la imagen maestra en solo-lectura, crea una copia de trabajo para
    experiments de ingenieria inversa y registra metadatos (disco, particiones,
    volumen, SHA256). Opcionalmente re-lee la SD y compara hashes para
    confirmar integridad 1:1.

.EXAMPLE
    .\backup_sd.ps1 -DriveLetter E
    .\backup_sd.ps1 -DriveLetter E -Verify
    .\backup_sd.ps1 -DriveLetter E -SourcePath '\\.\PHYSICALDRIVE1'

.NOTES
    La SD NUNCA se escribe: todo el flujo es de solo lectura sobre la tarjeta.
    Si Windows pide formatear la SD al insertarla, di que NO.
#>
[CmdletBinding()]
param(
    [Parameter(Mandatory = $true)]
    [ValidatePattern('^[A-Za-z]{1,2}$')]
    [string]$DriveLetter,

    [string]$OutputDir = (Join-Path $PSScriptRoot 'sd_backup'),

    [ValidateRange(1, 64)]
    [int]$BufferSizeMB = 4,

    [string]$SourcePath,

    [switch]$Verify
)

$ErrorActionPreference = 'Stop'

<#
    Candidate source paths, in order of preference:
      1. Explicit -SourcePath (if given)
      2. \\.\PHYSICALDRIVE<n>  -> whole card, all partitions (preferred)
      3. \\.\<letter>:         -> volume only (fallback if physical drive
                                  read fails, e.g. multi-slot card readers)
    Each candidate is probed with a small read before the real backup, so a
    bad candidate (wrong LUN, dead slot) fails fast with a clear message
    instead of aborting mid-copy.
#>
function Resolve-SourcePath {
    param(
        [string]$Explicit,
        [string]$Letter,
        [object]$Disk,
        [int]$ProbeBytes = 65536
    )

    $candidates = @()
    if ($Explicit) { $candidates += $Explicit }
    if ($Disk)     { $candidates += "\\.\PHYSICALDRIVE$($Disk.Number)" }
    $candidates  += "\\.\$($Letter):"
    # Dedupe manteniendo orden (explícito primero, luego inferidos)
    $candidates = $candidates | Select-Object -Unique

    $probe = New-Object byte[] $ProbeBytes
    foreach ($path in $candidates) {
        try {
            $fs = [System.IO.File]::Open($path, 'Open', 'Read', 'ReadWrite')
            try {
                # Asignacion consumida en la condicion: el int de .Read() no filtra al pipeline
                if (($n = $fs.Read($probe, 0, $probe.Length)) -gt 0) {
                    Write-Host "Source OK: $path (probe read $n bytes)" -ForegroundColor Green
                    return $path
                }
                Write-Warning "Candidate $path returned 0 bytes; trying next..."
            } finally {
                $fs.Close()
            }
        } catch {
            Write-Warning "Candidate $path failed: $($_.Exception.Message); trying next..."
        }
    }

    throw @"
Could not read the SD from any candidate path. Tried:
$($candidates -join "`n")

Common causes:
  - Card not fully seated or dirty contacts (reseat it, try another slot).
  - Multi-slot/multi-LUN card reader: the card may live on a different
    PHYSICALDRIVE<n> than the one inferred from the drive letter.
  - Reader capacity limit vs card size (e.g. old reader vs 32+ GB card).
  - Failing card: verify with 'diskpart' -> 'list disk'.

Force a path explicitly if needed:
  .\backup_sd.ps1 -DriveLetter <letra> -SourcePath '\\.\PHYSICALDRIVE<n>'
  .\backup_sd.ps1 -DriveLetter <letra> -SourcePath '\\.\<letra>:'
"@
}

function Get-StreamHash {
    param(
        [System.IO.Stream]$Stream,
        [int]$BufferSize
    )
    $sha = [System.Security.Cryptography.SHA256]::Create()
    $buf = New-Object byte[] $BufferSize
    # Asignacion dentro de la condicion del while: el int que devuelve .Read()
    # se consume ahi y NO filtra al pipeline (evita que el resultado sea un array).
    while (($n = $Stream.Read($buf, 0, $buf.Length)) -gt 0) {
        $null = $sha.TransformBlock($buf, 0, $n, $null, 0)
    }
    $null = $sha.TransformFinalBlock([byte[]]@(), 0, 0)
    $hex = -join ($sha.Hash | ForEach-Object { $_.ToString('x2') })
    $sha.Dispose()
    return $hex
}

# --- 1) Localizar unidad ---
$letter = $DriveLetter.ToUpper()
$volume = Get-Volume -DriveLetter $letter -ErrorAction SilentlyContinue
if (-not $volume) {
    throw "No existe la unidad ${letter}: Conecta la SD y verifica la letra (Explorador de archivos o 'Get-Volume')."
}

$partition = Get-Partition -DriveLetter $letter -ErrorAction SilentlyContinue
$disk = $null
if ($partition) { $disk = Get-Disk -Number $partition.DiskNumber -ErrorAction SilentlyContinue }

# --- 2) Ruta de lectura: sonda de candidatos (disco fisico -> volumen) ---
$srcPath = Resolve-SourcePath -Explicit $SourcePath -Letter $letter -Disk $disk

# --- 3) Rutas de salida ---
$stamp = Get-Date -Format 'yyyyMMdd_HHmmss'
if (-not (Test-Path $OutputDir)) { New-Item -ItemType Directory -Path $OutputDir | Out-Null }
$imgPath  = Join-Path $OutputDir "SD_${letter}_${stamp}.img"
$workPath = Join-Path $OutputDir "SD_${letter}_${stamp}_TRABAJO.img"
$metaPath = Join-Path $OutputDir "SD_${letter}_${stamp}_metadata.txt"

Write-Host "Fuente           : $srcPath"
Write-Host "Imagen maestra   : $imgPath"
Write-Host "Copia de trabajo : $workPath"

$total = if ($disk) { $disk.Size } else { $volume.Size }

# --- 4) Lectura 1:1 + hash SHA256 en streaming (la SD no se escribe) ---
try {
    $fsIn = [System.IO.File]::Open($srcPath, 'Open', 'Read', 'ReadWrite')
} catch {
    throw "No se pudo abrir $srcPath para lectura. Ejecuta PowerShell como Administrador, o verifica que la SD este bien conectada. Detalle: $_"
}

$fsOut   = [System.IO.File]::Create($imgPath)
$sha     = [System.Security.Cryptography.SHA256]::Create()
$buf     = New-Object byte[] ($BufferSizeMB * 1MB)
$written = [long]0
try {
    while (($n = $fsIn.Read($buf, 0, $buf.Length)) -gt 0) {
        $null = $fsOut.Write($buf, 0, $n)
        $null = $sha.TransformBlock($buf, 0, $n, $null, 0)
        $written += $n
        if ($total -gt 0) {
            Write-Progress -Activity "Backup SD $letter" `
                -Status ("{0:n0} / {1:n0} bytes" -f $written, $total) `
                -PercentComplete ([math]::Min(100, 100 * $written / $total))
        }
    }
} finally {
    Write-Progress -Activity "Backup SD $letter" -Completed
    $fsOut.Close()
    $fsIn.Close()
}
$sha.TransformFinalBlock([byte[]]@(), 0, 0)
$hashMaster = -join ($sha.Hash | ForEach-Object { $_.ToString('x2') })
$sha.Dispose()

# --- 5) Verificacion opcional: re-leer la SD y comparar hash ---
if ($Verify) {
    Write-Host "Verificando: re-leyendo la SD..." -ForegroundColor Cyan
    $fsIn2 = [System.IO.File]::Open($srcPath, 'Open', 'Read', 'ReadWrite')
    try {
        # -Last 1: red de seguridad por si algo filtrara al pipeline ademas del hash
        $hashVerify = Get-StreamHash -Stream $fsIn2 -BufferSize ($BufferSizeMB * 1MB) | Select-Object -Last 1
    } finally {
        $fsIn2.Close()
    }
    if ($hashVerify -ne $hashMaster) {
        throw "La verificacion fallo: los hashes difieren ($hashVerify vs $hashMaster). Repite el backup."
    }
    Write-Host "Verificacion OK: hash identico en dos lecturas." -ForegroundColor Green
}

# --- 6) Copia de trabajo para ingenieria inversa (la maestra queda intacta) ---
Copy-Item $imgPath $workPath

# --- 7) Proteger la maestra (solo lectura) y registrar metadatos ---
(Get-Item $imgPath).IsReadOnly = $true

$meta = @"
=== Backup SD - Nissan Pathfinder HU ===
Fecha             : $(Get-Date -Format 'yyyy-MM-dd HH:mm:ss')
Unidad            : ${letter}:
Disco fisico      : $(if ($disk) { "$($disk.Number) ($($disk.FriendlyName))" } else { 'desconocido' })
Tamano reportado  : $(if ($total) { '{0:n0} bytes' -f $total } else { 'desconocido' })
Fuente leida      : $srcPath
Imagen maestra    : $imgPath  (SHA256 $hashMaster, marcada solo-lectura)
Copia de trabajo  : $workPath  (usar para ingenieria inversa; NO tocar la maestra)
Verificada        : $(if ($Verify) { 'si, dos lecturas con hash identico' } else { 'no (usa -Verify para confirmarlo)' })

--- Get-Disk ---
$(if ($disk) { $disk | Format-List * | Out-String } else { 'n/d' })
--- Get-Partition (unidad $letter) ---
$(if ($partition) { $partition | Format-List * | Out-String } else { 'n/d' })
--- Get-Volume ---
$($volume | Format-List * | Out-String)
"@
Set-Content -Path $metaPath -Value $meta -Encoding UTF8

Write-Host ""
Write-Host "Listo:" -ForegroundColor Green
Write-Host "  Maestra   : $imgPath"
Write-Host "  Trabajo   : $workPath"
Write-Host "  Metadatos : $metaPath"
Write-Host "  SHA256    : $hashMaster"
