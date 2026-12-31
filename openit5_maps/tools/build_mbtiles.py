#!/usr/bin/env python3
"""
OpenIT5 Maps — PC MBTiles + Offline POI Packager (pure Python 3 stdlib)

Generates read-only-safe MBTiles 1.3 databases (`PRAGMA journal_mode=DELETE`) ready
to copy directly to `<FAT32_USB>/openit5_maps/*.mbtiles` for Nissan / Infiniti IT Gen 5.

Examples:
  # Offline synthetic demo pack (zero network access, great for quick testing):
  python openit5_maps/tools/build_mbtiles.py --offline-demo-pack --out demo_cdmx.mbtiles

  # Download Mexico City preset (zooms 10..15) with embedded Overpass POIs:
  python openit5_maps/tools/build_mbtiles.py --preset cdmx --min-zoom 10 --max-zoom 15 --style voyager --with-pois --out cdmx.mbtiles

  # Download custom bbox:
  python openit5_maps/tools/build_mbtiles.py --bbox -99.35,19.25,-98.95,19.60 --min-zoom 11 --max-zoom 14 --name "CDMX Custom" --out cdmx_custom.mbtiles
"""

from __future__ import annotations

import argparse
import concurrent.futures
import gzip
import hashlib
import json
import math
import os
import sqlite3
import struct
import sys
import threading
import time
import unicodedata
import urllib.error
import urllib.parse
import urllib.request
import zlib
from typing import Dict, List, Optional, Tuple

USER_AGENT = "OpenIT5MapsPackager/1.0 (https://github.com/diegoosorno/nissan-pathfinder-mip)"

PRESETS: Dict[str, Tuple[str, Tuple[float, float, float, float]]] = {
    "cdmx": ("Ciudad de Mexico", (-99.37, 19.04, -98.94, 19.60)),
    "morelos": ("Morelos", (-99.50, 18.33, -98.63, 19.14)),
    "edomex": ("Estado de Mexico", (-100.62, 18.36, -98.59, 20.29)),
    "hidalgo": ("Hidalgo", (-99.86, 19.59, -97.98, 21.40)),
    "puebla_estado": ("Puebla", (-99.08, 17.86, -96.72, 20.84)),
    "guadalajara": ("Guadalajara Metro", (-103.50, 20.52, -103.20, 20.79)),
    "monterrey": ("Monterrey Metro", (-100.48, 25.55, -100.14, 25.82)),
    "queretaro": ("Queretaro Metro", (-100.53, 20.49, -100.27, 20.69)),
    "puebla": ("Puebla Metro", (-98.33, 18.95, -98.08, 19.14)),
    "cancun": ("Cancun & Riviera", (-87.00, 20.98, -86.72, 21.25)),
    "mexico_base": ("Mexico Overview", (-117.5, 14.3, -86.5, 32.8)),
    "austin": ("Austin Metro", (-97.96, 30.10, -97.56, 30.50)),
    "houston": ("Houston Metro", (-95.75, 29.52, -95.05, 30.05)),
    "los_angeles": ("Los Angeles Metro", (-118.67, 33.70, -117.90, 34.34)),
    "san_diego": ("San Diego Metro", (-117.30, 32.53, -116.90, 33.05)),
}

TILE_STYLES: Dict[str, str] = {
    "openfreemap": "OPENFREEMAP_TILEJSON",
    "esri_street": "https://server.arcgisonline.com/ArcGIS/rest/services/World_Street_Map/MapServer/tile/{z}/{y}/{x}",
    "esri_topo": "https://server.arcgisonline.com/ArcGIS/rest/services/World_Topo_Map/MapServer/tile/{z}/{y}/{x}",
    "osm": "https://tile.openstreetmap.org/{z}/{x}/{y}.png",
    "voyager": "https://{s}.basemaps.cartocdn.com/rastertiles/voyager/{z}/{x}/{y}.png",
    "dark": "https://{s}.basemaps.cartocdn.com/dark_all/{z}/{x}/{y}.png",
    "topo": "https://tile.opentopomap.org/{z}/{x}/{y}.png",
}

UNION_PRESETS: Dict[str, List[str]] = {
    "centro_mx": ["cdmx", "morelos", "edomex", "hidalgo", "puebla_estado"],
}

