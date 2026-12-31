package org.openit5.offroad;

import android.app.Activity;
import android.content.res.Configuration;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import java.util.List;

/**
 * OpenIT5 Off-Road & Towing — 100% offline Overland 4x4 & towing monitor for IT Gen 5 (API 10).
 */
public final class MainActivity extends Activity
        implements OffroadView.Actions, SensorEventListener, LocationListener {

    private static final long TICK_MS = 60L;

    private OffroadSensors sensors;
    private OffroadView view;
    private SensorManager sensorManager;
    private LocationManager locationManager;
    private Handler uiHandler;
    private boolean running = false;

    private final Runnable tickRunnable = new Runnable() {
        @Override
        public void run() {
            if (!running) return;
            sensors.step(TICK_MS / 1000f);
            view.invalidate();
            uiHandler.postDelayed(this, TICK_MS);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        I18n.sync(this);
        uiHandler = new Handler(Looper.getMainLooper());
        sensors = new OffroadSensors(this);
        view = new OffroadView(this, sensors, this);
        setContentView(view);

        sensorManager = (SensorManager) getSystemService(SENSOR_SERVICE);
        locationManager = (LocationManager) getSystemService(LOCATION_SERVICE);
    }

    @Override
    protected void onResume() {
        super.onResume();
        I18n.sync(this);
        running = true;
        registerCanSensors();
        registerLocation();
        uiHandler.removeCallbacks(tickRunnable);
        uiHandler.post(tickRunnable);
    }

    @Override
    protected void onPause() {
        super.onPause();
        running = false;
        uiHandler.removeCallbacks(tickRunnable);
        if (sensorManager != null) {
            try { sensorManager.unregisterListener(this); } catch (Exception ignored) {}
        }
        if (locationManager != null) {
            try { locationManager.removeUpdates(this); } catch (Exception ignored) {}
        }
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        I18n.sync(this);
        if (view != null) view.invalidate();
    }

    private void registerCanSensors() {
        if (sensorManager == null) return;
        List<Sensor> all = null;
        try { all = sensorManager.getSensorList(Sensor.TYPE_ALL); } catch (Exception ignored) {}
        for (int type : OffroadSensors.SUBSCRIBED_TYPES) {
            try {
                Sensor s = sensorManager.getDefaultSensor(type);
                if (s == null && all != null) {
                    for (int i = 0; i < all.size(); i++) {
                        Sensor cand = all.get(i);
                        if (cand != null && cand.getType() == type) {
                            s = cand;
                            break;
                        }
                    }
                }
                if (s != null) {
                    int rate = (type == OffroadSensors.TYPE_STEERING
                            || type == OffroadSensors.TYPE_LAT_G
                            || type == OffroadSensors.TYPE_LONG_G)
                            ? SensorManager.SENSOR_DELAY_GAME
                            : SensorManager.SENSOR_DELAY_NORMAL;
                    sensorManager.registerListener(this, s, rate);
                }
            } catch (Exception ignored) {}
        }
    }

    private void registerLocation() {
        if (locationManager == null) return;
        boolean ok = false;
        try {
            locationManager.requestLocationUpdates("ivi", 1000L, 1f, this, Looper.getMainLooper());
            Location last = locationManager.getLastKnownLocation("ivi");
            if (last != null) onLocationChanged(last);
            ok = true;
        } catch (Exception ignored) {}
        if (!ok) {
            try {
                locationManager.requestLocationUpdates(
                        LocationManager.GPS_PROVIDER, 1000L, 1f, this, Looper.getMainLooper());
                Location last = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER);
                if (last != null) onLocationChanged(last);
            } catch (Exception ignored) {}
        }
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (event == null || event.sensor == null || event.values == null || event.values.length == 0) return;
        sensors.onCanEvent(event.sensor.getType(), event.values[0]);
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {}

    @Override
    public void onLocationChanged(Location loc) {
        if (loc == null || sensors.demoMode) return;
        sensors.hasGps = true;
        sensors.gpsLat = loc.getLatitude();
        sensors.gpsLon = loc.getLongitude();
        if (loc.hasAltitude()) {
            sensors.hasAlt = true;
            sensors.gpsAltM = loc.getAltitude();
        }
        if (loc.hasBearing()) {
            sensors.hasBearing = true;
            sensors.gpsBearing = loc.getBearing();
        }
        if (loc.hasSpeed()) {
            sensors.gpsSpeedKmh = loc.getSpeed() * 3.6f;
        }
    }

    @Override public void onStatusChanged(String p, int s, Bundle b) {}
    @Override public void onProviderEnabled(String p) {}
    @Override public void onProviderDisabled(String p) {}

    @Override public void onZeroCalibrate() { sensors.calibrateZero(); view.invalidate(); }
    @Override public void onResetPeaks()    { sensors.resetPeaks(); view.invalidate(); }
    @Override public void onToggleUnits()   { sensors.setImperial(!sensors.imperial); view.invalidate(); }
    @Override public void onToggleDemo()    { sensors.demoMode = !sensors.demoMode; view.invalidate(); }
    @Override public void onToggleChecklist(int i) { sensors.toggleChecklist(i); view.invalidate(); }
    @Override public void onResetChecklist()       { sensors.resetChecklist(); view.invalidate(); }
}
