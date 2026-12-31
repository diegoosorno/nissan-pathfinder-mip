package org.openit5.media;

import android.app.Activity;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.KeyEvent;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * OpenIT5 Now Playing — Live media controller & album art display for IT Gen 5 (API 10).
 * Connects to OpenIT5 Companion (192.168.0.3:8088/api/media*) over Bluetooth MIP/SLIP.
 */
public final class MainActivity extends Activity implements NowPlayingView.Actions, SensorEventListener {

    private static final int TYPE_VEHICLE_SPEED = 17;
    private static final int TYPE_ILLUMI = 27;
    private static final long POLL_INTERVAL_MS = 2000L;
    private static final long UI_TICK_MS = 500L;

    private NowPlayingView view;
    private Handler uiHandler;
    private ExecutorService netPool;
    private SensorManager sensorManager;

    private boolean active = false;
    private boolean pollInFlight = false;
    private boolean demoMode = false;
    private boolean demoPlaying = true;
    private long demoPosMs = 68000L;
    private String currentArtHash = "";
    private Bitmap currentArtBmp = null;

    private final Runnable pollTask = new Runnable() {
        @Override
        public void run() {
            if (!active) return;
            if (!demoMode) {
                triggerPoll();
            }
            uiHandler.postDelayed(this, POLL_INTERVAL_MS);
        }
    };

