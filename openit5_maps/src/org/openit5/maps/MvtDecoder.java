package org.openit5.maps;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.zip.GZIPInputStream;

/**
 * Pure-Java Mapbox Vector Tile (MVT v2.1, OpenMapTiles schema) decoder.
 * Zero third-party dependencies, 100% Android 2.3.7 (API 10) safe.
 * Handles both gzipped (.pbf) and uncompressed raw protobuf payloads.
 */
public final class MvtDecoder {

    private static final int GEOM_POINT      = 1;
    private static final int GEOM_LINESTRING = 2;
    private static final int GEOM_POLYGON    = 3;

    private MvtDecoder() {}

    public static VectorTile decode(byte[] rawData) {
        if (rawData == null || rawData.length < 4) {
            return null;
        }
        byte[] pbf = maybeGunzip(rawData);
        if (pbf == null || pbf.length < 4) {
            return null;
        }

        int extent = 4096;
        List<VectorTile.PolyFeature> polys = new ArrayList<VectorTile.PolyFeature>(64);
        List<VectorTile.RoadFeature> roads = new ArrayList<VectorTile.RoadFeature>(128);
        List<VectorTile.LabelFeature> labels = new ArrayList<VectorTile.LabelFeature>(48);

        int pos = 0;
        int end = pbf.length;
        try {
            while (pos < end) {
                int tag = (int) readVarint(pbf, pos);
                pos = skipVarint(pbf, pos);
                int fieldNum = tag >>> 3;
                int wireType = tag & 7;
                if (wireType == 2) {
                    int len = (int) readVarint(pbf, pos);
                    pos = skipVarint(pbf, pos);
                    if (len < 0 || pos + len > end) break;
                    if (fieldNum == 3) {
                        int layerExt = decodeLayer(pbf, pos, pos + len, polys, roads, labels);
                        if (layerExt > 0) {
                            extent = layerExt;
                        }
                    }
                    pos += len;
                } else {
                    pos = skipField(pbf, pos, end, wireType);
                }
            }
        } catch (Throwable ignored) {
            // Return whatever valid features were decoded
        }

        return new VectorTile(
                extent,
                polys.toArray(new VectorTile.PolyFeature[polys.size()]),
                roads.toArray(new VectorTile.RoadFeature[roads.size()]),
                labels.toArray(new VectorTile.LabelFeature[labels.size()]));
    }

    private static byte[] maybeGunzip(byte[] raw) {
        if (raw.length >= 2 && (raw[0] & 0xFF) == 0x1F && (raw[1] & 0xFF) == 0x8B) {
            GZIPInputStream gis = null;
            ByteArrayOutputStream bos = null;
            try {
                gis = new GZIPInputStream(new ByteArrayInputStream(raw));
                bos = new ByteArrayOutputStream(raw.length * 3);
                byte[] buf = new byte[2048];
                int n;
                while ((n = gis.read(buf)) > 0) {
                    bos.write(buf, 0, n);
                    if (bos.size() > 2 * 1024 * 1024) {
                        // Safety cap against corrupt tile bombs on 64 MB heap
                        return null;
                    }
                }
                return bos.toByteArray();
            } catch (Throwable ignored) {
                return null;
            } finally {
                if (gis != null) {
                    try { gis.close(); } catch (Throwable ignored) {}
                }
            }
        }
        return raw;
    }

