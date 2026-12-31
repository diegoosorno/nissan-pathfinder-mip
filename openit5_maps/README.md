# OpenIT5 Maps (`org.openit5.maps`, v1.0)

Offline moving-map navigator for **Nissan & Infiniti IT Gen 5** (Clarion / `DENSO_SD`, Android 2.3.7 / API 10, `800×480` WVGA, Intel Atom `x86`). Reads **`.mbtiles`**, offline **POIs**, and **`.gpx`** tracks directly from a **FAT32 USB flash drive** with **zero map storage copied into `/data`**.

Styled in *Timeless Japanese Futurism* (obsidian, ice cyan, and *Akatsuki* copper) with automatic Spanish/English localization matching the vehicle's system language.

---

## Features

- **Direct FAT32 USB MBTiles reader** (`OPEN_READONLY | NO_LOCALIZED_COLLATORS`, `RGB_565` 48-tile LRU cache tuned for the 64 MB Dalvik heap, parent-zoom fallback `z-1..z-4`).
- **Native `"ivi"` GPS + Live CAN-bus HUD** — displays vehicle speed (`TYPE_VEHICLE_SPEED = 17`), gear selector (`TYPE_GEAR_POSITION = 22`), distance to empty (`TYPE_DISTANCE_TO_EMPTY = 18`), and automatic Day/Night switching from headlights (`TYPE_ILLUMI = 27`).
- **Heading-Up & North-Up modes** with rotation-aware touch panning, double-tap zoom, pinch zoom, optional speed-based auto-zoom, and automotive dark `ColorMatrixColorFilter` for bright day tiles at night.
- **Offline Search (POIs + Cities)** — searches embedded `pois` table inside the active `.mbtiles`, standalone USB `*.pois.db` files, and a built-in gazetteer of ~65 major MX / US / CA cities.
- **Favorites / Waypoints** — long-press anywhere on the map or tap `★` to save favorites, guide directly with bearing arrow & ETA, and export to GPX 1.1.
- **GPX Viewer & Live Recorder** — loads `.gpx` tracks from USB, draws color-coded polylines with start/end markers, fits bounds, and records live GPS tracks (writes to USB if writable, or falls back to local `tracks/`).
- **Demo Mode** — smooth elliptical driving simulator centered on the loaded map pack for bench/garage testing.

---

## USB FAT32 Folder Structure

Copy your files to a FAT32-formatted USB drive (mounted automatically by IT Gen 5 under `/data/system/tmp/sd*`):

```text
USB:\
├── openit5_maps\
│   ├── cdmx.mbtiles            # Raster map pack (optional embedded `pois` table)
│   ├── queretaro.mbtiles
│   ├── extra.pois.db           # Optional standalone offline POI SQLite DB
│   ├── gpx\
│   │   └── scenic_route.gpx    # Optional GPX tracks/routes/waypoints to display
│   └── tracks\                 # Recorded GPX tracks (if USB is writable by app UID)
└── openit5_maps.epk            # Optional: only for one-time USB install
```

> **Note:** On IT Gen 5 head units where FAT32 mounts with `fmask=0022,dmask=0022`, `.mbtiles` and `.pois.db` are always opened strictly read-only (`PRAGMA journal_mode=DELETE`). If `USB:/openit5_maps/tracks/` is read-only for the app UID, recorded GPX files fall back cleanly to the app's private `tracks/` folder and display the exact saved path.

---

## Building Map Packs on PC (`build_mbtiles.py`)

Requires only Python 3 (zero external pip packages):

```powershell
# Generate a synthetic offline demo pack (no internet required)
python openit5_maps\tools\build_mbtiles.py --offline-demo-pack --out demo_cdmx.mbtiles

# Download a preset city or state with embedded Overpass POIs
python openit5_maps\tools\build_mbtiles.py --preset cdmx --min-zoom 8 --max-zoom 15 --style esri_street --with-pois --out cdmx.mbtiles

# Download a custom bounding box (min_lon,min_lat,max_lon,max_lat)
python openit5_maps\tools\build_mbtiles.py --bbox -99.35,19.25,-98.95,19.60 --min-zoom 11 --max-zoom 14 --name "CDMX Custom" --out cdmx_custom.mbtiles
```

Available presets: `cdmx`, `morelos`, `edomex`, `hidalgo`, `puebla_estado`, `guadalajara`, `monterrey`, `queretaro`, `puebla`, `cancun`, `mexico_base`, `austin`, `houston`, `los_angeles`, `san_diego`.  
Available styles: `esri_street`, `esri_topo`, `osm`, `voyager`, `dark`, `topo`, or custom `--tile-url`.

---

## Building the App (No Gradle / No Android Studio)

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\openit5_maps\build.ps1
# Outputs:
#   openit5_maps/build/openit5_maps.apk
#   openit5_maps/build/openit5_maps.epk
```

Install wirelessly through **OpenIT5 Store** or once via FAT32 USB (`App Garage → Settings → Install App from USB`).
