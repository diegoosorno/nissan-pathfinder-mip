package org.openit5.maps;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Handler;

import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.Map;
import java.util.Set;

/**
 * Pure-Java API 10 LRU tile cache + single background decode worker tuned for
 * the IT Gen 5 64 MB Dalvik heap:
 *  - Decodes tiles as RGB_565 (128 KB per 256x256 tile) with inPurgeable/inInputShareable
 *  - Caps LRU at 48 tiles (~6 MB max)
 *  - Inserts and calls Bitmap.recycle() strictly on the UI thread so onDraw never sees recycled bitmaps
 *  - LIFO pending queue capped at 24 requests so panning stays responsive
 */
public final class TileCache {

    private static final int MAX_CACHE_TILES = 48;
    private static final int MAX_PENDING = 24;
    private static final int MAX_MISSING = 512;

    private static final class TileRequest {
        final long key;
        final int z;
        final int x;
        final int y;
        final int epoch;
        final MbtilesReader reader;

        TileRequest(long key, int z, int x, int y, int epoch, MbtilesReader reader) {
            this.key = key;
            this.z = z;
            this.x = x;
            this.y = y;
            this.epoch = epoch;
            this.reader = reader;
        }
    }

    private final Handler uiHandler;
    private final Runnable onTileLoaded;

    // UI-thread only LRU map (access-order)
    private final LinkedHashMap<Long, Bitmap> lru = new LinkedHashMap<Long, Bitmap>(64, 0.75f, true);

    // Background synchronization state
    private final Object queueLock = new Object();
    private final LinkedList<TileRequest> pending = new LinkedList<TileRequest>();
    private final Set<Long> inFlight = new HashSet<Long>();
    private final Set<Long> missing = new HashSet<Long>();
    private volatile int currentEpoch = 0;
    private volatile boolean alive = true;
    private final Thread worker;

    private final BitmapFactory.Options decodeOpts;

    public TileCache(Handler uiHandler, Runnable onTileLoaded) {
        this.uiHandler = uiHandler;
        this.onTileLoaded = onTileLoaded;

        this.decodeOpts = new BitmapFactory.Options();
        this.decodeOpts.inPreferredConfig = Bitmap.Config.RGB_565;
        this.decodeOpts.inDither = true;
        this.decodeOpts.inPurgeable = true;
        this.decodeOpts.inInputShareable = true;

        this.worker = new Thread(new Runnable() {
            @Override
            public void run() {
                workerLoop();
            }
        }, "OpenIT5-TileLoader");
        this.worker.setDaemon(true);
        this.worker.setPriority(Thread.NORM_PRIORITY - 1);
        this.worker.start();
    }

    public static long packKey(int z, int x, int y) {
        return (((long) z & 0x3FL) << 44) | (((long) x & 0x3FFFFFL) << 22) | ((long) y & 0x3FFFFFL);
    }

    /** UI-thread only lookup (does not enqueue a load). */
    public Bitmap getIfCached(int z, int x, int y) {
        Long key = Long.valueOf(packKey(z, x, y));
        Bitmap bmp = lru.get(key);
        if (bmp != null && bmp.isRecycled()) {
            lru.remove(key);
            return null;
        }
        return bmp;
    }

    /** UI-thread only lookup that enqueues a background load when absent. */
    public Bitmap getOrRequest(MbtilesReader reader, int z, int x, int y) {
        long k = packKey(z, x, y);
        Long key = Long.valueOf(k);
        Bitmap bmp = lru.get(key);
        if (bmp != null) {
            if (!bmp.isRecycled()) {
                return bmp;
            }
            lru.remove(key);
        }
        if (reader == null || !reader.isOpen()) {
            return null;
        }
        synchronized (queueLock) {
            if (missing.contains(key) || inFlight.contains(key)) {
                return null;
            }
            inFlight.add(key);
            pending.addLast(new TileRequest(k, z, x, y, currentEpoch, reader));
            while (pending.size() > MAX_PENDING) {
                TileRequest dropped = pending.removeFirst();
                inFlight.remove(Long.valueOf(dropped.key));
            }
            queueLock.notifyAll();
        }
        return null;
    }

