package org.openit5.store;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * OpenIT5 Store — Tienda comunitaria open-source para Nissan e Infiniti IT Gen 5 (App Garage).
 *
 * Estética "Timeless Japanese Futurism", bilingüe automático ES/EN.
 * Descarga APKs desde OpenIT5 Companion (teléfono Android por Bluetooth MIP/SLIP 192.168.0.3:8088)
 * y los instala mediante el PackageInstaller nativo silencioso del head unit sin usar memoria USB.
 */
public class MainActivity extends Activity {

    private static final int TAB_STORE  = 0;
    private static final int TAB_DEVICE = 1;
    private static final String DL_FILENAME = "openit5_download.apk";

    // Paleta Timeless Japanese Futurism (Obsidiana + Cian Hielo + Cobre Akatsuki)
    private static final int COL_BG        = Color.rgb(5, 7, 11);
    private static final int COL_TOPBAR    = Color.rgb(8, 12, 18);
    private static final int COL_CARD      = Color.rgb(12, 18, 28);
    private static final int COL_HAIRLINE  = Color.rgb(34, 52, 72);
    private static final int COL_CYAN      = Color.rgb(56, 212, 255);
    private static final int COL_COPPER    = Color.rgb(232, 126, 58);
    private static final int COL_GREEN     = Color.rgb(52, 214, 142);
    private static final int COL_RED       = Color.rgb(236, 66, 58);
    private static final int COL_TEXT      = Color.rgb(244, 248, 255);
    private static final int COL_MUTED     = Color.rgb(126, 148, 174);

    private final Handler uiHandler = new Handler();
    private final CompanionClient client = new CompanionClient(CompanionClient.DEFAULT_BASE_URL);
    private final SimpleDateFormat logFmt = new SimpleDateFormat("HH:mm:ss", Locale.US);

    private final TextView[] tabLabels = new TextView[2];
    private final View[] tabUnderlines = new View[2];
    private Button btnSync;
    private TextView tvConnStatus;

    private LinearLayout storeListContainer;
    private TextView tvBanner;
    private ProgressBar progressBar;
    private LinearLayout storeTabRoot;
    private ScrollView deviceTabRoot;
    private TextView tvDeviceInfo;

    private int currentTab = TAB_STORE;
    private boolean busy = false;
    private boolean connected = false;
    private String companionTitle = "";
    private final List<StoreEntry> catalog = new ArrayList<StoreEntry>();
    private final List<String> eventLog = new ArrayList<String>();
    private boolean pkgReceiverRegistered = false;

    private final BroadcastReceiver installReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (intent == null) return;
            String act = intent.getAction();
            String pkg = intent.getStringExtra("package");
            if (pkg == null && intent.getData() != null) {
                pkg = intent.getData().getSchemeSpecificPart();
            }
            addLog("Evento " + act + (pkg != null ? (" [" + pkg + "]") : ""));
            if ("com.ygomi.action.PACKAGE_INSTALLED".equals(act)
                    || Intent.ACTION_PACKAGE_ADDED.equals(act)
                    || Intent.ACTION_PACKAGE_REPLACED.equals(act)) {
                setBanner(I18n.t("Instalación completada: ", "Install complete: ") + (pkg != null ? pkg : "OK"), COL_GREEN);
            } else if ("com.ygomi.action.PACKAGE_INSTALL_FAILED".equals(act)) {
                setBanner(I18n.t("Falló la instalación: ", "Install failed: ") + (pkg != null ? pkg : ""), COL_RED);
            } else if (Intent.ACTION_PACKAGE_REMOVED.equals(act)) {
                setBanner(I18n.t("App eliminada: ", "App removed: ") + (pkg != null ? pkg : ""), COL_COPPER);
            }
            renderCatalog();
            renderDeviceInfo();
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        getWindow().setFlags(
                WindowManager.LayoutParams.FLAG_FULLSCREEN,
                WindowManager.LayoutParams.FLAG_FULLSCREEN);

