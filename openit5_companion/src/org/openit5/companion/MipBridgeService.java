package org.openit5.companion;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothManager;
import android.bluetooth.BluetoothServerSocket;
import android.bluetooth.BluetoothSocket;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.IBinder;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URLDecoder;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

/**
 * Servicio en primer plano (connectedDevice) que expone el servidor Bluetooth Classic RFCOMM
 * "MIP" (UUID 3d92d640-ad7f-11e0-b780-0002a5d5c51b) y puentea tráfico SLIP/IPv4/TCP hacia
 * HAP (:8080/:8090) y OpenIT5 Store API (:8088).
 */
public final class MipBridgeService extends Service {

    public static final String ACTION_START = "org.openit5.companion.ACTION_START";
    public static final String ACTION_STOP = "org.openit5.companion.ACTION_STOP";
    public static final String ACTION_STATE_CHANGED = "org.openit5.companion.STATE_CHANGED";

    public static final UUID MIP_UUID = UUID.fromString("3d92d640-ad7f-11e0-b780-0002a5d5c51b");
    private static final String CHANNEL_ID = "openit5_mip_bridge";
    private static final int NOTIF_ID = 5088;
    private static final int MAX_LOGS = 120;

    // Estado vivo observado por MainActivity
    public static volatile boolean running = false;
    public static volatile String statusText = "Detenido";
    public static volatile String connectedDevice = null;
    public static volatile String headUnitInfo = null;
    public static volatile long rxFrames = 0L;
    public static volatile long txFrames = 0L;

    private static final LinkedList<String> LOGS = new LinkedList<String>();
    private static final SimpleDateFormat TIME_FMT = new SimpleDateFormat("HH:mm:ss", Locale.US);

    private volatile BluetoothServerSocket serverSocket;
    private volatile BluetoothSocket activeSocket;
    private volatile SlipTcpStack activeStack;
    private Thread acceptThread;
    private ScheduledExecutorService tickExecutor;

    public static void appendLog(Context ctx, String msg) {
        String line = "[" + TIME_FMT.format(new Date()) + "] " + msg;
        synchronized (LOGS) {
            LOGS.addLast(line);
            while (LOGS.size() > MAX_LOGS) {
                LOGS.removeFirst();
            }
        }
        if (ctx != null) {
            broadcastState(ctx);
        }
    }

    public static List<String> getRecentLogs() {
        synchronized (LOGS) {
            return new ArrayList<String>(LOGS);
        }
    }

    public static void clearLogs(Context ctx) {
        synchronized (LOGS) {
            LOGS.clear();
        }
        if (ctx != null) {
            broadcastState(ctx);
        }
    }

    public static void broadcastState(Context ctx) {
        if (ctx == null) return;
        Intent i = new Intent(ACTION_STATE_CHANGED);
        i.setPackage(ctx.getPackageName());
        ctx.sendBroadcast(i);
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String action = (intent != null) ? intent.getAction() : ACTION_START;
        if (ACTION_STOP.equals(action)) {
            stopBridge();
            stopSelf();
            return START_NOT_STICKY;
        }

        ensureNotificationChannel();
        Notification notif = buildNotification("Iniciando puente Bluetooth MIP...");
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(NOTIF_ID, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE);
        } else {
            startForeground(NOTIF_ID, notif);
        }

