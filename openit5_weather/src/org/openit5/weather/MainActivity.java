package org.openit5.weather;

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
 * OpenIT5 Weather — Automotive weather dashboard for Nissan / Infiniti IT Gen 5 (API 10).
 * Fetches compact forecasts from OpenIT5 Companion (192.168.0.3:8088/api/weather),
 * reads native "ivi" GPS and Ygomi CAN sensors (speed=17, illumi=27).
 */
public final class MainActivity extends Activity implements WeatherView.Actions, SensorEventListener {

    private static final int TYPE_VEHICLE_SPEED = 17;
    private static final int TYPE_ILLUMI = 27;
    private static final long AUTO_REFRESH_MS = 10L * 60L * 1000L;
    private static final double MOVE_REFRESH_KM = 15.0;
    private static final double AHEAD_DISTANCE_KM = 45.0;

    private WeatherView weatherView;
    private Handler mainHandler;
    private LocationManager locationManager;
    private SensorManager sensorManager;

    private boolean imperial = false;
    private boolean hasGps = false;
    private double lat = WeatherCache.DEFAULT_LAT;
    private double lon = WeatherCache.DEFAULT_LON;
    private boolean hasBearing = false;
    private double bearingDeg = 0.0;
    private double speedKmh = 0.0;
    private boolean nightDim = false;

    private WeatherData currentData;
    private boolean fetchInFlight = false;
    private long lastFetchMs = 0L;
    private double lastFetchLat = Double.NaN;
    private double lastFetchLon = Double.NaN;

    private final Runnable autoRefreshTask = new Runnable() {
        @Override
        public void run() {
            if (System.currentTimeMillis() - lastFetchMs >= AUTO_REFRESH_MS) {
                triggerRefresh(false);
            }
            mainHandler.postDelayed(this, 60L * 1000L);
        }
    };

    private final LocationListener locationListener = new LocationListener() {
        @Override
        public void onLocationChanged(Location loc) {
            if (loc == null) return;
            updateLocation(loc);
        }

        @Override
        public void onStatusChanged(String provider, int status, Bundle extras) {}

        @Override
        public void onProviderEnabled(String provider) {}

        @Override
        public void onProviderDisabled(String provider) {}
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        I18n.sync(this);
        mainHandler = new Handler(Looper.getMainLooper());

        imperial = WeatherCache.isImperial(this);
        hasGps = WeatherCache.hasSavedGps(this);
        lat = WeatherCache.getLastLat(this);
        lon = WeatherCache.getLastLon(this);

        weatherView = new WeatherView(this, this);
        weatherView.setImperial(imperial);
        weatherView.setTelemetry(hasGps, lat, lon, hasBearing, bearingDeg, speedKmh);
        setContentView(weatherView);

        // Load cached payload immediately for offline-first startup
        String cachedJson = WeatherCache.loadJson(this);
        if (cachedJson != null) {
            WeatherData parsed = WeatherData.parse(cachedJson);
            if (parsed != null && parsed.ok) {
                currentData = parsed;
                weatherView.setWeatherData(parsed, true, "");
            }
        }

        locationManager = (LocationManager) getSystemService(LOCATION_SERVICE);
        sensorManager = (SensorManager) getSystemService(SENSOR_SERVICE);

        // Attempt initial fetch on launch
        triggerRefresh(false);
    }

    @Override
    protected void onResume() {
        super.onResume();
        I18n.sync(this);
        registerLocation();
        registerSensors();
        mainHandler.removeCallbacks(autoRefreshTask);
        mainHandler.postDelayed(autoRefreshTask, 60L * 1000L);
        weatherView.invalidate();
    }

    @Override
    protected void onPause() {
        super.onPause();
        mainHandler.removeCallbacks(autoRefreshTask);
        unregisterLocation();
        unregisterSensors();
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        I18n.sync(this);
        if (weatherView != null) {
            weatherView.invalidate();
        }
    }

    @Override
    public void onRefreshPressed() {
        triggerRefresh(true);
    }

    @Override
    public void onToggleUnitsPressed() {
        imperial = !imperial;
        WeatherCache.setImperial(this, imperial);
        weatherView.setImperial(imperial);
        triggerRefresh(true);
    }