    private final Runnable uiTickTask = new Runnable() {
        @Override
        public void run() {
            if (!active) return;
            if (demoMode) {
                if (demoPlaying) {
                    demoPosMs = (demoPosMs + UI_TICK_MS) % 234000L;
                }
                view.setMediaState(MediaState.demo(demoPlaying, demoPosMs), false);
            } else {
                view.invalidate();
            }
            uiHandler.postDelayed(this, UI_TICK_MS);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        I18n.sync(this);
        uiHandler = new Handler(Looper.getMainLooper());
        netPool = Executors.newSingleThreadExecutor();
        sensorManager = (SensorManager) getSystemService(SENSOR_SERVICE);

        view = new NowPlayingView(this, this);
        setContentView(view);
    }

    @Override
    protected void onResume() {
        super.onResume();
        I18n.sync(this);
        active = true;
        registerSensors();
        uiHandler.removeCallbacks(pollTask);
        uiHandler.removeCallbacks(uiTickTask);
        uiHandler.post(pollTask);
        uiHandler.post(uiTickTask);
    }

    @Override
    protected void onPause() {
        super.onPause();
        active = false;
        uiHandler.removeCallbacks(pollTask);
        uiHandler.removeCallbacks(uiTickTask);
        unregisterSensors();
    }

    @Override
    protected void onDestroy() {
        if (netPool != null) {
            netPool.shutdownNow();
            netPool = null;
        }
        if (currentArtBmp != null && !currentArtBmp.isRecycled()) {
            currentArtBmp.recycle();
            currentArtBmp = null;
        }
        super.onDestroy();
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        I18n.sync(this);
        if (view != null) view.invalidate();
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        switch (keyCode) {
            case KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE:
            case KeyEvent.KEYCODE_DPAD_CENTER:
                onPlayPause();
                return true;
            case KeyEvent.KEYCODE_MEDIA_NEXT:
            case KeyEvent.KEYCODE_DPAD_RIGHT:
                onNext();
                return true;
            case KeyEvent.KEYCODE_MEDIA_PREVIOUS:
            case KeyEvent.KEYCODE_DPAD_LEFT:
                onPrev();
                return true;
            default:
                return super.onKeyDown(keyCode, event);
        }
    }

    private void triggerPoll() {
        if (pollInFlight || netPool == null || netPool.isShutdown()) return;
        pollInFlight = true;
        netPool.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    String json = MediaClient.fetchState();
                    final MediaState ms = MediaState.parse(json);
                    if (ms != null) {
                        maybeFetchArt(ms);
                        uiHandler.post(new Runnable() {
                            @Override
                            public void run() {
                                if (!demoMode) {
                                    view.setMediaState(ms, true);
                                }
                            }
                        });
                    }
                } catch (Exception e) {
                    uiHandler.post(new Runnable() {
                        @Override
                        public void run() {
                            if (!demoMode) {
                                view.setMediaState(null, false);
                            }
                        }
                    });
                } finally {
                    pollInFlight = false;
                }
            }
        });
    }

    private void sendCmd(final String action, final String paramKey, final long paramVal) {
        if (demoMode) {
            if ("play_pause".equals(action)) demoPlaying = !demoPlaying;
            else if ("seek".equals(action)) demoPosMs = Math.max(0L, Math.min(paramVal, 234000L));
            else if ("seek_rel".equals(action)) demoPosMs = Math.max(0L, Math.min(demoPosMs + paramVal, 234000L));
            else if ("next".equals(action) || "prev".equals(action)) demoPosMs = 0L;
            view.setMediaState(MediaState.demo(demoPlaying, demoPosMs), false);
            return;
        }
        if (netPool == null || netPool.isShutdown()) return;
        netPool.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    String json = MediaClient.sendCommand(action, paramKey, paramVal);
                    final MediaState ms = MediaState.parse(json);
                    if (ms != null) {
                        maybeFetchArt(ms);
                        uiHandler.post(new Runnable() {
                            @Override
                            public void run() {
                                view.setMediaState(ms, true);
                            }
                        });
                    }
                } catch (Exception ignored) {
                    uiHandler.post(new Runnable() {
                        @Override
                        public void run() {
                            view.setMediaState(null, false);
                        }
                    });
                }
            }
        });
    }

    private void maybeFetchArt(MediaState ms) {
        if (!ms.hasArt || ms.artHash == null || ms.artHash.length() == 0) {
            if (currentArtHash.length() > 0) {
                currentArtHash = "";
                uiHandler.post(new Runnable() {
                    @Override
                    public void run() {
                        Bitmap old = currentArtBmp;
                        currentArtBmp = null;
                        view.setArtBitmap(null);
                        if (old != null && !old.isRecycled()) old.recycle();
                    }
                });
            }
            return;
        }
        if (ms.artHash.equals(currentArtHash)) {
            return;
        }
        try {
            byte[] jpeg = MediaClient.fetchArt();
            if (jpeg != null && jpeg.length > 0) {
                final Bitmap bmp = BitmapFactory.decodeByteArray(jpeg, 0, jpeg.length);
                if (bmp != null) {
                    currentArtHash = ms.artHash;
                    uiHandler.post(new Runnable() {
                        @Override
                        public void run() {
                            Bitmap old = currentArtBmp;
                            currentArtBmp = bmp;
                            view.setArtBitmap(bmp);
                            if (old != null && !old.isRecycled() && old != bmp) old.recycle();
                        }
                    });
                }
            }
        } catch (Exception ignored) {}
    }

    @Override public void onPlayPause()             { sendCmd("play_pause", null, 0L); }
    @Override public void onPrev()                  { sendCmd("prev", null, 0L); }
    @Override public void onNext()                  { sendCmd("next", null, 0L); }
    @Override public void onSeekRelative(long dMs)  { sendCmd("seek_rel", "delta", dMs); }
    @Override public void onSeekTo(long posMs)      { sendCmd("seek", "pos", posMs); }
    @Override public void onVolumeUp()              { sendCmd("vol_up", null, 0L); }
    @Override public void onVolumeDown()            { sendCmd("vol_down", null, 0L); }
    @Override public void onNextSource()            { sendCmd("next_source", null, 0L); }

    @Override
    public void onToggleDemo() {
        demoMode = !demoMode;
        view.setDemoMode(demoMode);
        if (demoMode) {
            view.setMediaState(MediaState.demo(demoPlaying, demoPosMs), false);
        } else {
            triggerPoll();
        }
    }

    private void registerSensors() {
        if (sensorManager == null) return;
        registerSensorByType(TYPE_VEHICLE_SPEED);
        registerSensorByType(TYPE_ILLUMI);
    }

    private void registerSensorByType(int type) {
        try {
            Sensor s = sensorManager.getDefaultSensor(type);
            if (s == null) {
                List<Sensor> all = sensorManager.getSensorList(Sensor.TYPE_ALL);
                if (all != null) {
                    for (int i = 0; i < all.size(); i++) {
                        Sensor cand = all.get(i);
                        if (cand != null && cand.getType() == type) {
                            s = cand;
                            break;
                        }
                    }
                }
            }
            if (s != null) {
                sensorManager.registerListener(this, s, SensorManager.SENSOR_DELAY_NORMAL);
            }
        } catch (Exception ignored) {}
    }

    private void unregisterSensors() {
        if (sensorManager == null) return;
        try { sensorManager.unregisterListener(this); } catch (Exception ignored) {}
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (event == null || event.sensor == null || event.values == null || event.values.length == 0) return;
        int t = event.sensor.getType();
        if (t == TYPE_ILLUMI) {
            view.setNightDim(Math.abs(event.values[0]) >= 0.5f);
        } else if (t == TYPE_VEHICLE_SPEED) {
            view.setSpeed(true, Math.max(0f, event.values[0]));
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {}
}