    private static int decodeLayer(
            byte[] buf, int start, int end,
            List<VectorTile.PolyFeature> polys,
            List<VectorTile.RoadFeature> roads,
            List<VectorTile.LabelFeature> labels) {

        String layerName = "";
        int extent = 4096;
        List<String> keys = new ArrayList<String>(16);
        List<Object> vals = new ArrayList<Object>(32);
        List<int[]> featureSpans = new ArrayList<int[]>(64);

        int pos = start;
        while (pos < end) {
            int tag = (int) readVarint(buf, pos);
            pos = skipVarint(buf, pos);
            int fn = tag >>> 3;
            int wt = tag & 7;
            if (wt == 2) {
                int len = (int) readVarint(buf, pos);
                pos = skipVarint(buf, pos);
                if (len < 0 || pos + len > end) break;
                if (fn == 1) {
                    layerName = utf8(buf, pos, len);
                } else if (fn == 2) {
                    featureSpans.add(new int[] { pos, pos + len });
                } else if (fn == 3) {
                    keys.add(utf8(buf, pos, len));
                } else if (fn == 4) {
                    vals.add(decodeValue(buf, pos, pos + len));
                }
                pos += len;
            } else if (wt == 0) {
                long v = readVarint(buf, pos);
                pos = skipVarint(buf, pos);
                if (fn == 5 && v > 0 && v < 65536) {
                    extent = (int) v;
                }
            } else {
                pos = skipField(buf, pos, end, wt);
            }
        }

        String ln = layerName.toLowerCase(Locale.US);
        boolean wanted = ln.equals("water")
                || ln.equals("waterway")
                || ln.equals("park")
                || ln.equals("landcover")
                || ln.equals("landuse")
                || ln.equals("building")
                || ln.equals("boundary")
                || ln.equals("transportation")
                || ln.equals("transportation_name")
                || ln.equals("place");
        if (!wanted || featureSpans.isEmpty()) {
            return extent;
        }

        // Reusable geometry scratch arrays
        int[] geomScratch = new int[256];
        int[] partStartsScratch = new int[32];
        int[] partCountsScratch = new int[32];
        short[] ptsScratch = new short[512];

        for (int i = 0; i < featureSpans.size(); i++) {
            int[] span = featureSpans.get(i);
            int fPos = span[0];
            int fEnd = span[1];
            int geomType = 0;
            int gStart = -1, gEnd = -1;

            String cls = "";
            String subcls = "";
            String name = "";
            String nameEs = "";
            String nameLatin = "";
            String ref = "";
            int rank = 99;
            int adminLevel = 99;

            // Collect tags inline (first pass to find tags + geom)
            int tStart = -1, tEnd = -1;
            while (fPos < fEnd) {
                int tag = (int) readVarint(buf, fPos);
                fPos = skipVarint(buf, fPos);
                int fn = tag >>> 3;
                int wt = tag & 7;
                if (fn == 3 && wt == 0) {
                    geomType = (int) readVarint(buf, fPos);
                    fPos = skipVarint(buf, fPos);
                } else if (fn == 2 && wt == 2) {
                    int len = (int) readVarint(buf, fPos);
                    fPos = skipVarint(buf, fPos);
                    tStart = fPos;
                    tEnd = fPos + len;
                    fPos += len;
                } else if (fn == 4 && wt == 2) {
                    int len = (int) readVarint(buf, fPos);
                    fPos = skipVarint(buf, fPos);
                    gStart = fPos;
                    gEnd = fPos + len;
                    fPos += len;
                } else {
                    fPos = skipField(buf, fPos, fEnd, wt);
                }
            }

            if (gStart < 0 || gEnd <= gStart || geomType == 0) {
                continue;
            }

            if (tStart >= 0 && tEnd <= fEnd) {
                int tp = tStart;
                while (tp < tEnd) {
                    int kIdx = (int) readVarint(buf, tp);
                    tp = skipVarint(buf, tp);
                    if (tp >= tEnd) break;
                    int vIdx = (int) readVarint(buf, tp);
                    tp = skipVarint(buf, tp);
                    if (kIdx < 0 || kIdx >= keys.size() || vIdx < 0 || vIdx >= vals.size()) continue;
                    String k = keys.get(kIdx);
                    Object v = vals.get(vIdx);
                    if (v == null) continue;
                    if (k.equals("class")) {
                        cls = v.toString().toLowerCase(Locale.US);
                    } else if (k.equals("subclass")) {
                        subcls = v.toString().toLowerCase(Locale.US);
                    } else if (k.equals("name")) {
                        name = v.toString();
                    } else if (k.equals("name:es")) {
                        nameEs = v.toString();
                    } else if (k.equals("name:latin")) {
                        nameLatin = v.toString();
                    } else if (k.equals("ref")) {
                        ref = v.toString();
                    } else if (k.equals("rank") && v instanceof Number) {
                        rank = ((Number) v).intValue();
                    } else if (k.equals("admin_level") && v instanceof Number) {
                        adminLevel = ((Number) v).intValue();
                    }
                }
            }

            String bestName = nameEs.length() > 0 ? nameEs : (name.length() > 0 ? name : nameLatin);

            // Unpack geometry varints into scratch array
            int gCount = 0;
            int gp = gStart;
            while (gp < gEnd) {
                if (gCount >= geomScratch.length) {
                    int[] bigger = new int[geomScratch.length * 2];
                    System.arraycopy(geomScratch, 0, bigger, 0, gCount);
                    geomScratch = bigger;
                }
                geomScratch[gCount++] = (int) readVarint(buf, gp);
                gp = skipVarint(buf, gp);
            }
            if (gCount == 0) continue;

            // Decode MVT commands into parts
            int cx = 0, cy = 0;
            int totalVerts = 0;
            int partCount = 0;
            int curPartStart = 0;
            int curPartVerts = 0;
            int gi = 0;

            while (gi < gCount) {
                int cmdInt = geomScratch[gi++];
                int cmdId = cmdInt & 7;
                int count = cmdInt >>> 3;
                if (cmdId == 1) { // MoveTo
                    if (curPartVerts > 0) {
                        if (partCount >= partStartsScratch.length) {
                            partStartsScratch = growInt(partStartsScratch);
                            partCountsScratch = growInt(partCountsScratch);
                        }
                        partStartsScratch[partCount] = curPartStart;
                        partCountsScratch[partCount] = curPartVerts;
                        partCount++;
                    }
                    curPartStart = totalVerts;
                    curPartVerts = 0;
                    for (int m = 0; m < count && gi + 1 < gCount; m++) {
                        cx += zigzag(geomScratch[gi++]);
                        cy += zigzag(geomScratch[gi++]);
                        if ((totalVerts + 1) * 2 > ptsScratch.length) {
                            ptsScratch = growShort(ptsScratch);
                        }
                        ptsScratch[totalVerts * 2] = clampShort(cx);
                        ptsScratch[totalVerts * 2 + 1] = clampShort(cy);
                        totalVerts++;
                        curPartVerts++;
                    }
                } else if (cmdId == 2) { // LineTo
                    for (int l = 0; l < count && gi + 1 < gCount; l++) {
                        cx += zigzag(geomScratch[gi++]);
                        cy += zigzag(geomScratch[gi++]);
                        if ((totalVerts + 1) * 2 > ptsScratch.length) {
                            ptsScratch = growShort(ptsScratch);
                        }
                        ptsScratch[totalVerts * 2] = clampShort(cx);
                        ptsScratch[totalVerts * 2 + 1] = clampShort(cy);
                        totalVerts++;
                        curPartVerts++;
                    }
                } else if (cmdId == 7) { // ClosePath
                    // Closing flag handled implicitly when drawing Polygon Path.close()
                } else {
                    break;
                }
            }
            if (curPartVerts > 0) {
                if (partCount >= partStartsScratch.length) {
                    partStartsScratch = growInt(partStartsScratch);
                    partCountsScratch = growInt(partCountsScratch);
                }
                partStartsScratch[partCount] = curPartStart;
                partCountsScratch[partCount] = curPartVerts;
                partCount++;
            }

            if (totalVerts == 0 || partCount == 0) continue;

            // Route feature into compact typed lists
            if (geomType == GEOM_POLYGON) {
                byte pKind = 0;
                if (ln.equals("water")) {
                    pKind = VectorTile.KIND_WATER;
                } else if (ln.equals("park")) {
                    pKind = VectorTile.KIND_PARK;
                } else if (ln.equals("landcover")) {
                    if (cls.equals("wood") || cls.equals("grass") || cls.equals("wetland") || subcls.equals("park")) {
                        pKind = VectorTile.KIND_PARK;
                    }
                } else if (ln.equals("landuse")) {
                    if (cls.equals("residential") || cls.equals("commercial") || cls.equals("industrial")
                            || cls.equals("cemetery") || cls.equals("pitch") || cls.equals("stadium")
                            || cls.equals("hospital") || cls.equals("school") || cls.equals("university")) {
                        pKind = VectorTile.KIND_LANDUSE;
                    }
                } else if (ln.equals("building")) {
                    pKind = VectorTile.KIND_BUILDING;
                }

                if (pKind != 0) {
                    short[] ptsCopy = new short[totalVerts * 2];
                    System.arraycopy(ptsScratch, 0, ptsCopy, 0, totalVerts * 2);
                    int[] psCopy = new int[partCount];
                    int[] pcCopy = new int[partCount];
                    System.arraycopy(partStartsScratch, 0, psCopy, 0, partCount);
                    System.arraycopy(partCountsScratch, 0, pcCopy, 0, partCount);
                    polys.add(new VectorTile.PolyFeature(pKind, ptsCopy, psCopy, pcCopy));
                }
            } else if (geomType == GEOM_LINESTRING) {
                if (ln.equals("transportation")) {
                    byte rc = mapRoadClass(cls);
                    if (rc != 0) {
                        short[] ptsCopy = new short[totalVerts * 2];
                        System.arraycopy(ptsScratch, 0, ptsCopy, 0, totalVerts * 2);
                        int[] psCopy = new int[partCount];
                        int[] pcCopy = new int[partCount];
                        System.arraycopy(partStartsScratch, 0, psCopy, 0, partCount);
                        System.arraycopy(partCountsScratch, 0, pcCopy, 0, partCount);
                        roads.add(new VectorTile.RoadFeature(rc, ptsCopy, psCopy, pcCopy));
                    }
                } else if (ln.equals("waterway")) {
                    short[] ptsCopy = new short[totalVerts * 2];
                    System.arraycopy(ptsScratch, 0, ptsCopy, 0, totalVerts * 2);
                    int[] psCopy = new int[partCount];
                    int[] pcCopy = new int[partCount];
                    System.arraycopy(partStartsScratch, 0, psCopy, 0, partCount);
                    System.arraycopy(partCountsScratch, 0, pcCopy, 0, partCount);
                    roads.add(new VectorTile.RoadFeature(VectorTile.ROAD_WATERWAY, ptsCopy, psCopy, pcCopy));
                } else if (ln.equals("boundary") && adminLevel <= 4) {
                    short[] ptsCopy = new short[totalVerts * 2];
                    System.arraycopy(ptsScratch, 0, ptsCopy, 0, totalVerts * 2);
                    int[] psCopy = new int[partCount];
                    int[] pcCopy = new int[partCount];
                    System.arraycopy(partStartsScratch, 0, psCopy, 0, partCount);
                    System.arraycopy(partCountsScratch, 0, pcCopy, 0, partCount);
                    roads.add(new VectorTile.RoadFeature(VectorTile.ROAD_BOUNDARY, ptsCopy, psCopy, pcCopy));
                } else if (ln.equals("transportation_name")) {
                    // Place label at midpoint of the longest part
                    int bestPart = 0;
                    int bestLen = partCountsScratch[0];
                    for (int p = 1; p < partCount; p++) {
                        if (partCountsScratch[p] > bestLen) {
                            bestLen = partCountsScratch[p];
                            bestPart = p;
                        }
                    }
                    int midIdx = partStartsScratch[bestPart] + (bestLen / 2);
                    short mx = ptsScratch[midIdx * 2];
                    short my = ptsScratch[midIdx * 2 + 1];
                    if (mx >= 0 && mx <= extent && my >= 0 && my <= extent) {
                        boolean isMajor = cls.equals("motorway") || cls.equals("trunk") || cls.equals("primary");
                        if (isMajor && ref.length() > 0 && ref.length() <= 8) {
                            labels.add(new VectorTile.LabelFeature(VectorTile.LABEL_SHIELD, (byte) 2, mx, my, ref));
                        } else if (bestName.length() > 0 && bestName.length() <= 32) {
                            byte prio = isMajor ? (byte) 4 : (cls.equals("secondary") || cls.equals("tertiary") ? (byte) 5 : (byte) 7);
                            labels.add(new VectorTile.LabelFeature(VectorTile.LABEL_ROAD, prio, mx, my, bestName));
                        }
                    }
                }
            } else if (geomType == GEOM_POINT) {
                if (ln.equals("place") && bestName.length() > 0 && bestName.length() <= 30) {
                    short px = ptsScratch[0];
                    short py = ptsScratch[1];
                    if (px >= 0 && px <= extent && py >= 0 && py <= extent) {
                        byte lKind = VectorTile.LABEL_SUBURB;
                        byte prio = (byte) Math.min(20, Math.max(1, rank));
                        if (cls.equals("city")) {
                            lKind = VectorTile.LABEL_CITY;
                            prio = (byte) Math.min(5, Math.max(1, rank));
                        } else if (cls.equals("town")) {
                            lKind = VectorTile.LABEL_TOWN;
                            prio = (byte) Math.min(8, Math.max(3, rank));
                        } else if (cls.equals("suburb") || cls.equals("neighbourhood") || cls.equals("village")) {
                            lKind = VectorTile.LABEL_SUBURB;
                            prio = (byte) Math.min(12, Math.max(6, rank));
                        } else {
                            continue;
                        }
                        labels.add(new VectorTile.LabelFeature(lKind, prio, px, py, bestName));
                    }
                }
            }
        }
        return extent;
    }