OPENFREEMAP_TILEJSON_URL = "https://tiles.openfreemap.org/planet"

OVERPASS_URLS: List[str] = [
    "https://overpass-api.de/api/interpreter",
    "https://overpass.kumi.systems/api/interpreter",
    "https://lz4.overpass-api.de/api/interpreter",
]


def clamp_lat(lat: float) -> float:
    return max(-85.05112878, min(85.05112878, lat))


def lon_to_tile_x(lon: float, zoom: int) -> int:
    n = 1 << zoom
    return max(0, min(n - 1, int((lon + 180.0) / 360.0 * n)))


def lat_to_tile_y(lat: float, zoom: int) -> int:
    lat_rad = math.radians(clamp_lat(lat))
    n = 1 << zoom
    val = (1.0 - math.log(math.tan(lat_rad) + 1.0 / math.cos(lat_rad)) / math.pi) * 0.5 * n
    return max(0, min(n - 1, int(val)))


def xyz_to_tms_y(z: int, y: int) -> int:
    return (1 << z) - 1 - y


def normalize_text(text: str) -> str:
    if not text:
        return ""
    nfkd = unicodedata.normalize("NFKD", text)
    ascii_only = "".join(ch for ch in nfkd if not unicodedata.combining(ch))
    return " ".join(ascii_only.lower().split())


def init_db(conn: sqlite3.Connection) -> None:
    cur = conn.cursor()
    cur.execute("PRAGMA journal_mode=DELETE;")
    cur.execute("PRAGMA synchronous=NORMAL;")
    cur.execute(
        """
        CREATE TABLE IF NOT EXISTS metadata (
            name TEXT PRIMARY KEY,
            value TEXT
        );
        """
    )
    cur.execute(
        """
        CREATE TABLE IF NOT EXISTS tiles (
            zoom_level INTEGER,
            tile_column INTEGER,
            tile_row INTEGER,
            tile_data BLOB
        );
        """
    )
    cur.execute(
        """
        CREATE UNIQUE INDEX IF NOT EXISTS tile_index
        ON tiles (zoom_level, tile_column, tile_row);
        """
    )
    conn.commit()


def init_pois_table(conn: sqlite3.Connection) -> None:
    cur = conn.cursor()
    cur.execute(
        """
        CREATE TABLE IF NOT EXISTS pois (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            name TEXT NOT NULL,
            name_norm TEXT NOT NULL,
            category TEXT NOT NULL,
            lat REAL NOT NULL,
            lon REAL NOT NULL,
            extra TEXT DEFAULT ''
        );
        """
    )
    cur.execute("CREATE INDEX IF NOT EXISTS idx_pois_norm ON pois (name_norm);")
    cur.execute("CREATE INDEX IF NOT EXISTS idx_pois_cat ON pois (category);")
    cur.execute("CREATE INDEX IF NOT EXISTS idx_pois_latlon ON pois (lat, lon);")
    conn.commit()