        if (!running) {
            startBridge();
        }
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        stopBridge();
        super.onDestroy();
    }

    private void startBridge() {
        if (Build.VERSION.SDK_INT >= 31 &&
                checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
            statusText = "Permiso BLUETOOTH_CONNECT denegado";
            appendLog(this, "Error: falta permiso BLUETOOTH_CONNECT");
            running = false;
            broadcastState(this);
            stopSelf();
            return;
        }

        BluetoothAdapter adapter = getBluetoothAdapter();
        if (adapter == null) {
            statusText = "Sin adaptador Bluetooth";
            appendLog(this, "Error: el dispositivo no tiene Bluetooth Classic");
            running = false;
            broadcastState(this);
            stopSelf();
            return;
        }
        if (!adapter.isEnabled()) {
            statusText = "Bluetooth desactivado";
            appendLog(this, "Error: activa Bluetooth antes de iniciar el puente MIP");
            running = false;
            broadcastState(this);
            stopSelf();
            return;
        }

        running = true;
        connectedDevice = null;
        headUnitInfo = null;
        rxFrames = 0L;
        txFrames = 0L;
        statusText = "Escuchando RFCOMM MIP...";
        tickExecutor = Executors.newSingleThreadScheduledExecutor();
        appendLog(this, "Puente MIP iniciado (192.168.0.3:8088 + HAP :8080/:8090)");
        updateNotification("Esperando conexión del head unit Nissan/Infiniti...");
        broadcastState(this);

        acceptThread = new Thread(new Runnable() {
            @Override
            public void run() {
                runRfcommLoop(adapter);
            }
        }, "openit5-mip-rfcomm");
        acceptThread.start();
    }

    private void stopBridge() {
        boolean wasRunning = running;
        running = false;
        statusText = "Detenido";
        connectedDevice = null;
        closeQuietly(activeSocket);
        activeSocket = null;
        closeQuietly(serverSocket);
        serverSocket = null;
        if (activeStack != null) {
            activeStack.closeAll();
            activeStack = null;
        }
        if (tickExecutor != null) {
            tickExecutor.shutdownNow();
            tickExecutor = null;
        }
        if (wasRunning) {
            appendLog(this, "Puente MIP detenido");
        }
        broadcastState(this);
    }

    private void runRfcommLoop(BluetoothAdapter adapter) {
        while (running) {
            BluetoothServerSocket srv = null;
            try {
                srv = adapter.listenUsingInsecureRfcommWithServiceRecord("MIP", MIP_UUID);
                serverSocket = srv;
                statusText = "Esperando head unit (MIP)...";
                updateNotification("Esperando conexión Bluetooth MIP...");
                broadcastState(this);

                BluetoothSocket sock = srv.accept();
                // Cierra el serverSocket mientras atendemos la sesión activa y se vuelve a abrir al desconectar
                closeQuietly(srv);
                serverSocket = null;

                if (!running) {
                    closeQuietly(sock);
                    break;
                }
                handleClientSocket(sock);
            } catch (SecurityException se) {
                appendLog(this, "Error de permisos Bluetooth: " + se.getMessage());
                statusText = "Permiso Bluetooth requerido";
                running = false;
                broadcastState(this);
                break;
            } catch (IOException ioe) {
                closeQuietly(srv);
                serverSocket = null;
                if (running) {
                    appendLog(this, "Reintentando listener MIP: " + ioe.getMessage());
                    try { Thread.sleep(1500L); } catch (InterruptedException ignored) { break; }
                }
            }
        }
        running = false;
        connectedDevice = null;
        statusText = "Detenido";
        broadcastState(this);
        stopForeground(true);
        stopSelf();
    }

    private void handleClientSocket(BluetoothSocket sock) {
        activeSocket = sock;
        String devLabel = "Nissan/Infiniti IT5";
        try {
            BluetoothDevice dev = sock.getRemoteDevice();
            if (dev != null) {
                String name = dev.getName();
                String addr = dev.getAddress();
                devLabel = (name != null && !name.isEmpty()) ? (name + " (" + addr + ")") : addr;
            }
        } catch (SecurityException ignored) {}

        connectedDevice = devLabel;
        headUnitInfo = null;
        statusText = "Conectado: " + devLabel;
        appendLog(this, "Head unit conectado: " + devLabel);
        updateNotification("Conectado a " + devLabel);
        broadcastState(this);

        ScheduledFuture<?> tickTask = null;
        try {
            InputStream in = sock.getInputStream();
            OutputStream out = sock.getOutputStream();

            final SlipTcpStack stack = new SlipTcpStack(
                    out,
                    new SlipTcpStack.HttpHandler() {
                        @Override
                        public SlipTcpStack.HttpResponse handle(int dstPort, String method, String path, String body) {
                            return handleStoreHttp(dstPort, method, path, body);
                        }
                    },
                    new SlipTcpStack.LogSink() {
                        @Override
                        public void onLog(String msg) {
                            appendLog(MipBridgeService.this, msg);
                        }

                        @Override
                        public void onHeadUnitInfo(String jsonBody) {
                            headUnitInfo = jsonBody;
                            appendLog(MipBridgeService.this, "HeadUnitInfo: " + truncate(jsonBody, 140));
                        }
                    }
            );
            activeStack = stack;

            ScheduledExecutorService exec = tickExecutor;
            if (exec != null && !exec.isShutdown()) {
                tickTask = exec.scheduleAtFixedRate(new Runnable() {
                    private long lastRx = -1;
                    private long lastTx = -1;

                    @Override
                    public void run() {
                        try {
                            stack.onTick();
                            rxFrames = stack.rxFramesCount;
                            txFrames = stack.txFramesCount;
                            if (rxFrames != lastRx || txFrames != lastTx) {
                                lastRx = rxFrames;
                                lastTx = txFrames;
                                broadcastState(MipBridgeService.this);
                            }
                        } catch (Exception ignored) {}
                    }
                }, 250L, 250L, TimeUnit.MILLISECONDS);
            }

            byte[] buf = new byte[2048];
            int n;
            while (running && (n = in.read(buf)) > 0) {
                stack.feedBytes(buf, n);
                rxFrames = stack.rxFramesCount;
                txFrames = stack.txFramesCount;
            }
        } catch (IOException e) {
            if (running) {
                appendLog(this, "Enlace MIP cerrado: " + e.getMessage());
            }
        } finally {
            if (tickTask != null) tickTask.cancel(false);
            if (activeStack != null) {
                activeStack.closeAll();
                activeStack = null;
            }
            closeQuietly(sock);
            activeSocket = null;
            connectedDevice = null;
            if (running) {
                statusText = "Esperando head unit (MIP)...";
                appendLog(this, "Head unit desconectado; volviendo a escuchar MIP");
            }
            broadcastState(this);
        }
    }

    private SlipTcpStack.HttpResponse handleStoreHttp(int dstPort, String method, String rawPath, String body) {
        if (dstPort != 8088) {
            return SlipTcpStack.HttpResponse.notFound("Puerto no soportado: " + dstPort);
        }
        String path = rawPath != null ? rawPath : "/";
        String query = "";
        int q = path.indexOf('?');
        if (q >= 0) {
            query = path.substring(q + 1);
            path = path.substring(0, q);
        }

        if (!"/api/media".equals(path) && !"/api/media/art".equals(path)) {
            appendLog(this, "API :8088 " + method + " " + path);
        }
        CatalogManager cm = CatalogManager.getInstance(this);

        if ("/api/ping".equals(path)) {
            String json = "{\"status\":\"ok\",\"companion\":\"" + CatalogManager.COMPANION_NAME
                    + "\",\"version\":\"" + CatalogManager.COMPANION_VERSION
                    + "\",\"apps\":" + cm.getAppCount()
                    + ",\"weather\":true"
                    + ",\"media\":true"
                    + ",\"mediaPermission\":" + MediaBridge.hasNotificationAccess(this) + "}";
            return SlipTcpStack.HttpResponse.json(200, json);
        }

        if ("/api/media".equals(path)) {
            return SlipTcpStack.HttpResponse.json(200, MediaBridge.getStateJson(this));
        }

        if ("/api/media/art".equals(path)) {
            byte[] art = MediaBridge.getArtBytes();
            if (art == null || art.length == 0) {
                return SlipTcpStack.HttpResponse.notFound("No album art");
            }
            SlipTcpStack.HttpResponse resp = new SlipTcpStack.HttpResponse(
                    200, "OK", "image/jpeg", art);
            String hash = MediaBridge.getArtHash();
            if (hash != null && !hash.isEmpty()) {
                resp.extraHeaders.put("X-Art-Hash", hash);
            }
            return resp;
        }

        if ("/api/media/cmd".equals(path)) {
            java.util.Map<String, String> params = parseQueryParams(query);
            String action = params.get("action");
            long posMs = parseLongParam(params.get("pos"), 0L);
            if (params.containsKey("delta")) {
                posMs = parseLongParam(params.get("delta"), 0L);
            }
            if ((action == null || action.isEmpty()) && body != null && !body.trim().isEmpty()) {
                String trimmed = body.trim();
                if (trimmed.startsWith("{")) {
                    try {
                        org.json.JSONObject jo = new org.json.JSONObject(trimmed);
                        action = jo.optString("action", "");
                        if (jo.has("delta")) posMs = jo.optLong("delta", 0L);
                        else if (jo.has("pos")) posMs = jo.optLong("pos", 0L);
                    } catch (Exception ignored) {}
                } else {
                    java.util.Map<String, String> fp = parseQueryParams(trimmed);
                    action = fp.get("action");
                    if (fp.containsKey("delta")) posMs = parseLongParam(fp.get("delta"), 0L);
                    else if (fp.containsKey("pos")) posMs = parseLongParam(fp.get("pos"), 0L);
                }
            }
            appendLog(this, "Media CMD: " + (action != null ? action : "(empty)"));
            return SlipTcpStack.HttpResponse.json(200, MediaBridge.executeCommand(this, action, posMs));
        }

        if ("/api/weather".equals(path)) {
            java.util.Map<String, String> params = parseQueryParams(query);
            Double lat = parseDoubleParam(params.get("lat"));
            Double lon = parseDoubleParam(params.get("lon"));
            if (lat == null || lon == null || Math.abs(lat) > 90.0 || Math.abs(lon) > 180.0) {
                return SlipTcpStack.HttpResponse.json(400, "{\"ok\":false,\"error\":\"lat/lon required\"}");
            }
            String units = params.get("units");
            if (units == null || units.isEmpty()) units = "metric";
            Double aheadLat = parseDoubleParam(params.get("ahead_lat"));
            Double aheadLon = parseDoubleParam(params.get("ahead_lon"));
            appendLog(this, String.format(Locale.US, "Clima %.4f,%.4f (%s)", lat, lon, units));
            String weatherJson = WeatherProxy.getWeatherJson(lat, lon, units, aheadLat, aheadLon);
            return SlipTcpStack.HttpResponse.json(200, weatherJson);
        }

        if ("/api/catalog".equals(path)) {
            return SlipTcpStack.HttpResponse.json(200, cm.buildCatalogJson());
        }

        if (path.startsWith("/api/download/")) {
            String rawId = path.substring("/api/download/".length());
            String id = rawId;
            try {
                id = URLDecoder.decode(rawId, "UTF-8");
            } catch (Exception ignored) {}

            CatalogManager.ResolvedApk resolved = cm.resolveDownloadFile(id);
            if (resolved == null || !resolved.file.isFile()) {
                appendLog(this, "404 APK no disponible: " + id);
                return SlipTcpStack.HttpResponse.notFound("APK no disponible en caché: " + id);
            }
            appendLog(this, "Sirviendo APK " + id + " (" + CatalogManager.formatSize(resolved.file.length()) + ")");
            SlipTcpStack.HttpResponse resp = new SlipTcpStack.HttpResponse(
                    200, "OK", "application/vnd.android.package-archive", resolved.file);
            if (!resolved.sha256.isEmpty()) {
                resp.extraHeaders.put("X-APK-SHA256", resolved.sha256);
            }
            resp.extraHeaders.put("Content-Disposition", "attachment; filename=\"" + resolved.fileName + "\"");
            return resp;
        }

        return SlipTcpStack.HttpResponse.notFound("Endpoint desconocido: " + path);
    }

    private static java.util.Map<String, String> parseQueryParams(String query) {
        java.util.Map<String, String> map = new java.util.HashMap<String, String>();
        if (query == null || query.isEmpty()) return map;
        String[] pairs = query.split("&");
        for (String pair : pairs) {
            if (pair == null || pair.isEmpty()) continue;
            int eq = pair.indexOf('=');
            try {
                if (eq >= 0) {
                    String k = URLDecoder.decode(pair.substring(0, eq), "UTF-8");
                    String v = URLDecoder.decode(pair.substring(eq + 1), "UTF-8");
                    map.put(k, v);
                } else {
                    map.put(URLDecoder.decode(pair, "UTF-8"), "");
                }
            } catch (Exception ignored) {}
        }
        return map;
    }

    private static long parseLongParam(String raw, long fallback) {
        if (raw == null || raw.trim().isEmpty()) return fallback;
        try {
            return Long.parseLong(raw.trim());
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    private static Double parseDoubleParam(String raw) {
        if (raw == null || raw.trim().isEmpty()) return null;
        try {
            double v = Double.parseDouble(raw.trim());
            if (Double.isNaN(v) || Double.isInfinite(v)) return null;
            return v;
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    @SuppressWarnings("deprecation")
    private BluetoothAdapter getBluetoothAdapter() {
        BluetoothManager bm = (BluetoothManager) getSystemService(Context.BLUETOOTH_SERVICE);
        if (bm != null && bm.getAdapter() != null) {
            return bm.getAdapter();
        }
        return BluetoothAdapter.getDefaultAdapter();
    }

    private void ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null && nm.getNotificationChannel(CHANNEL_ID) == null) {
                NotificationChannel ch = new NotificationChannel(
                        CHANNEL_ID, "OpenIT5 MIP Bridge", NotificationManager.IMPORTANCE_LOW);
                ch.setDescription("Mantiene activo el servidor Bluetooth Classic MIP/SLIP para el head unit.");
                nm.createNotificationChannel(ch);
            }
        }
    }

    private Notification buildNotification(String text) {
        Intent openIntent = new Intent(this, MainActivity.class);
        openIntent.setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        int piFlags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) {
            piFlags |= PendingIntent.FLAG_IMMUTABLE;
        }
        PendingIntent pi = PendingIntent.getActivity(this, 0, openIntent, piFlags);

        Notification.Builder b = (Build.VERSION.SDK_INT >= 26)
                ? new Notification.Builder(this, CHANNEL_ID)
                : new Notification.Builder(this);
        b.setSmallIcon(android.R.drawable.stat_sys_data_bluetooth);
        b.setContentTitle("OpenIT5 Companion");
        b.setContentText(text);
        b.setOngoing(true);
        b.setContentIntent(pi);
        return b.build();
    }

    private void updateNotification(String text) {
        NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) {
            nm.notify(NOTIF_ID, buildNotification(text));
        }
    }

    private static void closeQuietly(BluetoothServerSocket s) {
        if (s != null) {
            try { s.close(); } catch (Exception ignored) {}
        }
    }

    private static void closeQuietly(BluetoothSocket s) {
        if (s != null) {
            try { s.close(); } catch (Exception ignored) {}
        }
    }

    private static String truncate(String s, int max) {
        if (s == null) return "";
        return s.length() <= max ? s : (s.substring(0, max) + "...");
    }
}