    private void registerLocation() {
        if (locationManager == null) return;
        boolean subscribed = false;
        try {
            locationManager.requestLocationUpdates("ivi", 5000L, 50f, locationListener, Looper.getMainLooper());
            subscribed = true;
            Location last = locationManager.getLastKnownLocation("ivi");
            if (last != null) updateLocation(last);
        } catch (Exception ignored) {}

        if (!subscribed) {
            try {
                locationManager.requestLocationUpdates(
                        LocationManager.GPS_PROVIDER, 5000L, 50f, locationListener, Looper.getMainLooper());
                Location last = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER);
                if (last != null) updateLocation(last);
            } catch (Exception ignored) {}
        }
    }

    private void unregisterLocation() {
        if (locationManager == null) return;
        try {
            locationManager.removeUpdates(locationListener);
        } catch (Exception ignored) {}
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
        try {
            sensorManager.unregisterListener(this);
        } catch (Exception ignored) {}
    }

    private void updateLocation(Location loc) {
        hasGps = true;
        lat = loc.getLatitude();
        lon = loc.getLongitude();
        if (loc.hasBearing()) {
            hasBearing = true;
            bearingDeg = loc.getBearing();
        }
        WeatherCache.saveLocation(this, lat, lon);
        weatherView.setTelemetry(hasGps, lat, lon, hasBearing, bearingDeg, speedKmh);

        if (!Double.isNaN(lastFetchLat) && !Double.isNaN(lastFetchLon)) {
            double moved = GeoAhead.distanceKm(lastFetchLat, lastFetchLon, lat, lon);
            if (moved >= MOVE_REFRESH_KM) {
                triggerRefresh(false);
            }
        }
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (event == null || event.sensor == null || event.values == null || event.values.length == 0) {
            return;
        }
        int type = event.sensor.getType();
        float v = event.values[0];
        if (type == TYPE_VEHICLE_SPEED) {
            if (!Float.isNaN(v) && v >= 0f && v < 400f) {
                speedKmh = v;
                weatherView.setTelemetry(hasGps, lat, lon, hasBearing, bearingDeg, speedKmh);
            }
        } else if (type == TYPE_ILLUMI) {
            boolean night = (v >= 0.5f);
            if (night != nightDim) {
                nightDim = night;
                weatherView.setNightDim(nightDim);
            }
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {}

    private void triggerRefresh(final boolean userInitiated) {
        if (fetchInFlight) return;
        fetchInFlight = true;
        weatherView.setLoading(true);

        final double reqLat = lat;
        final double reqLon = lon;
        final boolean reqImp = imperial;
        Double aheadLat = null;
        Double aheadLon = null;
        if (hasGps && hasBearing && speedKmh >= 10.0) {
            double[] dst = GeoAhead.destinationPoint(reqLat, reqLon, bearingDeg, AHEAD_DISTANCE_KM);
            aheadLat = Double.valueOf(dst[0]);
            aheadLon = Double.valueOf(dst[1]);
        }
        final Double fAheadLat = aheadLat;
        final Double fAheadLon = aheadLon;

        new Thread(new Runnable() {
            @Override
            public void run() {
                String raw = null;
                WeatherData parsed = null;
                String errMsg = "";
                try {
                    raw = WeatherClient.fetch(reqLat, reqLon, reqImp, fAheadLat, fAheadLon);
                    parsed = WeatherData.parse(raw);
                    if (parsed == null) {
                        errMsg = I18n.t("Respuesta inválida", "Invalid response");
                    } else if (!parsed.ok) {
                        errMsg = parsed.error != null && parsed.error.length() > 0
                                ? parsed.error : I18n.t("Error del servicio", "Service error");
                    }
                } catch (Exception e) {
                    errMsg = e.getMessage() != null ? e.getMessage()
                            : I18n.t("Sin enlace Companion", "No Companion link");
                }

                final String finalRaw = raw;
                final WeatherData finalData = parsed;
                final String finalErr = errMsg;
                mainHandler.post(new Runnable() {
                    @Override
                    public void run() {
                        fetchInFlight = false;
                        weatherView.setLoading(false);
                        if (finalData != null && finalData.ok && finalRaw != null) {
                            currentData = finalData;
                            lastFetchMs = System.currentTimeMillis();
                            lastFetchLat = reqLat;
                            lastFetchLon = reqLon;
                            WeatherCache.saveJson(MainActivity.this, finalRaw, reqLat, reqLon);
                            weatherView.setWeatherData(finalData, finalData.stale, "");
                        } else {
                            // Keep cached data visible if available
                            String msg = userInitiated ? finalErr : I18n.t("SIN CONEXIÓN", "OFFLINE");
                            weatherView.setWeatherData(currentData, true, msg);
                        }
                    }
                });
            }
        }).start();
    }
}