    private static byte mapRoadClass(String cls) {
        if (cls.equals("motorway")) return VectorTile.ROAD_MOTORWAY;
        if (cls.equals("trunk")) return VectorTile.ROAD_TRUNK;
        if (cls.equals("primary")) return VectorTile.ROAD_PRIMARY;
        if (cls.equals("secondary")) return VectorTile.ROAD_SECONDARY;
        if (cls.equals("tertiary")) return VectorTile.ROAD_TERTIARY;
        if (cls.equals("minor") || cls.equals("street") || cls.equals("unclassified") || cls.equals("residential")) {
            return VectorTile.ROAD_MINOR;
        }
        if (cls.equals("service") || cls.equals("track") || cls.equals("path") || cls.equals("pedestrian")) {
            return VectorTile.ROAD_SERVICE;
        }
        if (cls.equals("rail") || cls.equals("transit")) return VectorTile.ROAD_RAIL;
        return 0;
    }

    private static Object decodeValue(byte[] buf, int pos, int end) {
        while (pos < end) {
            int tag = (int) readVarint(buf, pos);
            pos = skipVarint(buf, pos);
            int fn = tag >>> 3;
            int wt = tag & 7;
            if (fn == 1 && wt == 2) { // string
                int len = (int) readVarint(buf, pos);
                pos = skipVarint(buf, pos);
                if (len < 0 || pos + len > end) return null;
                return utf8(buf, pos, len);
            } else if (fn == 2 && wt == 5) { // float
                return Float.valueOf(Float.intBitsToFloat(readFixed32(buf, pos)));
            } else if (fn == 3 && wt == 1) { // double
                return Double.valueOf(Double.longBitsToDouble(readFixed64(buf, pos)));
            } else if ((fn == 4 || fn == 5) && wt == 0) { // int64 / uint64
                return Long.valueOf(readVarint(buf, pos));
            } else if (fn == 6 && wt == 0) { // sint64
                return Long.valueOf(zigzag64(readVarint(buf, pos)));
            } else if (fn == 7 && wt == 0) { // bool
                return Boolean.valueOf(readVarint(buf, pos) != 0);
            } else {
                pos = skipField(buf, pos, end, wt);
            }
        }
        return null;
    }

