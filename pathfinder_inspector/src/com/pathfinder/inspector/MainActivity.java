package com.pathfinder.inspector;

import android.app.Activity;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.util.DisplayMetrics;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.NetworkInterface;
import java.net.Socket;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Pathfinder Inspector (Android 2.3.7 / API 10, puro Java sin libs nativas).
 *
 * Recolecta arquitectura de CPU, propiedades del sistema, interfaces de red,
 * puertos TCP en escucha, módulos de kernel (drivers USB-Ethernet/WiFi),
 * dispositivos USB, paquetes instalados, sensores CAN-bus Ygomi en vivo
 * y exporta un reporte completo a la memoria USB FAT32 montada.
 */
public class MainActivity extends Activity implements SensorEventListener {

    private static final int TAB_SYSTEM  = 0;
    private static final int TAB_NETWORK = 1;
    private static final int TAB_SENSORS = 2;
    private static final int TAB_APPS    = 3;

    private static final String BRIDGE_HOST = "192.168.0.3";
    private static final int    BRIDGE_PORT = 9009;

    private int currentTab = TAB_SYSTEM;
    private TextView statusBanner;
    private TextView outputView;
    private ScrollView scrollView;
    private Button[] tabButtons;
    private Button btnShell;

    private volatile boolean shellRunning = false;
    private volatile Socket  shellSocket  = null;
    private volatile Process shellProcess = null;

    private SensorManager sensorManager;
    private List<Sensor> allSensors = new ArrayList<Sensor>();
    private final Map<Integer, float[]> sensorValues = new HashMap<Integer, float[]>();
    private final Map<Integer, Integer> sensorCounts = new HashMap<Integer, Integer>();

    private final Handler handler = new Handler();
    private final Runnable refreshSensorsRunnable = new Runnable() {
        public void run() {
            if (currentTab == TAB_SENSORS) {
                outputView.setText(buildSensorsReport());
            }
            handler.postDelayed(this, 1000);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        sensorManager = (SensorManager) getSystemService(SENSOR_SERVICE);
        if (sensorManager != null) {
            List<Sensor> list = sensorManager.getSensorList(Sensor.TYPE_ALL);
            if (list != null) {
                allSensors = new ArrayList<Sensor>(list);
                Collections.sort(allSensors, new Comparator<Sensor>() {
                    public int compare(Sensor a, Sensor b) {
                        return a.getType() - b.getType();
                    }
                });
            }
        }

        buildUi();
        selectTab(TAB_SYSTEM);
    }

    @Override
    protected void onResume() {
        super.onResume();
        registerAllSensors();
        handler.removeCallbacks(refreshSensorsRunnable);
        handler.postDelayed(refreshSensorsRunnable, 800);
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(refreshSensorsRunnable);
        if (sensorManager != null) {
            sensorManager.unregisterListener(this);
        }
    }

    private void registerAllSensors() {
        if (sensorManager == null) return;
        sensorManager.unregisterListener(this);
        for (int i = 0; i < allSensors.size(); i++) {
            try {
                sensorManager.registerListener(this, allSensors.get(i), SensorManager.SENSOR_DELAY_UI);
            } catch (Throwable ignored) {
            }
        }
    }

    public void onSensorChanged(SensorEvent event) {
        if (event == null || event.sensor == null || event.values == null) return;
        int type = event.sensor.getType();
        float[] copy = new float[event.values.length];
        System.arraycopy(event.values, 0, copy, 0, event.values.length);
        synchronized (sensorValues) {
            sensorValues.put(Integer.valueOf(type), copy);
            Integer c = sensorCounts.get(Integer.valueOf(type));
            sensorCounts.put(Integer.valueOf(type), Integer.valueOf(c == null ? 1 : c.intValue() + 1));
        }
    }

    public void onAccuracyChanged(Sensor sensor, int accuracy) {
        // Sin acción
    }

    // -----------------------------------------------------------------------
    // Interfaz gráfica de alto contraste para pantalla táctil automotriz
    // -----------------------------------------------------------------------
    private void buildUi() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.rgb(12, 16, 24));
        root.setPadding(8, 8, 8, 8);