def write_metadata(
    conn: sqlite3.Connection,
    name: str,
    fmt: str,
    bbox: Tuple[float, float, float, float],
    min_zoom: int,
    max_zoom: int,
    description: str,
) -> None:
    min_lon, min_lat, max_lon, max_lat = bbox
    center_lon = (min_lon + max_lon) * 0.5
    center_lat = (min_lat + max_lat) * 0.5
    center_z = max(min_zoom, min(max_zoom, (min_zoom + max_zoom) // 2))
    rows = [
        ("name", name),
        ("type", "baselayer"),
        ("version", "1.0"),
        ("description", description),
        ("format", fmt),
        ("scheme", "tms"),
        ("bounds", f"{min_lon:.6f},{min_lat:.6f},{max_lon:.6f},{max_lat:.6f}"),
        ("center", f"{center_lon:.6f},{center_lat:.6f},{center_z}"),
        ("minzoom", str(min_zoom)),
        ("maxzoom", str(max_zoom)),
    ]
    conn.executemany(
        "INSERT OR REPLACE INTO metadata (name, value) VALUES (?, ?);", rows
    )
    conn.commit()


def finalize_db(conn: sqlite3.Connection) -> None:
    conn.commit()
    conn.execute("PRAGMA journal_mode=DELETE;")
    conn.execute("VACUUM;")
    conn.close()


def make_synthetic_tile_png(z: int, x: int, y: int) -> bytes:
    """Generates a valid 256x256 RGB PNG tile with crisp obsidian grid styling (stdlib only)."""
    w = h = 256
    bg = (14, 22, 34) if (x + y) % 2 == 0 else (18, 28, 42)
    grid = (42, 76, 102)
    road_h = (56, 180, 220) if y % 2 == 0 else (40, 120, 152)
    road_v = (212, 120, 56) if x % 2 == 0 else (48, 128, 160)
    border = (28, 44, 64)

    rows = []
    for py in range(h):
        row = bytearray(1 + w * 3)
        row[0] = 0  # PNG filter type None
        is_border_y = py < 2 or py >= h - 2
        is_grid_y = py % 64 == 0
        is_road_y = abs(py - 128) <= (2 if y % 2 == 0 else 1)
        for px in range(w):
            if is_border_y or px < 2 or px >= w - 2:
                c = border
            elif is_road_y:
                c = road_h
            elif abs(px - 128) <= (2 if x % 2 == 0 else 1):
                c = road_v
            elif is_grid_y or px % 64 == 0:
                c = grid
            else:
                c = bg
            off = 1 + px * 3
            row[off] = c[0]
            row[off + 1] = c[1]
            row[off + 2] = c[2]
        rows.append(bytes(row))

    raw = b"".join(rows)

    def chunk(tag: bytes, data: bytes) -> bytes:
        body = tag + data
        return struct.pack(">I", len(data)) + body + struct.pack(">I", zlib.crc32(body) & 0xFFFFFFFF)

    ihdr = struct.pack(">IIBBBBB", w, h, 8, 2, 0, 0, 0)
    return (
        b"\x89PNG\r\n\x1a\n"
        + chunk(b"IHDR", ihdr)
        + chunk(b"IDAT", zlib.compress(raw, 6))
        + chunk(b"IEND", b"")
    )


def build_offline_demo_pack(out_path: str) -> None:
    os.makedirs(os.path.dirname(os.path.abspath(out_path)), exist_ok=True)
    if os.path.exists(out_path):
        os.remove(out_path)

    bbox = (-99.26, 19.34, -99.06, 19.50)
    min_zoom, max_zoom = 11, 13

    conn = sqlite3.connect(out_path)
    init_db(conn)
    init_pois_table(conn)

    tile_rows = []
    for z in range(min_zoom, max_zoom + 1):
        x0 = lon_to_tile_x(bbox[0], z)
        x1 = lon_to_tile_x(bbox[2], z)
        y0 = lat_to_tile_y(bbox[3], z)
        y1 = lat_to_tile_y(bbox[1], z)
        for y in range(y0, y1 + 1):
            tms_y = xyz_to_tms_y(z, y)
            for x in range(x0, x1 + 1):
                tile_rows.append((z, x, tms_y, make_synthetic_tile_png(z, x, y)))

    conn.executemany(
        "INSERT OR REPLACE INTO tiles (zoom_level, tile_column, tile_row, tile_data) VALUES (?, ?, ?, ?);",
        tile_rows,
    )

    sample_pois = [
        ("Zocalo (Plaza de la Constitucion)", "landmark", 19.432608, -99.133209, "Centro Historico"),
        ("Angel de la Independencia", "landmark", 19.427025, -99.167665, "Paseo de la Reforma"),
        ("Castillo de Chapultepec", "landmark", 19.420439, -99.181935, "Bosque de Chapultepec"),
        ("Palacio de Bellas Artes", "landmark", 19.435200, -99.141200, "Centro"),
        ("Pemex Reforma", "fuel", 19.424500, -99.172100, "24h"),
        ("Gasolinera Insurgentes", "fuel", 19.410200, -99.168800, "Magna/Premium"),
        ("Tacos El Califa", "food", 19.413900, -99.170400, "Condesa"),
        ("Cafe La Pagoda", "food", 19.434200, -99.137600, "Centro"),
        ("Estacionamiento Bellas Artes", "parking", 19.434800, -99.142200, "Cubierto"),
        ("Hospital Angeles Roma", "medical", 19.415800, -99.164500, "Urgencias 24h"),
        ("Hotel Reforma", "hotel", 19.429200, -99.162300, "CDMX"),
        ("Aeropuerto AICM T1", "landmark", 19.436111, -99.071944, "MEX"),
    ]
    conn.executemany(
        "INSERT INTO pois (name, name_norm, category, lat, lon, extra) VALUES (?, ?, ?, ?, ?, ?);",
        [(n, normalize_text(n + " " + ex), c, la, lo, ex) for (n, c, la, lo, ex) in sample_pois],
    )

    write_metadata(
        conn,
        name="OpenIT5 Demo CDMX Dark",
        fmt="png",
        bbox=bbox,
        min_zoom=min_zoom,
        max_zoom=max_zoom,
        description="Offline synthetic MBTiles demo pack with embedded POIs",
    )
    finalize_db(conn)
    size_kb = os.path.getsize(out_path) / 1024.0
    print(f"OK: {out_path} ({len(tile_rows)} tiles, {len(sample_pois)} POIs, {size_kb:.1f} KB)")


def download_tile(url: str, timeout: float = 15.0, max_attempts: int = 3) -> Optional[bytes]:
    req = urllib.request.Request(url, headers={"User-Agent": USER_AGENT})
    for attempt in range(1, max_attempts + 1):
        try:
            with urllib.request.urlopen(req, timeout=timeout) as resp:
                if resp.status == 200:
                    return resp.read()
                return None
        except urllib.error.HTTPError as exc:
            if exc.code in (429, 500, 502, 503, 504) and attempt < max_attempts:
                time.sleep(0.5 * attempt)
                continue
            return None
        except (urllib.error.URLError, TimeoutError, OSError):
            if attempt < max_attempts:
                time.sleep(0.5 * attempt)
                continue
            return None
    return None


def map_osm_category(tags: Dict[str, str]) -> Optional[str]:
    amenity = tags.get("amenity", "")
    tourism = tags.get("tourism", "")
    place = tags.get("place", "")
    if amenity == "fuel":
        return "fuel"
    if amenity in ("restaurant", "cafe", "fast_food"):
        return "food"
    if amenity == "parking":
        return "parking"
    if amenity in ("hospital", "clinic", "pharmacy"):
        return "medical"
    if tourism in ("hotel", "motel", "hostel"):
        return "hotel"
    if place in ("city", "town"):
        return "city"
    if tourism in ("attraction", "monument", "museum", "viewpoint"):
        return "landmark"
    return None


def fetch_and_store_pois(conn: sqlite3.Connection, bbox: Tuple[float, float, float, float]) -> int:
    min_lon, min_lat, max_lon, max_lat = bbox
    init_pois_table(conn)
    query = (
        f"[out:json][timeout:45];("
        f'node["amenity"~"^(fuel|restaurant|cafe|fast_food|parking|hospital|clinic|pharmacy)$"]({min_lat},{min_lon},{max_lat},{max_lon});'
        f'node["tourism"~"^(hotel|motel|attraction|museum|viewpoint)$"]({min_lat},{min_lon},{max_lat},{max_lon});'
        f'node["place"~"^(city|town)$"]({min_lat},{min_lon},{max_lat},{max_lon});'
        f");out body 20000;"
    )
    data = urllib.parse.urlencode({"data": query}).encode("utf-8")
    payload = None
    for endpoint in OVERPASS_URLS:
        print(f"Querying Overpass API ({endpoint}) for offline POIs...")
        req = urllib.request.Request(endpoint, data=data, headers={"User-Agent": USER_AGENT})
        try:
            with urllib.request.urlopen(req, timeout=60) as resp:
                payload = json.loads(resp.read().decode("utf-8"))
                break
        except Exception as exc:
            print(f"WARNING: Overpass mirror failed ({endpoint}): {exc}", file=sys.stderr)
            time.sleep(1.0)
    if payload is None:
        print("WARNING: All Overpass mirrors failed; continuing without embedded POIs.", file=sys.stderr)
        return 0

    rows = []
    for el in payload.get("elements", []):
        tags = el.get("tags") or {}
        name = (tags.get("name") or "").strip()
        if not name:
            continue
        cat = map_osm_category(tags)
        if not cat:
            continue
        lat = el.get("lat")
        lon = el.get("lon")
        if lat is None or lon is None:
            continue
        extra_parts = [tags.get("addr:city", ""), tags.get("brand", ""), tags.get("cuisine", "")]
        extra = ", ".join(p for p in extra_parts if p)
        rows.append((name, normalize_text(name + " " + extra), cat, float(lat), float(lon), extra))

    conn.execute("DELETE FROM pois;")
    if rows:
        conn.executemany(
            "INSERT INTO pois (name, name_norm, category, lat, lon, extra) VALUES (?, ?, ?, ?, ?, ?);",
            rows,
        )
    conn.commit()
    print(f"Stored {len(rows)} offline POIs.")
    return len(rows)


def parse_bbox(text: str) -> Tuple[float, float, float, float]:
    parts = [p.strip() for p in text.split(",")]
    if len(parts) != 4:
        raise argparse.ArgumentTypeError("bbox must be min_lon,min_lat,max_lon,max_lat")
    min_lon, min_lat, max_lon, max_lat = (float(p) for p in parts)
    if min_lon >= max_lon or min_lat >= max_lat:
        raise argparse.ArgumentTypeError("bbox min must be strictly less than max")
    return (min_lon, min_lat, max_lon, max_lat)


def resolve_openfreemap_url() -> str:
    req = urllib.request.Request(OPENFREEMAP_TILEJSON_URL, headers={"User-Agent": USER_AGENT})
    with urllib.request.urlopen(req, timeout=20) as resp:
        tj = json.loads(resp.read().decode("utf-8"))
    tiles = tj.get("tiles") or []
    if not tiles:
        raise RuntimeError("OpenFreeMap TileJSON did not contain a tiles URL")
    return tiles[0]


def copy_pois_from(dst_conn: sqlite3.Connection, src_spec: str) -> int:
    init_pois_table(dst_conn)
    paths = [p.strip() for p in src_spec.split(",") if p.strip()]
    dedupe = set()
    merged = []
    for src_path in paths:
        if not os.path.exists(src_path):
            print(f"WARNING: POI source not found: {src_path}", file=sys.stderr)
            continue
        src = sqlite3.connect(src_path)
        try:
            rows = src.execute("SELECT name, name_norm, category, lat, lon, extra FROM pois").fetchall()
        finally:
            src.close()
        for r in rows:
            key = (r[1], round(float(r[3]), 4), round(float(r[4]), 4))
            if key not in dedupe:
                dedupe.add(key)
                merged.append(r)
    dst_conn.execute("DELETE FROM pois;")
    if merged:
        dst_conn.executemany(
            "INSERT INTO pois (name, name_norm, category, lat, lon, extra) VALUES (?, ?, ?, ?, ?, ?);",
            merged,
        )
    dst_conn.commit()
    print(f"Merged {len(merged)} unique POIs from {len(paths)} source(s).")
    return len(merged)


def detect_tile_format(blob: Optional[bytes], url_tpl: str) -> str:
    low = url_tpl.lower()
    if ".pbf" in low or ".mvt" in low or url_tpl == "OPENFREEMAP_TILEJSON":
        return "pbf"
    if blob:
        if blob[:2] == b"\x1f\x8b":
            return "pbf"
        if blob[:3] == b"\xff\xd8\xff":
            return "jpg"
        if blob[:8] == b"\x89PNG\r\n\x1a\n":
            return "png"
    if ".jpg" in low or ".jpeg" in low:
        return "jpg"
    return "png"


def tiles_for_bbox(bbox: Tuple[float, float, float, float], zmin: int, zmax: int) -> set:
    out = set()
    for z in range(zmin, zmax + 1):
        x0 = lon_to_tile_x(bbox[0], z)
        x1 = lon_to_tile_x(bbox[2], z)
        y0 = lat_to_tile_y(bbox[3], z)
        y1 = lat_to_tile_y(bbox[1], z)
        for y in range(y0, y1 + 1):
            for x in range(x0, x1 + 1):
                out.add((z, x, y))
    return out


def union_bboxes(bboxes: List[Tuple[float, float, float, float]]) -> Tuple[float, float, float, float]:
    return (
        min(b[0] for b in bboxes),
        min(b[1] for b in bboxes),
        max(b[2] for b in bboxes),
        max(b[3] for b in bboxes),
    )


def main() -> int:
    all_preset_choices = sorted(list(PRESETS.keys()) + list(UNION_PRESETS.keys()))
    parser = argparse.ArgumentParser(description="OpenIT5 Maps MBTiles + POI packager")
    parser.add_argument("--preset", choices=all_preset_choices, help="Built-in region or union preset (e.g. centro_mx)")
    parser.add_argument("--boost-presets", help="Comma-separated presets to download up to --boost-zoom")
    parser.add_argument("--boost-zoom", type=int, default=14, help="Max zoom for --boost-presets (default: 14)")
    parser.add_argument("--bbox", type=parse_bbox, help="Custom bbox: min_lon,min_lat,max_lon,max_lat")
    parser.add_argument("--min-zoom", type=int, default=10, help="Minimum zoom level (default: 10)")
    parser.add_argument("--max-zoom", type=int, default=14, help="Maximum zoom level (default: 14)")
    parser.add_argument("--style", choices=sorted(TILE_STYLES.keys()), default="openfreemap", help="Tile style")
    parser.add_argument("--tile-url", help="Custom {z}/{x}/{y} tile URL template")
    parser.add_argument("--name", help="Map pack display name in metadata")
    parser.add_argument("--workers", type=int, default=4, help="Download worker threads (default: 4)")
    parser.add_argument("--delay", type=float, default=0.05, help="Per-tile delay in seconds (default: 0.05)")
    parser.add_argument("--with-pois", action="store_true", help="Fetch and embed Overpass POIs table")
    parser.add_argument("--clear-tiles", action="store_true", help="Delete existing tiles while preserving pois")
    parser.add_argument("--copy-pois-from", help="Comma-separated source .mbtiles paths to merge pois from")
    parser.add_argument("--offline-demo-pack", action="store_true", help="Generate tiny synthetic offline demo .mbtiles")
    parser.add_argument("--out", required=True, help="Output .mbtiles file path")
    args = parser.parse_args()

    if args.offline_demo_pack:
        build_offline_demo_pack(args.out)
        return 0

    min_zoom = max(0, min(18, args.min_zoom))
    max_zoom = max(min_zoom, min(18, args.max_zoom))

    wanted_xyz = set()
    if args.preset:
        if args.preset in UNION_PRESETS:
            sub_names = UNION_PRESETS[args.preset]
            sub_bboxes = [PRESETS[sn][1] for sn in sub_names]
            bbox = union_bboxes(sub_bboxes)
            map_name = args.name or f"{args.preset} ({args.style})"
            for sb in sub_bboxes:
                wanted_xyz |= tiles_for_bbox(sb, min_zoom, max_zoom)
        else:
            preset_name, bbox = PRESETS[args.preset]
            map_name = args.name or f"{preset_name} ({args.style})"
            wanted_xyz |= tiles_for_bbox(bbox, min_zoom, max_zoom)
    elif args.bbox:
        bbox = args.bbox
        map_name = args.name or "OpenIT5 Custom Map"
        wanted_xyz |= tiles_for_bbox(bbox, min_zoom, max_zoom)
    else:
        parser.error("Provide --preset, --bbox, or --offline-demo-pack")
        return 2

    effective_max_zoom = max_zoom
    if args.boost_presets:
        bz = max(max_zoom, min(18, args.boost_zoom))
        for bp in [s.strip() for s in args.boost_presets.split(",") if s.strip()]:
            if bp not in PRESETS:
                parser.error(f"Unknown boost preset: {bp}")
            wanted_xyz |= tiles_for_bbox(PRESETS[bp][1], max_zoom + 1, bz)
            effective_max_zoom = max(effective_max_zoom, bz)

    url_tpl = args.tile_url or TILE_STYLES[args.style]
    is_vector = (args.style == "openfreemap") or (".pbf" in url_tpl.lower()) or (".mvt" in url_tpl.lower())
    if url_tpl == "OPENFREEMAP_TILEJSON":
        url_tpl = resolve_openfreemap_url()
        print(f"Resolved OpenFreeMap URL: {url_tpl}")

    os.makedirs(os.path.dirname(os.path.abspath(args.out)), exist_ok=True)
    conn = sqlite3.connect(args.out)
    init_db(conn)

    if args.clear_tiles:
        conn.execute("DELETE FROM tiles;")
        conn.commit()
        print("Cleared existing tiles (pois preserved if present).")

    # Resume support: load existing tile keys
    existing = set(
        conn.execute("SELECT zoom_level, tile_column, tile_row FROM tiles").fetchall()
    )

    jobs: List[Tuple[int, int, int, int]] = []
    for (z, x, y) in sorted(wanted_xyz):
        tms_y = xyz_to_tms_y(z, y)
        if (z, x, tms_y) not in existing:
            jobs.append((z, x, y, tms_y))

    total = len(jobs) + len(existing)
    print(f"Map: {map_name}")
    print(f"Style: {args.style} | Vector: {is_vector} | Zoom: {min_zoom}..{effective_max_zoom} | Tiles: {len(jobs)} to download ({len(existing)} cached)")

    db_lock = threading.Lock()
    done = 0
    failed = 0
    sample_blob: Optional[bytes] = None
    z12_count = 0
    z12_hashes = set()

    def task(item: Tuple[int, int, int, int]) -> Tuple[int, int, int, Optional[bytes]]:
        z, x, y, tms_y = item
        if args.delay > 0:
            time.sleep(args.delay)
        sub = "abcd"[(x + y) & 3]
        url = url_tpl.format(s=sub, z=z, x=x, y=y)
        blob = download_tile(url)
        if blob and is_vector and blob[:2] != b"\x1f\x8b":
            blob = gzip.compress(blob, compresslevel=6)
        return (z, x, tms_y, blob)

    batch: List[Tuple[int, int, int, bytes]] = []
    with concurrent.futures.ThreadPoolExecutor(max_workers=max(1, args.workers)) as pool:
        for z, x, tms_y, blob in pool.map(task, jobs):
            done += 1
            if blob:
                if sample_blob is None:
                    sample_blob = blob
                if z >= 12:
                    z12_count += 1
                    z12_hashes.add(hashlib.sha256(blob).hexdigest())
                    if z12_count >= 30 and len(z12_hashes) < 3:
                        conn.close()
                        print(
                            f"ERROR: Placeholder/watermark tiles detected ({len(z12_hashes)} unique hash(es) across {z12_count} zoom>=12 tiles). Aborting!",
                            file=sys.stderr,
                        )
                        return 3
                batch.append((z, x, tms_y, blob))
            else:
                failed += 1
            if len(batch) >= 100:
                with db_lock:
                    conn.executemany(
                        "INSERT OR REPLACE INTO tiles (zoom_level, tile_column, tile_row, tile_data) VALUES (?, ?, ?, ?);",
                        batch,
                    )
                    conn.commit()
                    batch.clear()
            if done % 250 == 0 or done == len(jobs):
                print(f"  Progress: {done}/{len(jobs)} (failed={failed})")

    if batch:
        conn.executemany(
            "INSERT OR REPLACE INTO tiles (zoom_level, tile_column, tile_row, tile_data) VALUES (?, ?, ?, ?);",
            batch,
        )
        conn.commit()

    if sample_blob is None:
        row = conn.execute("SELECT tile_data FROM tiles LIMIT 1;").fetchone()
        if row:
            sample_blob = row[0]

    fmt = "pbf" if is_vector else detect_tile_format(sample_blob, url_tpl)
    write_metadata(
        conn,
        name=map_name,
        fmt=fmt,
        bbox=bbox,
        min_zoom=min_zoom,
        max_zoom=effective_max_zoom,
        description=f"OpenIT5 Maps pack generated from {args.style}",
    )

    if args.copy_pois_from:
        copy_pois_from(conn, args.copy_pois_from)
    elif args.with_pois:
        fetch_and_store_pois(conn, bbox)

    finalize_db(conn)
    size_mb = os.path.getsize(args.out) / (1024.0 * 1024.0)
    print(f"DONE: {args.out} ({total} total tiles, fmt={fmt}, {size_mb:.2f} MB, failed={failed}, z12_unique={len(z12_hashes)})")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
