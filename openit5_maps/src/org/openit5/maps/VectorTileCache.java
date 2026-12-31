package org.openit5.maps;

import android.os.Handler;

import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.Map;
import java.util.Set;

/**
 * Pure-Java API 10 LRU cache + background decode worker for decoded MVT VectorTiles.
 * Capped at 36 tiles (~1.5 MB typical on 64 MB Dalvik heap).
 */
public final class VectorTileCache {

    private static final int MAX_CACHE_TILES = 36;
    private static final int MAX_PENDING = 18;
    private static final int MAX_MISSING = 512;

    private static final class Req {
        final long key;
        final int z;
        final int x;
        final int y;
        final int epoch;
        final MbtilesReader reader;

        Req(long key, int z, int x, int y, int epoch, MbtilesReader reader) {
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

    // UI-thread only access-order LRU
    private final LinkedHashMap<Long, VectorTile> lru = new LinkedHashMap<Long, VectorTile>(48, 0.75f, true);

    private final Object queueLock = new Object();
    private final LinkedList<Req> pending = new LinkedList<Req>();
    private final Set<Long> inFlight = new HashSet<Long>();
    private final Set<Long> missing = new HashSet<Long>();
    private volatile int currentEpoch = 0;
    private volatile boolean alive = true;
    private final Thread worker;

    public VectorTileCache(Handler uiHandler, Runnable onTileLoaded) {
        this.uiHandler = uiHandler;
        this.onTileLoaded = onTileLoaded;
        this.worker = new Thread(new Runnable() {
            @Override
            public void run() {
                workerLoop();
            }
        }, "OpenIT5-VecLoader");
        this.worker.setDaemon(true);
        this.worker.setPriority(Thread.NORM_PRIORITY - 1);
        this.worker.start();
    }

    public VectorTile getIfCached(int z, int x, int y) {
        return lru.get(Long.valueOf(TileCache.packKey(z, x, y)));
    }

    public VectorTile getOrRequest(MbtilesReader reader, int z, int x, int y) {
        long k = TileCache.packKey(z, x, y);
        Long key = Long.valueOf(k);
        VectorTile hit = lru.get(key);
        if (hit != null) {
            return hit;
        }
        if (reader == null || !reader.isOpen()) {
            return null;
        }
        synchronized (queueLock) {
            if (missing.contains(key) || inFlight.contains(key)) {
                return null;
            }
            inFlight.add(key);
            pending.addLast(new Req(k, z, x, y, currentEpoch, reader));
            while (pending.size() > MAX_PENDING) {
                Req dropped = pending.removeFirst();
                inFlight.remove(Long.valueOf(dropped.key));
            }
            queueLock.notifyAll();
        }
        return null;
    }

    private void workerLoop() {
        while (alive) {
            Req req = null;
            synchronized (queueLock) {
                while (alive && pending.isEmpty()) {
                    try {
                        queueLock.wait();
                    } catch (InterruptedException ignored) {}
                }
                if (!alive) break;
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

            VectorTile decoded = null;
            boolean found = false;
            try {
                byte[] blob = req.reader.getTileBytes(req.z, req.x, req.y);
                if (blob != null && blob.length > 0) {
                    found = true;
                    decoded = MvtDecoder.decode(blob);
                }
            } catch (OutOfMemoryError oom) {
                uiHandler.post(new Runnable() {
                    @Override
                    public void run() {
                        trimHalfUi();
                    }
                });
            } catch (Throwable ignored) {}

            final Long keyObj = Long.valueOf(req.key);
            final int reqEpoch = req.epoch;
            final VectorTile finalTile = decoded;

            synchronized (queueLock) {
                inFlight.remove(keyObj);
                if (!found && reqEpoch == currentEpoch) {
                    if (missing.size() >= MAX_MISSING) {
                        missing.clear();
                    }
                    missing.add(keyObj);
                }
            }

            if (finalTile != null) {
                uiHandler.post(new Runnable() {
                    @Override
                    public void run() {
                        if (!alive || reqEpoch != currentEpoch) return;
                        lru.put(keyObj, finalTile);
                        while (lru.size() > MAX_CACHE_TILES) {
                            Iterator<Map.Entry<Long, VectorTile>> it = lru.entrySet().iterator();
                            if (!it.hasNext()) break;
                            it.next();
                            it.remove();
                        }
                        if (onTileLoaded != null) {
                            onTileLoaded.run();
                        }
                    }
                });
            }
        }
    }

    private void trimHalfUi() {
        int target = MAX_CACHE_TILES / 2;
        while (lru.size() > target) {
            Iterator<Map.Entry<Long, VectorTile>> it = lru.entrySet().iterator();
            if (!it.hasNext()) break;
            it.next();
            it.remove();
        }
    }

    public void clear() {
        synchronized (queueLock) {
            currentEpoch++;
            pending.clear();
            inFlight.clear();
            missing.clear();
            queueLock.notifyAll();
        }
        lru.clear();
    }

    public void shutdown() {
        alive = false;
        clear();
        worker.interrupt();
    }
}
