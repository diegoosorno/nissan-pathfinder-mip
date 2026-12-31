package org.openit5.maps;

/**
 * Compact decoded Mapbox Vector Tile (MVT) container tuned for Android 2.3.7 (64 MB Dalvik heap).
 * Stores coordinates as 16-bit shorts in tile-extent space (typically 0..4096 with small buffer).
 */
public final class VectorTile {

    // Polygon feature kinds
    public static final byte KIND_WATER    = 1;
    public static final byte KIND_PARK     = 2;
    public static final byte KIND_LANDUSE  = 3;
    public static final byte KIND_BUILDING = 4;

    // Linear / road feature classes (ordered broadly by importance)
    public static final byte ROAD_MOTORWAY  = 1;
    public static final byte ROAD_TRUNK     = 2;
    public static final byte ROAD_PRIMARY   = 3;
    public static final byte ROAD_SECONDARY = 4;
    public static final byte ROAD_TERTIARY  = 5;
    public static final byte ROAD_MINOR     = 6;
    public static final byte ROAD_SERVICE   = 7;
    public static final byte ROAD_RAIL      = 8;
    public static final byte ROAD_WATERWAY  = 9;
    public static final byte ROAD_BOUNDARY  = 10;

    // Label kinds (lower value = higher priority)
    public static final byte LABEL_CITY   = 1;
    public static final byte LABEL_SHIELD = 2;
    public static final byte LABEL_TOWN   = 3;
    public static final byte LABEL_SUBURB = 4;
    public static final byte LABEL_ROAD   = 5;
    public static final byte LABEL_WATER  = 6;

    public static final class PolyFeature {
        public final byte kind;
        /** Interleaved x0, y0, x1, y1, ... in extent coordinates */
        public final short[] pts;
        /** Start index (in vertex pairs) for each ring */
        public final int[] partStarts;
        /** Vertex count (in pairs) for each ring */
        public final int[] partCounts;

        public PolyFeature(byte kind, short[] pts, int[] partStarts, int[] partCounts) {
            this.kind = kind;
            this.pts = pts;
            this.partStarts = partStarts;
            this.partCounts = partCounts;
        }
    }

    public static final class RoadFeature {
        public final byte roadClass;
        /** Interleaved x0, y0, x1, y1, ... in extent coordinates */
        public final short[] pts;
        /** Start index (in vertex pairs) for each line part */
        public final int[] partStarts;
        /** Vertex count (in pairs) for each line part */
        public final int[] partCounts;

        public RoadFeature(byte roadClass, short[] pts, int[] partStarts, int[] partCounts) {
            this.roadClass = roadClass;
            this.pts = pts;
            this.partStarts = partStarts;
            this.partCounts = partCounts;
        }
    }

    public static final class LabelFeature {
        public final byte kind;
        public final byte priority;
        public final short x;
        public final short y;
        public final String text;

        public LabelFeature(byte kind, byte priority, short x, short y, String text) {
            this.kind = kind;
            this.priority = priority;
            this.x = x;
            this.y = y;
            this.text = text;
        }
    }

    public final int extent;
    public final PolyFeature[] polys;
    public final RoadFeature[] roads;
    public final LabelFeature[] labels;

    public VectorTile(int extent, PolyFeature[] polys, RoadFeature[] roads, LabelFeature[] labels) {
        this.extent = extent > 0 ? extent : 4096;
        this.polys = polys;
        this.roads = roads;
        this.labels = labels;
    }
}