    private static long readVarint(byte[] buf, int pos) {
        long result = 0L;
        int shift = 0;
        while (pos < buf.length && shift < 64) {
            int b = buf[pos++] & 0xFF;
            result |= ((long) (b & 0x7F)) << shift;
            if ((b & 0x80) == 0) break;
            shift += 7;
        }
        return result;
    }

    private static int skipVarint(byte[] buf, int pos) {
        while (pos < buf.length) {
            if ((buf[pos++] & 0x80) == 0) break;
        }
        return pos;
    }

    private static int skipField(byte[] buf, int pos, int end, int wireType) {
        if (wireType == 0) return skipVarint(buf, pos);
        if (wireType == 1) return Math.min(end, pos + 8);
        if (wireType == 2) {
            int len = (int) readVarint(buf, pos);
            pos = skipVarint(buf, pos);
            return Math.min(end, pos + Math.max(0, len));
        }
        if (wireType == 5) return Math.min(end, pos + 4);
        return end;
    }

    private static int readFixed32(byte[] b, int p) {
        return (b[p] & 0xFF)
                | ((b[p + 1] & 0xFF) << 8)
                | ((b[p + 2] & 0xFF) << 16)
                | ((b[p + 3] & 0xFF) << 24);
    }

    private static long readFixed64(byte[] b, int p) {
        long lo = readFixed32(b, p) & 0xFFFFFFFFL;
        long hi = readFixed32(b, p + 4) & 0xFFFFFFFFL;
        return lo | (hi << 32);
    }

    private static int zigzag(int n) {
        return (n >>> 1) ^ -(n & 1);
    }

    private static long zigzag64(long n) {
        return (n >>> 1) ^ -(n & 1L);
    }

    private static short clampShort(int v) {
        if (v < -32768) return -32768;
        if (v > 32767) return 32767;
        return (short) v;
    }

    private static short[] growShort(short[] src) {
        short[] dst = new short[src.length * 2];
        System.arraycopy(src, 0, dst, 0, src.length);
        return dst;
    }

    private static int[] growInt(int[] src) {
        int[] dst = new int[src.length * 2];
        System.arraycopy(src, 0, dst, 0, src.length);
        return dst;
    }

    private static String utf8(byte[] buf, int off, int len) {
        try {
            return new String(buf, off, len, "UTF-8");
        } catch (Throwable ignored) {
            return new String(buf, off, len);
        }
    }
}
