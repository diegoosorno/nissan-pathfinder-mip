package org.openit5.maps;

import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.io.File;

/**
 * Strictly read-only MBTiles 1.3 reader optimized for FAT32 USB flash drives on Android 2.3.7.
 * Never copies map data to internal storage. Supports TMS (default) and XYZ schemes plus
 * optional embedded `pois` table for instant offline search.
 */
public final class MbtilesReader {

    private final File file;
    private SQLiteDatabase db;
    private boolean closed = false;

    public String name = "";
    public String format = "png";
    public boolean isVector = false;
    public String description = "";
    public boolean isXyzScheme = false;
    public int minZoom = 0;
    public int maxZoom = 18;
    public boolean hasBounds = false;
    public double[] bounds = new double[] { -180.0, -85.0, 180.0, 85.0 }; // minLon, minLat, maxLon, maxLat
    public boolean hasCenter = false;
    public double centerLat = VehicleState.DEFAULT_LAT;
    public double centerLon = VehicleState.DEFAULT_LON;
    public int centerZoom = 13;
    public boolean hasPoisTable = false;

    private MbtilesReader(File file, SQLiteDatabase db) {
        this.file = file;
        this.db = db;
        String baseName = file.getName();
        int dot = baseName.lastIndexOf('.');
        if (dot > 0) baseName = baseName.substring(0, dot);
        this.name = baseName;
        readMetadata();
        checkPoisTable();
    }

    public static MbtilesReader open(File file) {
        if (file == null || !file.exists() || !file.canRead()) {
            return null;
        }
        SQLiteDatabase db = null;
        try {
            db = SQLiteDatabase.openDatabase(
                    file.getAbsolutePath(),
                    null,
                    SQLiteDatabase.OPEN_READONLY | SQLiteDatabase.NO_LOCALIZED_COLLATORS);
            return new MbtilesReader(file, db);
        } catch (Throwable t) {
            if (db != null) {
                try { db.close(); } catch (Throwable ignored) {}
            }
            return null;
        }
    }

    private void readMetadata() {
        boolean gotMin = false;
        boolean gotMax = false;
        Cursor c = null;
        try {
            c = db.rawQuery("SELECT name, value FROM metadata", null);
            if (c != null && c.moveToFirst()) {
                do {
                    String k = c.getString(0);
                    String v = c.getString(1);
                    if (k == null || v == null) continue;
                    String key = k.trim().toLowerCase();
                    String val = v.trim();
                    if (key.equals("name") && val.length() > 0) {
                        name = val;
                    } else if (key.equals("format") && val.length() > 0) {
                        format = val.toLowerCase();
                    } else if (key.equals("description")) {
                        description = val;
                    } else if (key.equals("scheme")) {
                        isXyzScheme = val.equalsIgnoreCase("xyz");
                    } else if (key.equals("minzoom")) {
                        try {
                            minZoom = Integer.parseInt(val);
                            gotMin = true;
                        } catch (NumberFormatException ignored) {}
                    } else if (key.equals("maxzoom")) {
                        try {
                            maxZoom = Integer.parseInt(val);
                            gotMax = true;
                        } catch (NumberFormatException ignored) {}
                    } else if (key.equals("bounds")) {
                        String[] parts = val.split(",");
                        if (parts.length == 4) {
                            try {
                                bounds[0] = Double.parseDouble(parts[0].trim());
                                bounds[1] = Double.parseDouble(parts[1].trim());
                                bounds[2] = Double.parseDouble(parts[2].trim());
                                bounds[3] = Double.parseDouble(parts[3].trim());
                                hasBounds = true;
                            } catch (NumberFormatException ignored) {}
                        }
                    } else if (key.equals("center")) {
                        String[] parts = val.split(",");
                        if (parts.length >= 2) {
                            try {
                                centerLon = Double.parseDouble(parts[0].trim());
                                centerLat = Double.parseDouble(parts[1].trim());
                                if (parts.length >= 3) {
                                    centerZoom = (int) Math.round(Double.parseDouble(parts[2].trim()));
                                }
                                hasCenter = true;
                            } catch (NumberFormatException ignored) {}
                        }
                    }
                } while (c.moveToNext());
            }
        } catch (Throwable ignored) {
        } finally {
            if (c != null) {
                try { c.close(); } catch (Throwable ignored) {}
            }
        }

        if (!gotMin || !gotMax) {
            Cursor zc = null;
            try {
                zc = db.rawQuery("SELECT MIN(zoom_level), MAX(zoom_level) FROM tiles", null);
                if (zc != null && zc.moveToFirst()) {
                    if (!zc.isNull(0)) minZoom = zc.getInt(0);
                    if (!zc.isNull(1)) maxZoom = zc.getInt(1);
                }
            } catch (Throwable ignored) {
            } finally {
                if (zc != null) {
                    try { zc.close(); } catch (Throwable ignored) {}
                }
            }
        }

        if (!hasCenter && hasBounds) {
            centerLon = (bounds[0] + bounds[2]) * 0.5;
            centerLat = (bounds[1] + bounds[3]) * 0.5;
            centerZoom = Math.min(maxZoom, Math.max(minZoom, (minZoom + maxZoom) / 2));
            hasCenter = true;
        }
        if (centerZoom < minZoom) centerZoom = minZoom;
        if (centerZoom > maxZoom) centerZoom = maxZoom;
        detectVectorFormat();
    }