        // Barra superior de pestañas + botones de acción
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);

        tabButtons = new Button[4];
        tabButtons[TAB_SYSTEM]  = makeBtn("SISTEMA",  Color.rgb(36, 72, 128), new View.OnClickListener() { public void onClick(View v) { selectTab(TAB_SYSTEM); } });
        tabButtons[TAB_NETWORK] = makeBtn("RED/USB",  Color.rgb(36, 72, 128), new View.OnClickListener() { public void onClick(View v) { selectTab(TAB_NETWORK); } });
        tabButtons[TAB_SENSORS] = makeBtn("SENSORES", Color.rgb(36, 72, 128), new View.OnClickListener() { public void onClick(View v) { selectTab(TAB_SENSORS); } });
        tabButtons[TAB_APPS]    = makeBtn("APPS/BIN", Color.rgb(36, 72, 128), new View.OnClickListener() { public void onClick(View v) { selectTab(TAB_APPS); } });

        Button btnSendPc = makeBtn("ENVIAR PC", Color.rgb(30, 140, 70), new View.OnClickListener() {
            public void onClick(View v) { sendFullReportToPc(); }
        });
        btnShell = makeBtn("CONSOLA PC", Color.rgb(180, 60, 40), new View.OnClickListener() {
            public void onClick(View v) { toggleRemoteShell(); }
        });
        Button btnExport = makeBtn("USB", Color.rgb(70, 90, 110), new View.OnClickListener() {
            public void onClick(View v) { exportFullReportToUsb(); }
        });

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f);
        lp.setMargins(2, 0, 2, 4);
        for (int i = 0; i < tabButtons.length; i++) {
            bar.addView(tabButtons[i], lp);
        }
        bar.addView(btnSendPc, lp);
        bar.addView(btnShell, lp);
        bar.addView(btnExport, lp);
        root.addView(bar);

        // Banner de estado compacto
        statusBanner = new TextView(this);
        statusBanner.setTextColor(Color.rgb(140, 210, 255));
        statusBanner.setBackgroundColor(Color.rgb(22, 28, 40));
        statusBanner.setPadding(10, 6, 10, 6);
        statusBanner.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        statusBanner.setTypeface(Typeface.MONOSPACE);
        statusBanner.setText("Pathfinder Inspector v1.1 | ABI=" + Build.CPU_ABI + " | Sensores=" + allSensors.size());
        root.addView(statusBanner);

        // Área desplazable de salida monoespaciada
        scrollView = new ScrollView(this);
        scrollView.setBackgroundColor(Color.rgb(6, 8, 12));
        outputView = new TextView(this);
        outputView.setTextColor(Color.rgb(230, 238, 245));
        outputView.setTypeface(Typeface.MONOSPACE);
        outputView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        outputView.setPadding(10, 8, 10, 20);
        scrollView.addView(outputView);

        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1.0f);
        slp.setMargins(0, 6, 0, 0);
        root.addView(scrollView, slp);

        setContentView(root);
    }

    private Button makeBtn(String label, int bgColor, View.OnClickListener listener) {
        Button b = new Button(this);
        b.setText(label);
        b.setTextColor(Color.WHITE);
        b.setBackgroundColor(bgColor);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        b.setPadding(6, 10, 6, 10);
        b.setOnClickListener(listener);
        return b;
    }

    private void selectTab(int tab) {
        currentTab = tab;
        for (int i = 0; i < tabButtons.length; i++) {
            tabButtons[i].setBackgroundColor(i == tab ? Color.rgb(10, 132, 255) : Color.rgb(38, 48, 66));
        }
        String text;
        if (tab == TAB_SYSTEM) {
            text = buildSystemReport();
        } else if (tab == TAB_NETWORK) {
            text = buildNetworkUsbReport();
        } else if (tab == TAB_SENSORS) {
            text = buildSensorsReport();
        } else {
            text = buildAppsBinReport();
        }
        outputView.setText(text);
        scrollView.scrollTo(0, 0);
    }

    // -----------------------------------------------------------------------
    // Recolección de datos del sistema
    // -----------------------------------------------------------------------
    private String buildSystemReport() {
        StringBuilder sb = new StringBuilder(4096);
        DisplayMetrics dm = getResources().getDisplayMetrics();

        sb.append("=== 1. ARQUITECTURA Y DISPOSITIVO ===\n");
        sb.append("CPU_ABI:      ").append(Build.CPU_ABI).append(" / ").append(Build.CPU_ABI2).append("\n");
        sb.append("os.arch:      ").append(System.getProperty("os.arch")).append("\n");
        sb.append("Android:      ").append(Build.VERSION.RELEASE).append(" (API ").append(Build.VERSION.SDK_INT).append(")\n");
        sb.append("Model/Mfg:    ").append(Build.MANUFACTURER).append(" / ").append(Build.MODEL).append("\n");
        sb.append("Device/Prod:  ").append(Build.DEVICE).append(" / ").append(Build.PRODUCT).append(" / ").append(Build.BOARD).append("\n");
        sb.append("Hardware:     ").append(Build.HARDWARE).append("\n");
        sb.append("Fingerprint:  ").append(Build.FINGERPRINT).append("\n");
        sb.append("Pantalla:     ").append(dm.widthPixels).append("x").append(dm.heightPixels)
          .append(" (dpi=").append(dm.densityDpi).append(", density=").append(dm.density).append(")\n");

        sb.append("\n=== 2. IDENTIDAD, KERNEL Y PRIVILEGIOS ===\n");
        sb.append("$ id -> ").append(runCmd("id")).append("\n");
        sb.append("$ uname -a -> ").append(runCmd("uname -a")).append("\n");
        sb.append("su paths: ")
          .append(" /system/bin/su=").append(new File("/system/bin/su").exists())
          .append(" /system/xbin/su=").append(new File("/system/xbin/su").exists())
          .append(" /sbin/su=").append(new File("/sbin/su").exists())
          .append(" busybox=").append(new File("/system/xbin/busybox").exists() || new File("/system/bin/busybox").exists())
          .append("\n");

        sb.append("\n=== 3. /proc/cpuinfo (resumen) ===\n");
        sb.append(readFileHead("/proc/cpuinfo", 28)).append("\n");

        sb.append("\n=== 4. /proc/meminfo (resumen) ===\n");
        sb.append(readFileHead("/proc/meminfo", 8)).append("\n");

        sb.append("\n=== 5. PROPIEDADES CLAVE (getprop) ===\n");
        String allProps = runCmd("getprop");
        String[] lines = allProps.split("\n");
        int shown = 0;
        for (int i = 0; i < lines.length; i++) {
            String l = lines[i];
            String low = l.toLowerCase(Locale.US);
            if (low.contains("adb") || low.contains("debug") || low.contains("usb") ||
                low.contains("net.") || low.contains("dhcp") || low.contains("wifi") ||
                low.contains("eth") || low.contains("ssh") || low.contains("telnet") ||
                low.contains("ro.build") || low.contains("ro.product") || low.contains("init.svc") ||
                low.contains("ygomi") || low.contains("denso") || low.contains("clarion") ||
                low.contains("ivi")) {
                sb.append(l).append("\n");
                shown++;
            }
        }
        if (shown == 0) {
            sb.append(allProps).append("\n");
        }
        return sb.toString();
    }

    private String buildNetworkUsbReport() {
        StringBuilder sb = new StringBuilder(4096);

        sb.append("=== 1. INTERFACES DE RED (Java NetworkInterface) ===\n");
        try {
            Enumeration<NetworkInterface> nis = NetworkInterface.getNetworkInterfaces();
            while (nis != null && nis.hasMoreElements()) {
                NetworkInterface ni = nis.nextElement();
                sb.append("  ").append(ni.getName()).append(" (up=").append(ni.isUp())
                  .append(" loop=").append(ni.isLoopback()).append("):");
                Enumeration<InetAddress> addrs = ni.getInetAddresses();
                boolean any = false;
                while (addrs != null && addrs.hasMoreElements()) {
                    sb.append(" ").append(addrs.nextElement().getHostAddress());
                    any = true;
                }
                if (!any) sb.append(" <sin IP>");
                sb.append("\n");
            }
        } catch (Throwable t) {
            sb.append("  Error: ").append(t.toString()).append("\n");
        }

        sb.append("\n=== 2. /proc/net/dev y /proc/net/route ===\n");
        sb.append(readFileHead("/proc/net/dev", 30)).append("\n");
        sb.append("--- route ---\n");
        sb.append(readFileHead("/proc/net/route", 20)).append("\n");

        sb.append("\n=== 3. PUERTOS TCP EN ESCUCHA/ACTIVOS (/proc/net/tcp) ===\n");
        sb.append(decodeProcNetTcp("/proc/net/tcp")).append("\n");

        sb.append("\n=== 4. COMANDOS netcfg / ifconfig / ip addr ===\n");
        String netcfg = runCmd("netcfg");
        if (netcfg.length() > 0 && !netcfg.contains("not found")) {
            sb.append("$ netcfg:\n").append(netcfg).append("\n");
        }
        String ifc = runCmd("ifconfig -a");
        if (ifc.length() > 0 && !ifc.contains("not found")) {
            sb.append("$ ifconfig -a:\n").append(ifc).append("\n");
        }

        sb.append("\n=== 5. DRIVERS / MÓDULOS KERNEL (/proc/modules + /sys/bus/usb/drivers) ===\n");
        sb.append(readFileHead("/proc/modules", 60)).append("\n");
        sb.append("--- /sys/bus/usb/drivers ---\n");
        sb.append(listDirNames("/sys/bus/usb/drivers")).append("\n");
        sb.append("--- /sys/class/net ---\n");
        sb.append(listDirNames("/sys/class/net")).append("\n");

        sb.append("\n=== 6. DISPOSITIVOS USB (/sys/bus/usb/devices) ===\n");
        sb.append(inspectUsbDevices()).append("\n");

        sb.append("\n=== 7. PUNTOS DE MONTAJE (/proc/mounts) ===\n");
        sb.append(readFileHead("/proc/mounts", 40)).append("\n");

        sb.append("\n=== 8. PUERTOS SERIE (/dev/tty*) ===\n");
        sb.append(listMatchingDev("tty")).append("\n");

        return sb.toString();
    }

    private String buildSensorsReport() {
        StringBuilder sb = new StringBuilder(4096);
        sb.append("=== SENSORES DETECTADOS (total=").append(allSensors.size()).append(") ===\n");
        sb.append("Tipo | Eventos | Valores en vivo | Nombre [Vendor]\n");
        sb.append("--------------------------------------------------------------------\n");

        synchronized (sensorValues) {
            for (int i = 0; i < allSensors.size(); i++) {
                Sensor s = allSensors.get(i);
                int t = s.getType();
                float[] vals = sensorValues.get(Integer.valueOf(t));
                Integer cnt = sensorCounts.get(Integer.valueOf(t));
                sb.append(String.format(Locale.US, "%4d | %7d | ", t, cnt == null ? 0 : cnt.intValue()));
                if (vals == null) {
                    sb.append("<sin evento aún>");
                } else {
                    int n = Math.min(vals.length, 4);
                    for (int j = 0; j < n; j++) {
                        if (j > 0) sb.append(", ");
                        sb.append(String.format(Locale.US, "%.3f", vals[j]));
                    }
                }
                sb.append(" | ").append(s.getName()).append(" [").append(s.getVendor()).append("]\n");
            }
        }
        return sb.toString();
    }

    private String buildAppsBinReport() {
        StringBuilder sb = new StringBuilder(4096);

        sb.append("=== 1. BINARIOS ÚTILES EN /system/bin y /system/xbin ===\n");
        sb.append("/system/bin:  ").append(listDirNames("/system/bin")).append("\n\n");
        sb.append("/system/xbin: ").append(listDirNames("/system/xbin")).append("\n\n");

        sb.append("=== 2. PROCESOS ACTIVOS (ps) ===\n");
        sb.append(runCmd("ps")).append("\n");

        sb.append("\n=== 3. PAQUETES INSTALADOS ===\n");
        try {
            PackageManager pm = getPackageManager();
            List<PackageInfo> pkgs = pm.getInstalledPackages(0);
            Collections.sort(pkgs, new Comparator<PackageInfo>() {
                public int compare(PackageInfo a, PackageInfo b) {
                    return a.packageName.compareTo(b.packageName);
                }
            });
            for (int i = 0; i < pkgs.size(); i++) {
                PackageInfo pi = pkgs.get(i);
                sb.append("  ").append(pi.packageName)
                  .append(" (v").append(pi.versionName).append(" / ").append(pi.versionCode).append(")\n");
            }
        } catch (Throwable t) {
            sb.append("  Error: ").append(t.toString()).append("\n");
        }
        return sb.toString();
    }

    // -----------------------------------------------------------------------
    // Prueba de conectividad desde dentro del contenedor Android 2.3.7
    // -----------------------------------------------------------------------
    private void runNetworkProbeAsync() {
        statusBanner.setText("Probando conectividad TCP desde Android 2.3.7...");
        new Thread(new Runnable() {
            public void run() {
                final StringBuilder sb = new StringBuilder();
                sb.append("=== PRUEBA DE CONECTIVIDAD TCP DESDE ANDROID 2.3.7 ===\n");
                sb.append("Permite saber si el contenedor Android comparte red con SLIP/localhost:\n\n");

                String[][] targets = new String[][]{
                    {"127.0.0.1",   "5555", "ADB local (5555)"},
                    {"127.0.0.1",   "6060", "Proxy interno HU (6060)"},
                    {"127.0.0.1",   "22",   "SSH local (22)"},
                    {"127.0.0.1",   "23",   "Telnet local (23)"},
                    {"192.168.0.2", "6060", "IP SLIP HU (6060)"},
                    {"192.168.0.3", "8080", "ESP32 SLIP HAP (8080)"},
                    {"192.168.0.3", "1080", "ESP32 SLIP SOCKS5 (1080)"},
                    {"192.168.0.1", "80",   "Gateway 192.168.0.1 (80)"}
                };

                for (int i = 0; i < targets.length; i++) {
                    String host = targets[i][0];
                    int port = Integer.parseInt(targets[i][1]);
                    String desc = targets[i][2];
                    String res = probeTcp(host, port, 1200);
                    sb.append(String.format(Locale.US, "  %-28s (%s:%d) -> %s\n", desc, host, port, res));
                }

                handler.post(new Runnable() {
                    public void run() {
                        statusBanner.setText("Prueba TCP terminada");
                        outputView.setText(sb.toString());
                        scrollView.scrollTo(0, 0);
                    }
                });
            }
        }).start();
    }

    private String probeTcp(String host, int port, int timeoutMs) {
        Socket s = null;
        try {
            s = new Socket();
            s.connect(new InetSocketAddress(host, port), timeoutMs);
            return "CONECTADO (OK!)";
        } catch (Throwable t) {
            return "FALLO: " + t.getClass().getSimpleName() + " (" + t.getMessage() + ")";
        } finally {
            if (s != null) {
                try { s.close(); } catch (Throwable ignored) {}
            }
        }
    }

    // -----------------------------------------------------------------------
    // Envío del reporte completo al PC vía puente ESP32 SLIP (192.168.0.3:9009)
    // -----------------------------------------------------------------------
    private String buildFullReportText() {
        String ts = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(new Date());
        StringBuilder full = new StringBuilder(32768);
        full.append("====================================================================\n");
        full.append("  PATHFINDER INSPECTOR v1.1 — REPORTE COMPLETO (").append(ts).append(")\n");
        full.append("====================================================================\n\n");
        full.append(buildSystemReport()).append("\n\n");
        full.append(buildNetworkUsbReport()).append("\n\n");
        full.append(buildSensorsReport()).append("\n\n");
        full.append(buildAppsBinReport()).append("\n\n");
        full.append("=== GETPROP COMPLETO ===\n").append(runCmd("getprop")).append("\n");
        return full.toString();
    }

    private void sendFullReportToPc() {
        statusBanner.setText("Enviando reporte completo a ESP32 (192.168.0.3:9009) -> PC...");
        new Thread(new Runnable() {
            public void run() {
                Socket sock = null;
                try {
                    String report = buildFullReportText();
                    String framed = "<<<PF_REPORT_BEGIN>>>\n" + report + "\n<<<PF_REPORT_END>>>\n";
                    byte[] data = framed.getBytes("UTF-8");

                    sock = new Socket();
                    sock.connect(new InetSocketAddress(BRIDGE_HOST, BRIDGE_PORT), 4000);
                    sock.getOutputStream().write(data);
                    sock.getOutputStream().flush();
                    Thread.sleep(600);

                    final int nbytes = data.length;
                    handler.post(new Runnable() {
                        public void run() {
                            statusBanner.setText("REPORTE ENVIADO A PC OK (" + nbytes + " B vía ESP32:9009)");
                            outputView.setText("Reporte completo enviado correctamente (" + nbytes + " bytes).\n\n" +
                                    "Revisa `pathfinder_inspector_report.txt` en tu PC (hu_console.py).\n");
                            scrollView.scrollTo(0, 0);
                        }
                    });
                } catch (final Throwable t) {
                    handler.post(new Runnable() {
                        public void run() {
                            statusBanner.setText("Error enviando a PC: " + t.getMessage());
                            outputView.setText("No se pudo conectar a " + BRIDGE_HOST + ":" + BRIDGE_PORT + "\n" +
                                    "Error: " + t.toString() + "\n\n" +
                                    "Verifica que el ESP32 v2.3.0-idf esté conectado por BT MIP y hu_console.py corriendo en tu PC.");
                        }
                    });
                } finally {
                    if (sock != null) {
                        try { sock.close(); } catch (Throwable ignored) {}
                    }
                }
            }
        }).start();
    }

    // -----------------------------------------------------------------------
    // Consola interactiva remota (/system/bin/sh) vía puente ESP32 (192.168.0.3:9009)
    // -----------------------------------------------------------------------
    private void stopRemoteShell() {
        shellRunning = false;
        if (shellSocket != null) {
            try { shellSocket.close(); } catch (Throwable ignored) {}
            shellSocket = null;
        }
        if (shellProcess != null) {
            try { shellProcess.destroy(); } catch (Throwable ignored) {}
            shellProcess = null;
        }
        handler.post(new Runnable() {
            public void run() {
                if (btnShell != null) {
                    btnShell.setText("CONSOLA PC");
                    btnShell.setBackgroundColor(Color.rgb(180, 60, 40));
                }
            }
        });
    }

    private void toggleRemoteShell() {
        if (shellRunning) {
            stopRemoteShell();
            statusBanner.setText("Consola remota cerrada");
            return;
        }
        shellRunning = true;
        btnShell.setText("CERRAR SH");
        btnShell.setBackgroundColor(Color.rgb(220, 120, 10));
        statusBanner.setText("Abriendo consola /system/bin/sh hacia 192.168.0.3:9009...");

        new Thread(new Runnable() {
            public void run() {
                try {
                    Socket sock = new Socket();
                    sock.connect(new InetSocketAddress(BRIDGE_HOST, BRIDGE_PORT), 4000);
                    shellSocket = sock;

                    ProcessBuilder pb = new ProcessBuilder("/system/bin/sh");
                    pb.redirectErrorStream(true);
                    final Process proc = pb.start();
                    shellProcess = proc;

                    final java.io.InputStream sockIn  = sock.getInputStream();
                    final java.io.OutputStream sockOut = sock.getOutputStream();
                    final java.io.InputStream procOut  = proc.getInputStream();
                    final java.io.OutputStream procIn  = proc.getOutputStream();

                    String banner = "<<<PF_SHELL_READY>>>\n" +
                            "=== Pathfinder Android " + Build.VERSION.RELEASE + " (" + Build.CPU_ABI + ") /system/bin/sh ===\n";
                    sockOut.write(banner.getBytes("UTF-8"));
                    sockOut.flush();

                    handler.post(new Runnable() {
                        public void run() {
                            statusBanner.setText("CONSOLA ACTIVA <-> PC vía ESP32:9009 (escribe en tu PC)");
                            outputView.setText("Consola interactiva /system/bin/sh conectada a tu PC vía ESP32 (192.168.0.3:9009).\n\n" +
                                    "Ya puedes escribir comandos directamente desde tu terminal en Windows.\n" +
                                    "Pulsa 'CERRAR SH' cuando termines.");
                        }
                    });

                    // Hilo 1: stdout/stderr de /system/bin/sh -> PC
                    Thread tOut = new Thread(new Runnable() {
                        public void run() {
                            byte[] buf = new byte[512];
                            try {
                                int r;
                                while (shellRunning && (r = procOut.read(buf)) > 0) {
                                    sockOut.write(buf, 0, r);
                                    sockOut.flush();
                                }
                            } catch (Throwable ignored) {
                            } finally {
                                stopRemoteShell();
                            }
                        }
                    });
                    tOut.start();

                    // Hilo actual: comandos desde PC -> stdin de /system/bin/sh
                    byte[] inBuf = new byte[512];
                    int r;
                    while (shellRunning && (r = sockIn.read(inBuf)) > 0) {
                        procIn.write(inBuf, 0, r);
                        procIn.flush();
                    }
                } catch (final Throwable t) {
                    handler.post(new Runnable() {
                        public void run() {
                            statusBanner.setText("Error consola remota: " + t.getMessage());
                        }
                    });
                } finally {
                    stopRemoteShell();
                }
            }
        }).start();
    }

    // -----------------------------------------------------------------------
    // Exportar reporte completo a la memoria USB FAT32 montada
    // -----------------------------------------------------------------------
    private void exportFullReportToUsb() {
        statusBanner.setText("Generando reporte completo y buscando USB escribible...");
        new Thread(new Runnable() {
            public void run() {
                final byte[] payload = buildFullReportText().getBytes();
                final List<String> candidates = findWritableDirs();
                final List<String> savedPaths = new ArrayList<String>();
                final List<String> errors = new ArrayList<String>();

                for (int i = 0; i < candidates.size(); i++) {
                    File dir = new File(candidates.get(i));
                    File out = new File(dir, "pathfinder_inspector_report.txt");
                    FileOutputStream fos = null;
                    try {
                        fos = new FileOutputStream(out);
                        fos.write(payload);
                        fos.flush();
                        fos.getFD().sync();
                        savedPaths.add(out.getAbsolutePath() + " (" + payload.length + " B)");
                    } catch (Throwable t) {
                        errors.add(dir.getAbsolutePath() + ": " + t.getMessage());
                    } finally {
                        if (fos != null) {
                            try { fos.close(); } catch (Throwable ignored) {}
                        }
                    }
                }

                handler.post(new Runnable() {
                    public void run() {
                        StringBuilder msg = new StringBuilder();
                        msg.append("=== RESULTADO DE EXPORTACIÓN A USB ===\n\n");
                        if (savedPaths.size() > 0) {
                            statusBanner.setText("GUARDADO OK: " + savedPaths.get(0));
                            msg.append("ARCHIVOS GUARDADOS EXITOSAMENTE:\n");
                            for (int i = 0; i < savedPaths.size(); i++) {
                                msg.append("  [OK] ").append(savedPaths.get(i)).append("\n");
                            }
                        } else {
                            statusBanner.setText("NO SE ENCONTRÓ USB ESCRIBIBLE (ver detalles)");
                            msg.append("NO SE PUDO ESCRIBIR EN NINGUNA RUTA CANDIDATA.\n");
                        }
                        msg.append("\nRutas probadas (").append(candidates.size()).append("):\n");
                        for (int i = 0; i < candidates.size(); i++) {
                            msg.append("  - ").append(candidates.get(i)).append("\n");
                        }
                        if (errors.size() > 0) {
                            msg.append("\nErrores:\n");
                            for (int i = 0; i < errors.size(); i++) {
                                msg.append("  ! ").append(errors.get(i)).append("\n");
                            }
                        }
                        msg.append("\nMontajes (/proc/mounts):\n").append(readFileHead("/proc/mounts", 40));
                        outputView.setText(msg.toString());
                        scrollView.scrollTo(0, 0);
                    }
                });
            }
        }).start();
    }

    private List<String> findWritableDirs() {
        List<String> dirs = new ArrayList<String>();
        // 1. Buscar puntos de montaje vfat/msdos/usb en /proc/mounts
        String mounts = readFileHead("/proc/mounts", 100);
        String[] lines = mounts.split("\n");
        for (int i = 0; i < lines.length; i++) {
            String[] parts = lines[i].split("\\s+");
            if (parts.length >= 4) {
                String mp = parts[1];
                String fs = parts[2].toLowerCase(Locale.US);
                String opts = parts[3].toLowerCase(Locale.US);
                boolean isUsbLike = mp.toLowerCase(Locale.US).contains("usb") ||
                                    mp.toLowerCase(Locale.US).contains("udisk") ||
                                    mp.toLowerCase(Locale.US).contains("sdcard") ||
                                    fs.equals("vfat") || fs.equals("msdos") || fs.equals("fuse");
                if (isUsbLike && !opts.startsWith("ro,") && !opts.equals("ro") && !dirs.contains(mp)) {
                    File f = new File(mp);
                    if (f.exists() && f.isDirectory()) {
                        dirs.add(mp);
                    }
                }
            }
        }
        // 2. Rutas típicas de USB en head units Ygomi / Android 2.3
        String[] fixed = new String[]{
            "/mnt/usb", "/mnt/usb1", "/mnt/usb2", "/mnt/usb_storage",
            "/mnt/udisk", "/mnt/udisk1", "/mnt/media_rw/usb", "/mnt/sdcard",
            Environment.getExternalStorageDirectory().getAbsolutePath()
        };
        for (int i = 0; i < fixed.length; i++) {
            File f = new File(fixed[i]);
            if (f.exists() && f.isDirectory() && !dirs.contains(fixed[i])) {
                dirs.add(fixed[i]);
            }
        }
        return dirs;
    }

    // -----------------------------------------------------------------------
    // Utilidades de lectura de /proc, /sys y ejecución de comandos
    // -----------------------------------------------------------------------
    private String runCmd(String cmd) {
        Process p = null;
        try {
            p = Runtime.getRuntime().exec(new String[]{"/system/bin/sh", "-c", cmd});
            BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()));
            BufferedReader er = new BufferedReader(new InputStreamReader(p.getErrorStream()));
            StringBuilder sb = new StringBuilder();
            String line;
            int count = 0;
            while ((line = br.readLine()) != null && count < 400) {
                sb.append(line).append("\n");
                count++;
            }
            while ((line = er.readLine()) != null && count < 420) {
                sb.append("[err] ").append(line).append("\n");
                count++;
            }
            p.waitFor();
            return sb.toString().trim();
        } catch (Throwable t) {
            return "[error exec: " + t.getMessage() + "]";
        } finally {
            if (p != null) {
                try { p.destroy(); } catch (Throwable ignored) {}
            }
        }
    }

    private String readFileHead(String path, int maxLines) {
        BufferedReader br = null;
        try {
            br = new BufferedReader(new InputStreamReader(new FileInputStream(path)));
            StringBuilder sb = new StringBuilder();
            String line;
            int n = 0;
            while ((line = br.readLine()) != null && n < maxLines) {
                sb.append(line).append("\n");
                n++;
            }
            return sb.toString().trim();
        } catch (Throwable t) {
            return "[no legible: " + t.getMessage() + "]";
        } finally {
            if (br != null) {
                try { br.close(); } catch (Throwable ignored) {}
            }
        }
    }

    private String listDirNames(String path) {
        File dir = new File(path);
        String[] names = dir.list();
        if (names == null) return "[no accesible]";
        Arrays.sort(names);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < names.length; i++) {
            if (i > 0) sb.append(", ");
            sb.append(names[i]);
        }
        return sb.toString();
    }

    private String listMatchingDev(String prefix) {
        File dir = new File("/dev");
        String[] names = dir.list();
        if (names == null) return "[no accesible]";
        Arrays.sort(names);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < names.length; i++) {
            if (names[i].startsWith(prefix)) {
                if (sb.length() > 0) sb.append(", ");
                sb.append(names[i]);
            }
        }
        return sb.length() == 0 ? "[ninguno]" : sb.toString();
    }

    private String inspectUsbDevices() {
        File base = new File("/sys/bus/usb/devices");
        File[] list = base.listFiles();
        if (list == null) return "[no accesible]";
        Arrays.sort(list);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < list.length; i++) {
            File d = list[i];
            File vid = new File(d, "idVendor");
            File pid = new File(d, "idProduct");
            if (vid.exists() && pid.exists()) {
                String v = readFileHead(vid.getAbsolutePath(), 1);
                String p = readFileHead(pid.getAbsolutePath(), 1);
                String prod = readFileHead(new File(d, "product").getAbsolutePath(), 1);
                String mfg = readFileHead(new File(d, "manufacturer").getAbsolutePath(), 1);
                sb.append("  ").append(d.getName()).append(": ").append(v).append(":").append(p)
                  .append(" | ").append(mfg).append(" / ").append(prod).append("\n");
            }
        }
        return sb.length() == 0 ? "[sin dispositivos USB visibles]" : sb.toString().trim();
    }

    private String decodeProcNetTcp(String path) {
        String raw = readFileHead(path, 80);
        if (raw.startsWith("[")) return raw;
        StringBuilder sb = new StringBuilder();
        String[] lines = raw.split("\n");
        for (int i = 1; i < lines.length; i++) {
            String[] cols = lines[i].trim().split("\\s+");
            if (cols.length < 4) continue;
            String local = decodeHexEndpoint(cols[1]);
            String rem   = decodeHexEndpoint(cols[2]);
            String st    = decodeTcpState(cols[3]);
            sb.append(String.format(Locale.US, "  %-21s -> %-21s [%s]\n", local, rem, st));
        }
        return sb.length() == 0 ? "[vacío]" : sb.toString().trim();
    }

    private String decodeHexEndpoint(String hexPair) {
        String[] p = hexPair.split(":");
        if (p.length != 2 || p[0].length() != 8) return hexPair;
        try {
            long ip = Long.parseLong(p[0], 16);
            int port = Integer.parseInt(p[1], 16);
            return (ip & 0xFF) + "." + ((ip >> 8) & 0xFF) + "." +
                   ((ip >> 16) & 0xFF) + "." + ((ip >> 24) & 0xFF) + ":" + port;
        } catch (Throwable t) {
            return hexPair;
        }
    }

    private String decodeTcpState(String hex) {
        if ("0A".equalsIgnoreCase(hex)) return "LISTEN";
        if ("01".equalsIgnoreCase(hex)) return "ESTABLISHED";
        if ("06".equalsIgnoreCase(hex)) return "TIME_WAIT";
        if ("08".equalsIgnoreCase(hex)) return "CLOSE_WAIT";
        return "0x" + hex;
    }
}