    private void workerLoop() {
        while (alive) {
            TileRequest req = null;
            synchronized (queueLock) {
                while (alive && pending.isEmpty()) {
                    try {
                        queueLock.wait();
                    } catch (InterruptedException ignored) {}
                }
                if (!alive) break;
                // LIFO: most recent visible tiles load first during panning
                req = pending.removeLast();
            }

            if (req == null || req.epoch != currentEpoch) {
                if (req != null) {
                    synchronized (queueLock) {
                        inFlight.remove(Long.valueOf(req.key));
                    }
                }
                continue;
            }

            Bitmap decoded = null;
            boolean found = false;
            try {
                byte[] data = req.reader.getTileBytes(req.z, req.x, req.y);
                if (data != null && data.length > 0) {
                    found = true;
                    decoded = BitmapFactory.decodeByteArray(data, 0, data.length, decodeOpts);
                }
            } catch (OutOfMemoryError oom) {
                // Emergency trim on UI thread
                uiHandler.post(new Runnable() {
                    @Override
                    public void run() {
                        trimHalfUi();
                    }
                });
            } catch (Throwable ignored) {
            }

            final Long keyObj = Long.valueOf(req.key);
            final int reqEpoch = req.epoch;
            final Bitmap finalBmp = decoded;

            synchronized (queueLock) {
                inFlight.remove(keyObj);
                if (!found && reqEpoch == currentEpoch) {
                    if (missing.size() >= MAX_MISSING) {
                        missing.clear();
                    }
                    missing.add(keyObj);
                }
            }

            if (finalBmp != null) {
                uiHandler.post(new Runnable() {
                    @Override
                    public void run() {
                        if (!alive || reqEpoch != currentEpoch) {
                            if (!finalBmp.isRecycled()) {
                                finalBmp.recycle();
                            }
                            return;
                        }
                        insertOnUi(keyObj, finalBmp);
                        if (onTileLoaded != null) {
                            onTileLoaded.run();
                        }
                    }
                });
            }
        }
    }

    private void insertOnUi(Long key, Bitmap bmp) {
        Bitmap prev = lru.put(key, bmp);
        if (prev != null && prev != bmp && !prev.isRecycled()) {
            prev.recycle();
        }
        while (lru.size() > MAX_CACHE_TILES) {
            Iterator<Map.Entry<Long, Bitmap>> it = lru.entrySet().iterator();
            if (!it.hasNext()) break;
            Map.Entry<Long, Bitmap> oldest = it.next();
            it.remove();
            Bitmap oldBmp = oldest.getValue();
            if (oldBmp != null && !oldBmp.isRecycled()) {
                oldBmp.recycle();
            }
        }
    }

    private void trimHalfUi() {
        int target = MAX_CACHE_TILES / 2;
        while (lru.size() > target) {
            Iterator<Map.Entry<Long, Bitmap>> it = lru.entrySet().iterator();
            if (!it.hasNext()) break;
            Map.Entry<Long, Bitmap> oldest = it.next();
            it.remove();
            Bitmap oldBmp = oldest.getValue();
            if (oldBmp != null && !oldBmp.isRecycled()) {
                oldBmp.recycle();
            }
        }
    }

    /** Clears cache and invalidates in-flight loads. Call from UI thread. */
    public void clear() {
        synchronized (queueLock) {
            currentEpoch++;
            pending.clear();
            inFlight.clear();
            missing.clear();
            queueLock.notifyAll();
        }
        Iterator<Bitmap> it = lru.values().iterator();
        while (it.hasNext()) {
            Bitmap b = it.next();
            if (b != null && !b.isRecycled()) {
                b.recycle();
            }
        }
        lru.clear();
    }

    /** Stops background thread and recycles bitmaps. Call from UI thread. */
    public void shutdown() {
        alive = false;
        clear();
        worker.interrupt();
    }
}