        I18n.sync(this);
        buildUi();
        selectTab(TAB_STORE);
        addLog("OpenIT5 Store v1.0 iniciada (" + CompanionClient.DEFAULT_BASE_URL + ")");
        syncCatalogAsync();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (I18n.sync(this)) {
            refreshLanguage();
        }
        if (!pkgReceiverRegistered) {
            IntentFilter f1 = new IntentFilter();
            f1.addAction("com.ygomi.action.PACKAGE_INSTALLED");
            f1.addAction("com.ygomi.action.PACKAGE_INSTALL_FAILED");
            registerReceiver(installReceiver, f1);

            IntentFilter f2 = new IntentFilter();
            f2.addAction(Intent.ACTION_PACKAGE_ADDED);
            f2.addAction(Intent.ACTION_PACKAGE_REPLACED);
            f2.addAction(Intent.ACTION_PACKAGE_REMOVED);
            f2.addDataScheme("package");
            registerReceiver(installReceiver, f2);
            pkgReceiverRegistered = true;
        }
        renderCatalog();
        renderDeviceInfo();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (pkgReceiverRegistered) {
            try { unregisterReceiver(installReceiver); } catch (Exception ignored) {}
            pkgReceiverRegistered = false;
        }
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        if (I18n.sync(this)) {
            refreshLanguage();
        }
    }

    private void buildUi() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(COL_BG);

        // Barra superior Horizon
        LinearLayout topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setBackgroundColor(COL_TOPBAR);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setPadding(10, 2, 10, 0);

        TextView brand = new TextView(this);
        brand.setText("OPENIT5");
        brand.setTextSize(14f);
        brand.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        brand.setTextColor(COL_CYAN);
        brand.setPadding(4, 0, 14, 2);
        topBar.addView(brand, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.FILL_PARENT));

        String[] names = new String[] { I18n.t("TIENDA", "STORE"), I18n.t("VEHÍCULO", "DEVICE") };
        for (int i = 0; i < 2; i++) {
            final int idx = i;
            LinearLayout col = new LinearLayout(this);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setGravity(Gravity.CENTER);
            col.setClickable(true);
            col.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    selectTab(idx);
                }
            });

            TextView lbl = new TextView(this);
            lbl.setText(names[i]);
            lbl.setTextSize(13f);
            lbl.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
            lbl.setGravity(Gravity.CENTER);
            col.addView(lbl, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.FILL_PARENT, 0, 1.0f));

            View ul = new View(this);
            LinearLayout.LayoutParams ulp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.FILL_PARENT, 3);
            ulp.setMargins(12, 0, 12, 0);
            col.addView(ul, ulp);

            topBar.addView(col, new LinearLayout.LayoutParams(128, LinearLayout.LayoutParams.FILL_PARENT));
            tabLabels[i] = lbl;
            tabUnderlines[i] = ul;
        }

        tvConnStatus = new TextView(this);
        tvConnStatus.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        tvConnStatus.setTextSize(11.5f);
        tvConnStatus.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
        tvConnStatus.setSingleLine(true);
        tvConnStatus.setPadding(6, 0, 10, 2);
        topBar.addView(tvConnStatus, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.FILL_PARENT, 1.0f));

        btnSync = makeBtn(I18n.t("ACTUALIZAR", "REFRESH"), COL_COPPER, Color.WHITE);
        btnSync.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                syncCatalogAsync();
            }
        });
        LinearLayout.LayoutParams syncLp = new LinearLayout.LayoutParams(118, 34);
        syncLp.setMargins(4, 0, 0, 2);
        topBar.addView(btnSync, syncLp);

        root.addView(topBar, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.FILL_PARENT, 46));

        View horizon = new View(this);
        horizon.setBackgroundColor(COL_HAIRLINE);
        root.addView(horizon, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.FILL_PARENT, 1));

        // Banner de estado + barra de progreso
        tvBanner = new TextView(this);
        tvBanner.setBackgroundColor(Color.rgb(10, 16, 24));
        tvBanner.setTextColor(COL_MUTED);
        tvBanner.setTextSize(12f);
        tvBanner.setPadding(12, 6, 12, 6);
        tvBanner.setText(I18n.t("Conectando con OpenIT5 Companion (192.168.0.3:8088)...",
                                "Connecting to OpenIT5 Companion (192.168.0.3:8088)..."));
        root.addView(tvBanner, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.FILL_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        progressBar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progressBar.setMax(100);
        progressBar.setProgress(0);
        progressBar.setVisibility(View.GONE);
        root.addView(progressBar, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.FILL_PARENT, 8));

        // Contenedor principal
        FrameLayout content = new FrameLayout(this);

        // Tab 0: Tienda
        storeTabRoot = new LinearLayout(this);
        storeTabRoot.setOrientation(LinearLayout.VERTICAL);
        ScrollView storeScroll = new ScrollView(this);
        storeListContainer = new LinearLayout(this);
        storeListContainer.setOrientation(LinearLayout.VERTICAL);
        storeListContainer.setPadding(12, 10, 12, 14);
        storeScroll.addView(storeListContainer, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.FILL_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        storeTabRoot.addView(storeScroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.FILL_PARENT, LinearLayout.LayoutParams.FILL_PARENT));

        // Tab 1: Vehículo / Logs
        deviceTabRoot = new ScrollView(this);
        tvDeviceInfo = new TextView(this);
        tvDeviceInfo.setTypeface(Typeface.MONOSPACE);
        tvDeviceInfo.setTextSize(11.5f);
        tvDeviceInfo.setTextColor(COL_TEXT);
        tvDeviceInfo.setPadding(14, 10, 14, 16);
        deviceTabRoot.addView(tvDeviceInfo, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.FILL_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        FrameLayout.LayoutParams fill = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.FILL_PARENT, FrameLayout.LayoutParams.FILL_PARENT);
        content.addView(storeTabRoot, fill);
        content.addView(deviceTabRoot, fill);
        root.addView(content, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.FILL_PARENT, 0, 1.0f));

        setContentView(root);
        updateConnectionBadge();
    }

    private Button makeBtn(String text, int bg, int fg) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextSize(12f);
        b.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        b.setTextColor(fg);
        b.setBackgroundColor(bg);
        b.setGravity(Gravity.CENTER);
        b.setSingleLine(true);
        b.setPadding(10, 4, 10, 4);
        return b;
    }

    private void selectTab(int tab) {
        currentTab = tab;
        storeTabRoot.setVisibility(tab == TAB_STORE ? View.VISIBLE : View.GONE);
        deviceTabRoot.setVisibility(tab == TAB_DEVICE ? View.VISIBLE : View.GONE);
        for (int i = 0; i < 2; i++) {
            tabLabels[i].setTextColor(i == tab ? COL_TEXT : COL_MUTED);
            tabUnderlines[i].setBackgroundColor(i == tab ? COL_COPPER : Color.TRANSPARENT);
        }
        if (tab == TAB_DEVICE) {
            renderDeviceInfo();
        }
    }

    private void refreshLanguage() {
        tabLabels[0].setText(I18n.t("TIENDA", "STORE"));
        tabLabels[1].setText(I18n.t("VEHÍCULO", "DEVICE"));
        btnSync.setText(I18n.t("ACTUALIZAR", "REFRESH"));
        updateConnectionBadge();
        renderCatalog();
        renderDeviceInfo();
    }

    private void updateConnectionBadge() {
        if (connected) {
            tvConnStatus.setText(I18n.t("● CONECTADO", "● CONNECTED")
                    + (companionTitle.length() > 0 ? (" · " + companionTitle) : ""));
            tvConnStatus.setTextColor(COL_CYAN);
        } else {
            tvConnStatus.setText(I18n.t("○ SIN COMPANION", "○ NO COMPANION"));
            tvConnStatus.setTextColor(COL_COPPER);
        }
    }

    private void setBanner(final String msg, final int color) {
        uiHandler.post(new Runnable() {
            @Override
            public void run() {
                tvBanner.setText(msg);
                tvBanner.setTextColor(color);
            }
        });
    }

    private void addLog(String line) {
        String ts = logFmt.format(new Date());
        synchronized (eventLog) {
            eventLog.add(0, "[" + ts + "] " + line);
            while (eventLog.size() > 60) {
                eventLog.remove(eventLog.size() - 1);
            }
        }
    }

    private void syncCatalogAsync() {
        if (busy) return;
        busy = true;
        btnSync.setEnabled(false);
        setBanner(I18n.t("Consultando catálogo en OpenIT5 Companion (192.168.0.3:8088)...",
                         "Fetching catalog from OpenIT5 Companion (192.168.0.3:8088)..."), COL_CYAN);

        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    final CompanionClient.CatalogResponse resp = client.fetchCatalog();
                    uiHandler.post(new Runnable() {
                        @Override
                        public void run() {
                            connected = true;
                            companionTitle = resp.companionName;
                            catalog.clear();
                            catalog.addAll(resp.apps);
                            updateConnectionBadge();
                            addLog("Catálogo OK: " + catalog.size() + " apps (" + resp.catalogName + ")");
                            setBanner(String.format(Locale.US,
                                    I18n.t("%s · %d aplicaciones disponibles.", "%s · %d apps available."),
                                    resp.catalogName, catalog.size()), COL_GREEN);
                            renderCatalog();
                            busy = false;
                            btnSync.setEnabled(true);
                        }
                    });
                } catch (final Exception e) {
                    uiHandler.post(new Runnable() {
                        @Override
                        public void run() {
                            connected = false;
                            updateConnectionBadge();
                            addLog("Error sync: " + e.getClass().getSimpleName() + ": " + e.getMessage());
                            setBanner(I18n.t(
                                    "No se encontró OpenIT5 Companion en 192.168.0.3:8088. Abre la app Companion en tu teléfono Bluetooth y toca ACTUALIZAR.",
                                    "OpenIT5 Companion not reached at 192.168.0.3:8088. Start Companion on your Bluetooth phone and tap REFRESH."),
                                    COL_COPPER);
                            renderCatalog();
                            busy = false;
                            btnSync.setEnabled(true);
                        }
                    });
                }
            }
        }).start();
    }

    private Map<String, PackageInfo> getInstalledMap() {
        Map<String, PackageInfo> map = new HashMap<String, PackageInfo>();
        try {
            List<PackageInfo> list = getPackageManager().getInstalledPackages(0);
            if (list != null) {
                for (int i = 0; i < list.size(); i++) {
                    PackageInfo pi = list.get(i);
                    map.put(pi.packageName, pi);
                }
            }
        } catch (Exception ignored) {}
        return map;
    }

    private void renderCatalog() {
        storeListContainer.removeAllViews();
        Map<String, PackageInfo> installed = getInstalledMap();

        if (catalog.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setTextColor(COL_MUTED);
            empty.setTextSize(13.5f);
            empty.setPadding(8, 28, 8, 28);
            empty.setGravity(Gravity.CENTER);
            empty.setText(I18n.t(
                    "Conecta tu teléfono con OpenIT5 Companion por Bluetooth\ny presiona ACTUALIZAR para ver las apps de GitHub y APKs locales.",
                    "Connect your phone running OpenIT5 Companion over Bluetooth\nand tap REFRESH to browse GitHub Releases and local APKs."));
            storeListContainer.addView(empty);
            return;
        }

        for (int i = 0; i < catalog.size(); i++) {
            final StoreEntry entry = catalog.get(i);
            PackageInfo pi = (entry.packageName != null && entry.packageName.length() > 0)
                    ? installed.get(entry.packageName) : null;
            storeListContainer.addView(buildAppCard(entry, pi));
        }
    }

    private View buildAppCard(final StoreEntry e, final PackageInfo installed) {
        LinearLayout outer = new LinearLayout(this);
        outer.setOrientation(LinearLayout.HORIZONTAL);
        outer.setBackgroundColor(COL_CARD);
        LinearLayout.LayoutParams olp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.FILL_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        olp.setMargins(0, 0, 0, 10);
        outer.setLayoutParams(olp);

        // Barra lateral de acento (Cian = instalada, Cobre = actualización/nueva)
        boolean isInstalled = (installed != null);
        boolean hasUpdate = isInstalled && e.versionCode > 0 && e.versionCode > installed.versionCode;
        View accent = new View(this);
        accent.setBackgroundColor(hasUpdate ? COL_CYAN : (isInstalled ? COL_GREEN : COL_COPPER));
        outer.addView(accent, new LinearLayout.LayoutParams(4, LinearLayout.LayoutParams.FILL_PARENT));

        // Columna izquierda de metadatos
        LinearLayout info = new LinearLayout(this);
        info.setOrientation(LinearLayout.VERTICAL);
        info.setPadding(12, 10, 10, 10);

        String titleLine = e.name;
        if (e.localSideload) {
            titleLine = titleLine + "  [LOCAL]";
        }
        TextView tvName = new TextView(this);
        tvName.setText(titleLine);
        tvName.setTextSize(16f);
        tvName.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        tvName.setTextColor(COL_TEXT);
        info.addView(tvName);

        StringBuilder meta = new StringBuilder();
        if (e.versionName != null && e.versionName.length() > 0) {
            meta.append("v").append(e.versionName);
        } else if (e.versionCode > 0) {
            meta.append("vc ").append(e.versionCode);
        } else {
            meta.append(I18n.t("sin release APK", "no APK release"));
        }
        if (e.sizeBytes > 0) {
            meta.append(String.format(Locale.US, " · %.0f KB", e.sizeBytes / 1024.0));
        }
        if (isInstalled) {
            meta.append(I18n.t(" · Instalada: v", " · Installed: v"))
                .append(installed.versionName != null ? installed.versionName : String.valueOf(installed.versionCode));
        }
        if (e.cached) {
            meta.append(I18n.t(" · Lista en teléfono", " · Cached on phone"));
        }
        if (e.author != null && e.author.length() > 0) {
            meta.append(" · ").append(e.author);
        }

        TextView tvMeta = new TextView(this);
        tvMeta.setText(meta.toString());
        tvMeta.setTextSize(11.5f);
        tvMeta.setTypeface(Typeface.MONOSPACE);
        tvMeta.setTextColor(hasUpdate ? COL_CYAN : COL_MUTED);
        tvMeta.setPadding(0, 2, 0, 3);
        info.addView(tvMeta);

        TextView tvDesc = new TextView(this);
        tvDesc.setText(e.getSummary());
        tvDesc.setTextSize(12.5f);
        tvDesc.setTextColor(Color.rgb(196, 210, 226));
        info.addView(tvDesc);

        outer.addView(info, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f));

        // Columna derecha de botones de acción
        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.VERTICAL);
        actions.setGravity(Gravity.CENTER);
        actions.setPadding(6, 8, 10, 8);

        if (e.hasApk) {
            String primaryLabel = hasUpdate
                    ? I18n.t("ACTUALIZAR", "UPDATE")
                    : (isInstalled ? I18n.t("REINSTALAR", "REINSTALL") : I18n.t("INSTALAR", "INSTALL"));
            int primaryColor = hasUpdate ? Color.rgb(16, 118, 152) : (isInstalled ? Color.rgb(34, 48, 66) : COL_COPPER);
            Button btnInstall = makeBtn(primaryLabel, primaryColor, Color.WHITE);
            btnInstall.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    downloadAndInstallAsync(e);
                }
            });
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(128, 36);
            blp.setMargins(0, 2, 0, 4);
            actions.addView(btnInstall, blp);
        } else {
            TextView tvNoApk = new TextView(this);
            tvNoApk.setText(I18n.t("SIN APK", "NO APK"));
            tvNoApk.setTextColor(COL_MUTED);
            tvNoApk.setTextSize(11f);
            tvNoApk.setGravity(Gravity.CENTER);
            actions.addView(tvNoApk);
        }

        if (isInstalled) {
            LinearLayout subRow = new LinearLayout(this);
            subRow.setOrientation(LinearLayout.HORIZONTAL);

            Button btnOpen = makeBtn(I18n.t("ABRIR", "OPEN"), Color.rgb(24, 96, 68), Color.WHITE);
            btnOpen.setTextSize(11f);
            btnOpen.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    launchApp(e.packageName);
                }
            });
            LinearLayout.LayoutParams s1 = new LinearLayout.LayoutParams(0, 32, 1.0f);
            s1.setMargins(0, 0, 3, 0);
            subRow.addView(btnOpen, s1);

            if (!getPackageName().equals(e.packageName)) {
                Button btnDel = makeBtn(I18n.t("QUITAR", "REMOVE"), Color.rgb(112, 34, 34), Color.WHITE);
                btnDel.setTextSize(11f);
                btnDel.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        uninstallApp(e.packageName);
                    }
                });
                LinearLayout.LayoutParams s2 = new LinearLayout.LayoutParams(0, 32, 1.0f);
                s2.setMargins(3, 0, 0, 0);
                subRow.addView(btnDel, s2);
            }
            actions.addView(subRow, new LinearLayout.LayoutParams(128, 34));
        }

        outer.addView(actions, new LinearLayout.LayoutParams(144, LinearLayout.LayoutParams.FILL_PARENT));
        return outer;
    }

    private void downloadAndInstallAsync(final StoreEntry entry) {
        if (busy) {
            Toast.makeText(this, I18n.t("Operación en curso...", "Busy..."), Toast.LENGTH_SHORT).show();
            return;
        }
        busy = true;
        btnSync.setEnabled(false);
        progressBar.setProgress(0);
        progressBar.setVisibility(View.VISIBLE);
        setBanner(I18n.t("Descargando ", "Downloading ") + entry.name + "...", COL_CYAN);
        addLog("Descargando " + entry.id + " (" + entry.name + ")");

        new Thread(new Runnable() {
            @Override
            public void run() {
                FileOutputStream fos = null;
                try {
                    // Garantiza permisos legibles para PackageInstaller (system_server) en Android 2.3.7
                    File appDir = getFilesDir().getParentFile();
                    if (appDir != null) appDir.setExecutable(true, false);
                    getFilesDir().setExecutable(true, false);

                    fos = openFileOutput(DL_FILENAME, Context.MODE_WORLD_READABLE);
                    final CompanionClient.DownloadResult res = client.downloadApk(
                            entry.id, fos, new CompanionClient.DownloadProgress() {
                                @Override
                                public void onProgress(final long done, final long total) {
                                    uiHandler.post(new Runnable() {
                                        @Override
                                        public void run() {
                                            int pct = (total > 0) ? (int) ((done * 100L) / total) : 50;
                                            progressBar.setProgress(Math.min(100, Math.max(0, pct)));
                                            setBanner(String.format(Locale.US,
                                                    "%s %s — %d KB%s",
                                                    I18n.t("Descargando", "Downloading"),
                                                    entry.name, done / 1024L,
                                                    total > 0 ? (" / " + (total / 1024L) + " KB (" + pct + "%)") : ""),
                                                    COL_CYAN);
                                        }
                                    });
                                }
                            });
                    fos.close();
                    fos = null;

                    final File apkFile = getFileStreamPath(DL_FILENAME);
                    apkFile.setReadable(true, false);

                    // Verifica SHA-256 si el Companion lo envió
                    if (res.expectedSha256 != null && res.expectedSha256.length() == 64
                            && !res.expectedSha256.equalsIgnoreCase(res.sha256Hex)) {
                        throw new Exception("SHA-256 mismatch: got " + res.sha256Hex);
                    }

                    addLog("Descarga OK (" + res.bytesWritten + " B, sha256=" + res.sha256Hex.substring(0, 12) + "...)");
                    uiHandler.post(new Runnable() {
                        @Override
                        public void run() {
                            progressBar.setVisibility(View.GONE);
                            busy = false;
                            btnSync.setEnabled(true);
                            setBanner(I18n.t("Instalando ", "Installing ") + entry.name + "...", COL_GREEN);
                            triggerOemInstall(apkFile);
                        }
                    });
                } catch (final Exception ex) {
                    if (fos != null) {
                        try { fos.close(); } catch (Exception ignored) {}
                    }
                    addLog("Error descarga: " + ex.getMessage());
                    uiHandler.post(new Runnable() {
                        @Override
                        public void run() {
                            progressBar.setVisibility(View.GONE);
                            busy = false;
                            btnSync.setEnabled(true);
                            setBanner(I18n.t("Error: ", "Error: ") + ex.getMessage(), COL_RED);
                        }
                    });
                }
            }
        }).start();
    }

    /**
     * Dispara PackageInstallerActivity (modo silencioso OEM en IT Gen 5).
     */
    private void triggerOemInstall(File apkFile) {
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setDataAndType(Uri.fromFile(apkFile), "application/vnd.android.package-archive");
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
            addLog("Intent enviado a PackageInstaller: " + apkFile.getAbsolutePath());
        } catch (Exception e) {
            addLog("Error lanzando PackageInstaller: " + e.getMessage());
            setBanner(I18n.t("No se pudo iniciar instalador: ", "Installer error: ") + e.getMessage(), COL_RED);
        }
    }

    private void launchApp(String pkg) {
        try {
            Intent i = getPackageManager().getLaunchIntentForPackage(pkg);
            if (i != null) {
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(i);
            } else {
                Toast.makeText(this, I18n.t("Sin actividad principal: ", "No launch activity: ") + pkg, Toast.LENGTH_SHORT).show();
            }
        } catch (Exception e) {
            Toast.makeText(this, e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void uninstallApp(String pkg) {
        try {
            Intent intent = new Intent(Intent.ACTION_DELETE, Uri.parse("package:" + pkg));
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
            addLog("Solicitud de desinstalación: " + pkg);
        } catch (Exception e) {
            addLog("Error desinstalando " + pkg + ": " + e.getMessage());
        }
    }

    private void renderDeviceInfo() {
        StringBuilder sb = new StringBuilder(2048);
        sb.append("=== OPENIT5 HEAD UNIT ===\n");
        sb.append("Android / API   : ").append(Build.VERSION.RELEASE).append(" (API ").append(Build.VERSION.SDK_INT).append(")\n");
        sb.append("CPU ABI         : ").append(Build.CPU_ABI).append('\n');
        sb.append("Model / Product : ").append(Build.MODEL).append(" / ").append(Build.PRODUCT).append('\n');
        sb.append("Locale          : ").append(Locale.getDefault().toString()).append('\n');
        sb.append("Companion URL   : ").append(CompanionClient.DEFAULT_BASE_URL).append('\n');

        sb.append("\n=== FACTORY CONFIG (IT GEN 5) ===\n");
        appendFactorySummary(sb);

        sb.append("\n=== APPS DE USUARIO INSTALADAS ===\n");
        try {
            List<PackageInfo> pkgs = getPackageManager().getInstalledPackages(0);
            int userCount = 0;
            for (int i = 0; i < pkgs.size(); i++) {
                PackageInfo pi = pkgs.get(i);
                if (pi.applicationInfo != null && (pi.applicationInfo.flags & ApplicationInfo.FLAG_SYSTEM) == 0) {
                    userCount++;
                    sb.append(String.format(Locale.US, "  %-32s  v%-8s (vc=%d)\n",
                            pi.packageName,
                            pi.versionName != null ? pi.versionName : "?",
                            pi.versionCode));
                }
            }
            if (userCount == 0) sb.append("  (ninguna)\n");
        } catch (Exception e) {
            sb.append("  Error: ").append(e.getMessage()).append('\n');
        }

        sb.append("\n=== REGISTRO DE EVENTOS ===\n");
        synchronized (eventLog) {
            for (int i = 0; i < eventLog.size(); i++) {
                sb.append("  ").append(eventLog.get(i)).append('\n');
            }
        }
        tvDeviceInfo.setText(sb.toString());
    }

    private void appendFactorySummary(StringBuilder sb) {
        ContentResolver cr = getContentResolver();
        String[] uris = new String[] {
            "content://com.ygomi.FactoryConfigProvider/factoryConfig31",
            "content://com.ygomi.FactoryConfigProvider/factoryConfig18"
        };
        for (int u = 0; u < uris.length; u++) {
            Cursor c = null;
            try {
                c = cr.query(Uri.parse(uris[u]), null, null, null, null);
                if (c != null && c.moveToFirst()) {
                    do {
                        String k = c.getColumnCount() >= 2 ? c.getString(0) : "";
                        String v = c.getColumnCount() >= 2 ? c.getString(1) : c.getString(0);
                        if (u == 0 || "VehicleType".equals(k) || "Destination".equals(k)
                                || "Body-shape".equals(k) || "Engine type".equals(k)
                                || "TPMS Information".equals(k) || "HVAC".equals(k)) {
                            sb.append("  ").append(u == 0 ? "PartNumber" : k).append(" = ").append(v).append('\n');
                        }
                    } while (c.moveToNext());
                }
            } catch (Exception e) {
                sb.append("  (").append(uris[u]).append(": ").append(e.getMessage()).append(")\n");
            } finally {
                if (c != null) try { c.close(); } catch (Exception ignored) {}
            }
        }
    }
}