    private void detectVectorFormat() {
        String f = format != null ? format.trim().toLowerCase() : "";
        if (f.equals("pbf") || f.equals("mvt") || f.equals("protobuf")) {
            isVector = true;
            return;
        }
        Cursor c = null;
        try {
            c = db.rawQuery("SELECT tile_data FROM tiles LIMIT 1", null);
            if (c != null && c.moveToFirst()) {
                byte[] b = c.getBlob(0);
                if (b != null && b.length >= 2) {
                    int b0 = b[0] & 0xFF;
                    int b1 = b[1] & 0xFF;
                    // GZIP magic (0x1f 0x8b) or raw MVT protobuf Layer field (0x1a)
                    if ((b0 == 0x1F && b1 == 0x8B) || b0 == 0x1A) {
                        isVector = true;
                    }
                }
            }
        } catch (Throwable ignored) {
        } finally {
            if (c != null) {
                try { c.close(); } catch (Throwable ignored) {}
            }
        }
    }

    private void checkPoisTable() {
        Cursor c = null;
        try {
            c = db.rawQuery("SELECT name FROM sqlite_master WHERE type='table' AND name='pois'", null);
            hasPoisTable = (c != null && c.moveToFirst());
        } catch (Throwable ignored) {
            hasPoisTable = false;
        } finally {
            if (c != null) {
                try { c.close(); } catch (Throwable ignored) {}
            }
        }
    }

    public File getFile() {
        return file;
    }

    public String getPath() {
        return file.getAbsolutePath();
    }

    public long getSizeBytes() {
        return file.length();
    }

    public synchronized boolean isOpen() {
        return !closed && db != null && db.isOpen();
    }

    public synchronized SQLiteDatabase getDatabase() {
        return closed ? null : db;
    }

    /**
     * Fetches raw image bytes for tile at XYZ coordinates (z, x, y).
     * Automatically flips Y to TMS row when scheme is "tms" (MBTiles default).
     */
    public synchronized byte[] getTileBytes(int z, int x, int y) {
        if (closed || db == null || !db.isOpen()) return null;
        int maxIndex = (1 << z);
        if (z < 0 || z > 20 || x < 0 || y < 0 || x >= maxIndex || y >= maxIndex) {
            return null;
        }
        int row = isXyzScheme ? y : (maxIndex - 1 - y);
        Cursor c = null;
        try {
            c = db.rawQuery(
                    "SELECT tile_data FROM tiles WHERE zoom_level=? AND tile_column=? AND tile_row=? LIMIT 1",
                    new String[] { String.valueOf(z), String.valueOf(x), String.valueOf(row) });
            if (c != null && c.moveToFirst()) {
                return c.getBlob(0);
            }
        } catch (Throwable ignored) {
        } finally {
            if (c != null) {
                try { c.close(); } catch (Throwable ignored) {}
            }
        }
        return null;
    }

    public synchronized void close() {
        closed = true;
        if (db != null) {
            try {
                if (db.isOpen()) db.close();
            } catch (Throwable ignored) {}
            db = null;
        }
    }
}
