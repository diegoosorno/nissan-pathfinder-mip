package org.openit5.companion;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageInstaller;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.text.InputType;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Interfaz principal de OpenIT5 Companion.
 * Diseño Timeless Japanese Futurism (Obsidiana #05070B, Ice Cyan #38D4FF, Akatsuki Copper #E87E3A)
 * adaptable a pantallas plegables (cover screen y modo tablet desplegado).
 */
public final class MainActivity extends Activity {

    // Paleta Timeless Japanese Futurism
    private static final int COL_BG          = 0xFF05070B;
    private static final int COL_CARD        = 0xFF0C121C;
    private static final int COL_CARD_BORDER = 0xFF1B2738;
    private static final int COL_TERMINAL    = 0xFF070A10;
    private static final int COL_CYAN        = 0xFF38D4FF;
    private static final int COL_CYAN_DIM    = 0xFF133A4B;
    private static final int COL_COPPER      = 0xFFE87E3A;
    private static final int COL_COPPER_DIM  = 0xFF3D2415;
    private static final int COL_JADE        = 0xFF34D399;
    private static final int COL_RED         = 0xFFF87171;
    private static final int COL_TEXT        = 0xFFF1F5F9;
    private static final int COL_MUTED       = 0xFF8FA3B8;

    private static final int REQ_PERMISSIONS = 1001;
    private static final int REQ_PICK_APK    = 1002;

    private final ExecutorService ioPool = Executors.newSingleThreadExecutor();
    private final Set<String> downloadingIds = new HashSet<String>();
    private boolean syncing = false;
    private boolean checkingUpdate = false;
    private boolean pendingStartBridge = false;

    // Vistas dinámicas
    private View statusDot;
    private TextView tvStatus;
    private TextView tvDevice;
    private TextView tvHeadUnit;
    private TextView tvMediaStatus;
    private Button btnMediaAccess;
    private TextView tvRxCount;
    private TextView tvTxCount;
    private Button btnToggleBridge;
    private Button btnSync;
    private Button btnUpdate;
    private TextView tvCatalogHeader;
    private LinearLayout catalogContainer;
    private TextView tvLogs;
    private ScrollView logScroll;

    private final BroadcastReceiver stateReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            refreshLiveState();
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Window w = getWindow();
        if (w != null) {
            w.setStatusBarColor(COL_BG);
            w.setNavigationBarColor(COL_BG);
        }

        buildUi();
        refreshLiveState();
        rebuildCatalogCards();
    }

    @Override
    protected void onStart() {
        super.onStart();
        IntentFilter f = new IntentFilter(MipBridgeService.ACTION_STATE_CHANGED);
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(stateReceiver, f, Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(stateReceiver, f);
        }
        refreshLiveState();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshLiveState();
    }

    @Override
    protected void onStop() {
        super.onStop();
        try {
            unregisterReceiver(stateReceiver);
        } catch (Exception ignored) {}
    }

    @Override
    protected void onDestroy() {
        ioPool.shutdownNow();
        super.onDestroy();
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        rebuildCatalogCards();
    }

    private void buildUi() {
        ScrollView rootScroll = new ScrollView(this);
        rootScroll.setBackgroundColor(COL_BG);
        rootScroll.setFillViewport(true);

        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(16), dp(18), dp(16), dp(24));
        rootScroll.addView(page, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // ── Header ──────────────────────────────────────────────────────────
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setPadding(dp(2), 0, dp(2), dp(14));

        TextView tvTitle = new TextView(this);
        tvTitle.setText("OPENIT5 COMPANION");
        tvTitle.setTextColor(COL_TEXT);
        tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
        tvTitle.setTypeface(Typeface.SANS_SERIF, Typeface.BOLD);
        tvTitle.setLetterSpacing(0.12f);
        header.addView(tvTitle);

        TextView tvSub = new TextView(this);
        tvSub.setText("BLUETOOTH MIP / SLIP BRIDGE  ·  192.168.0.3:8088");
        tvSub.setTextColor(COL_CYAN);
        tvSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        tvSub.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        tvSub.setPadding(0, dp(3), 0, 0);
        header.addView(tvSub);

        View accentLine = new View(this);
        GradientDrawable lineGrad = new GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{COL_CYAN, COL_COPPER, 0x00000000});
        accentLine.setBackground(lineGrad);
        LinearLayout.LayoutParams lineLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(2));
        lineLp.topMargin = dp(10);
        header.addView(accentLine, lineLp);

        page.addView(header);

        // ── Top Status Card ─────────────────────────────────────────────────
        LinearLayout statusCard = makeCard(COL_CARD, COL_CARD_BORDER);
        LinearLayout.LayoutParams scLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        scLp.bottomMargin = dp(12);

        LinearLayout statusRow = new LinearLayout(this);
        statusRow.setOrientation(LinearLayout.HORIZONTAL);
        statusRow.setGravity(Gravity.CENTER_VERTICAL);

        statusDot = new View(this);
        LinearLayout.LayoutParams dotLp = new LinearLayout.LayoutParams(dp(10), dp(10));
        dotLp.rightMargin = dp(10);
        statusRow.addView(statusDot, dotLp);

        tvStatus = new TextView(this);
        tvStatus.setTextColor(COL_TEXT);
        tvStatus.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        tvStatus.setTypeface(Typeface.SANS_SERIF, Typeface.BOLD);
        statusRow.addView(tvStatus, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        btnToggleBridge = makePillButton("START MIP BRIDGE", COL_CYAN, COL_BG);
        btnToggleBridge.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                onToggleBridgeClicked();
            }
        });
        statusRow.addView(btnToggleBridge);
        statusCard.addView(statusRow);

        tvDevice = new TextView(this);
        tvDevice.setTextColor(COL_MUTED);
        tvDevice.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        tvDevice.setPadding(0, dp(10), 0, 0);
        statusCard.addView(tvDevice);

        tvHeadUnit = new TextView(this);
        tvHeadUnit.setTextColor(COL_CYAN);
        tvHeadUnit.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        tvHeadUnit.setTypeface(Typeface.MONOSPACE);
        tvHeadUnit.setPadding(0, dp(4), 0, 0);
        tvHeadUnit.setVisibility(View.GONE);
        statusCard.addView(tvHeadUnit);

        // Contadores RX / TX
        LinearLayout countersRow = new LinearLayout(this);
        countersRow.setOrientation(LinearLayout.HORIZONTAL);
        countersRow.setPadding(0, dp(12), 0, 0);

        tvRxCount = makeMetricChip(countersRow, "RX FRAMES", "0", COL_CYAN);
        View spacer = new View(this);
        countersRow.addView(spacer, new LinearLayout.LayoutParams(dp(10), dp(1)));
        tvTxCount = makeMetricChip(countersRow, "TX FRAMES", "0", COL_COPPER);

        statusCard.addView(countersRow);

        // Estado del Media Bridge (NotificationListenerService para OpenIT5 Now Playing)
        LinearLayout mediaRow = new LinearLayout(this);
        mediaRow.setOrientation(LinearLayout.HORIZONTAL);
        mediaRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams mrLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        mrLp.topMargin = dp(12);

        tvMediaStatus = new TextView(this);
        tvMediaStatus.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        tvMediaStatus.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        mediaRow.addView(tvMediaStatus, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        btnMediaAccess = makePillButton("ACTIVAR MEDIA ACCESS", COL_COPPER, COL_BG);
        btnMediaAccess.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                try {
                    startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));
                } catch (Exception e) {
                    Toast.makeText(MainActivity.this, "No se pudo abrir ajustes de notificaciones", Toast.LENGTH_SHORT).show();
                }
            }
        });
        mediaRow.addView(btnMediaAccess);
        statusCard.addView(mediaRow, mrLp);

        page.addView(statusCard, scLp);

        // ── Action Bar ──────────────────────────────────────────────────────
        LinearLayout actionBar = new LinearLayout(this);
        actionBar.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams abLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        abLp.bottomMargin = dp(16);

        btnSync = makeOutlineButton("SYNC GITHUB", COL_CYAN);
        btnSync.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                onSyncGitHubClicked();
            }
        });
        actionBar.addView(btnSync, new LinearLayout.LayoutParams(0, dp(42), 1f));

        View sp1 = new View(this);
        actionBar.addView(sp1, new LinearLayout.LayoutParams(dp(8), dp(1)));

        Button btnLocal = makeOutlineButton("+ LOCAL APK", COL_COPPER);
        btnLocal.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                onPickLocalApkClicked();
            }
        });
        actionBar.addView(btnLocal, new LinearLayout.LayoutParams(0, dp(42), 1f));

        View sp2 = new View(this);
        actionBar.addView(sp2, new LinearLayout.LayoutParams(dp(8), dp(1)));

        Button btnUrl = makeOutlineButton("CATALOG URL", COL_MUTED);
        btnUrl.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showCatalogUrlDialog();
            }
        });
        actionBar.addView(btnUrl, new LinearLayout.LayoutParams(0, dp(42), 1f));

        View sp3 = new View(this);
        actionBar.addView(sp3, new LinearLayout.LayoutParams(dp(8), dp(1)));

        btnUpdate = makeOutlineButton("UPDATE", COL_JADE);
        btnUpdate.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                onUpdateCompanionClicked();
            }
        });
        actionBar.addView(btnUpdate, new LinearLayout.LayoutParams(0, dp(42), 1f));

        page.addView(actionBar, abLp);

        // ── App Catalog Section ─────────────────────────────────────────────
        tvCatalogHeader = new TextView(this);
        tvCatalogHeader.setTextColor(COL_MUTED);
        tvCatalogHeader.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        tvCatalogHeader.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        tvCatalogHeader.setLetterSpacing(0.10f);
        tvCatalogHeader.setPadding(dp(2), 0, 0, dp(8));
        page.addView(tvCatalogHeader);

        catalogContainer = new LinearLayout(this);
        catalogContainer.setOrientation(LinearLayout.VERTICAL);
        page.addView(catalogContainer, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // ── Live Protocol Log Viewer ────────────────────────────────────────
        LinearLayout logHeaderRow = new LinearLayout(this);
        logHeaderRow.setOrientation(LinearLayout.HORIZONTAL);
        logHeaderRow.setGravity(Gravity.CENTER_VERTICAL);
        logHeaderRow.setPadding(dp(2), dp(14), dp(2), dp(6));

        TextView tvLogTitle = new TextView(this);
        tvLogTitle.setText("PROTOCOL LOG  ·  SLIP / HAP / HTTP");
        tvLogTitle.setTextColor(COL_MUTED);
        tvLogTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        tvLogTitle.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        tvLogTitle.setLetterSpacing(0.08f);
        logHeaderRow.addView(tvLogTitle, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView btnClear = new TextView(this);
        btnClear.setText("CLEAR");
        btnClear.setTextColor(COL_COPPER);
        btnClear.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        btnClear.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        btnClear.setPadding(dp(8), dp(4), dp(4), dp(4));
        btnClear.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                MipBridgeService.clearLogs(MainActivity.this);
            }
        });
        logHeaderRow.addView(btnClear);
        page.addView(logHeaderRow);

        logScroll = new ScrollView(this);
        logScroll.setBackground(makeRoundedBg(COL_TERMINAL, COL_CARD_BORDER, dp(10)));
        logScroll.setPadding(dp(12), dp(10), dp(12), dp(10));

        tvLogs = new TextView(this);
        tvLogs.setTextColor(0xFF9EDCF5);
        tvLogs.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        tvLogs.setTypeface(Typeface.MONOSPACE);
        tvLogs.setLineSpacing(dp(2), 1f);
        logScroll.addView(tvLogs);

        page.addView(logScroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(190)));

        setContentView(rootScroll);
    }

    private TextView makeMetricChip(LinearLayout parent, String label, String value, int accent) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackground(makeRoundedBg(0xFF080D15, COL_CARD_BORDER, dp(8)));
        box.setPadding(dp(12), dp(8), dp(12), dp(8));

        TextView tvLbl = new TextView(this);
        tvLbl.setText(label);
        tvLbl.setTextColor(COL_MUTED);
        tvLbl.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10);
        tvLbl.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        box.addView(tvLbl);

        TextView tvVal = new TextView(this);
        tvVal.setText(value);
        tvVal.setTextColor(accent);
        tvVal.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
        tvVal.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        box.addView(tvVal);

        parent.addView(box, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        return tvVal;
    }

    private void refreshLiveState() {
        boolean running = MipBridgeService.running;
        String dev = MipBridgeService.connectedDevice;
        String hu = MipBridgeService.headUnitInfo;

        int dotColor = !running ? COL_MUTED : (dev != null ? COL_JADE : COL_CYAN);
        GradientDrawable dotBg = new GradientDrawable();
        dotBg.setShape(GradientDrawable.OVAL);
        dotBg.setColor(dotColor);
        statusDot.setBackground(dotBg);

        tvStatus.setText(MipBridgeService.statusText);

        if (running) {
            btnToggleBridge.setText("STOP BRIDGE");
            btnToggleBridge.setBackground(makeRoundedBg(COL_COPPER, COL_COPPER, dp(8)));
            btnToggleBridge.setTextColor(COL_BG);
        } else {
            btnToggleBridge.setText("START BRIDGE");
            btnToggleBridge.setBackground(makeRoundedBg(COL_CYAN, COL_CYAN, dp(8)));
            btnToggleBridge.setTextColor(COL_BG);
        }

        if (dev != null) {
            tvDevice.setText("Head unit: " + dev);
            tvDevice.setTextColor(COL_JADE);
        } else if (running) {
            tvDevice.setText("Esperando emparejamiento / conexión RFCOMM UUID MIP...");
            tvDevice.setTextColor(COL_MUTED);
        } else {
            tvDevice.setText("Empareja tu teléfono al Nissan/Infiniti y pulsa START BRIDGE.");
            tvDevice.setTextColor(COL_MUTED);
        }

        if (hu != null && !hu.isEmpty()) {
            tvHeadUnit.setVisibility(View.VISIBLE);
            tvHeadUnit.setText("HAP HU: " + hu);
        } else {
            tvHeadUnit.setVisibility(View.GONE);
        }

        tvRxCount.setText(String.valueOf(MipBridgeService.rxFrames));
        tvTxCount.setText(String.valueOf(MipBridgeService.txFrames));

        if (tvMediaStatus != null && btnMediaAccess != null) {
            boolean mediaOk = MediaBridge.hasNotificationAccess(this);
            if (mediaOk) {
                tvMediaStatus.setText("NOW PLAYING: ACTIVO");
                tvMediaStatus.setTextColor(COL_JADE);
                btnMediaAccess.setVisibility(View.GONE);
            } else {
                tvMediaStatus.setText("NOW PLAYING: SIN ACCESO");
                tvMediaStatus.setTextColor(COL_COPPER);
                btnMediaAccess.setVisibility(View.VISIBLE);
            }
        }

        List<String> logs = MipBridgeService.getRecentLogs();
        if (logs.isEmpty()) {
            tvLogs.setText("Sin actividad todavía. Pulsa SYNC GITHUB o START BRIDGE.");
        } else {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < logs.size(); i++) {
                if (i > 0) sb.append('\n');
                sb.append(logs.get(i));
            }
            tvLogs.setText(sb.toString());
            logScroll.post(new Runnable() {
                @Override
                public void run() {
                    logScroll.fullScroll(View.FOCUS_DOWN);
                }
            });
        }
    }

    private void rebuildCatalogCards() {
        CatalogManager cm = CatalogManager.getInstance(this);
        List<CatalogManager.AppEntry> apps = cm.getAllEntries();
        tvCatalogHeader.setText(cm.getCatalogName().toUpperCase() + "  (" + apps.size() + " APPS)");
        catalogContainer.removeAllViews();

        int widthDp = getResources().getConfiguration().screenWidthDp;
        boolean twoColumns = widthDp >= 640;

        if (!twoColumns) {
            for (CatalogManager.AppEntry app : apps) {
                View card = buildAppCard(app);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                lp.bottomMargin = dp(10);
                catalogContainer.addView(card, lp);
            }
        } else {
            for (int i = 0; i < apps.size(); i += 2) {
                LinearLayout row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                rowLp.bottomMargin = dp(10);

                row.addView(buildAppCard(apps.get(i)),
                        new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

                View gap = new View(this);
                row.addView(gap, new LinearLayout.LayoutParams(dp(10), dp(1)));

                if (i + 1 < apps.size()) {
                    row.addView(buildAppCard(apps.get(i + 1)),
                            new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                } else {
                    View empty = new View(this);
                    row.addView(empty, new LinearLayout.LayoutParams(0, dp(1), 1f));
                }
                catalogContainer.addView(row, rowLp);
            }
        }
    }

    private View buildAppCard(final CatalogManager.AppEntry app) {
        int border = app.localSideload ? COL_COPPER_DIM : (app.cached ? 0xFF1A4338 : COL_CARD_BORDER);
        LinearLayout card = makeCard(COL_CARD, border);

        // Fila título + badge
        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);

        TextView tvName = new TextView(this);
        tvName.setText(app.name);
        tvName.setTextColor(COL_TEXT);
        tvName.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        tvName.setTypeface(Typeface.SANS_SERIF, Typeface.BOLD);
        tvName.setMaxLines(1);
        tvName.setEllipsize(TextUtils.TruncateAt.END);
        top.addView(tvName, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        String badgeText = app.localSideload ? "LOCAL" : (app.cached ? "CACHED" : (app.hasApk ? "GITHUB" : "NO APK"));
        int badgeColor = app.localSideload ? COL_COPPER : (app.cached ? COL_JADE : (app.hasApk ? COL_CYAN : COL_MUTED));
        TextView badge = new TextView(this);
        badge.setText(badgeText);
        badge.setTextColor(badgeColor);
        badge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10);
        badge.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        badge.setPadding(dp(8), dp(3), dp(8), dp(3));
        badge.setBackground(makeRoundedBg(0xFF080D15, badgeColor, dp(6)));
        top.addView(badge);
        card.addView(top);

        // Paquete y autor
        TextView tvPkg = new TextView(this);
        String pkgLine = (app.packageName.isEmpty() ? app.id : app.packageName)
                + (app.author.isEmpty() ? "" : ("  ·  " + app.author));
        tvPkg.setText(pkgLine);
        tvPkg.setTextColor(COL_MUTED);
        tvPkg.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        tvPkg.setTypeface(Typeface.MONOSPACE);
        tvPkg.setPadding(0, dp(3), 0, 0);
        card.addView(tvPkg);

        // Resumen
        String summary = !app.summaryEs.isEmpty() ? app.summaryEs : app.summaryEn;
        if (!summary.isEmpty()) {
            TextView tvDesc = new TextView(this);
            tvDesc.setText(summary);
            tvDesc.setTextColor(0xFFCBD5E1);
            tvDesc.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            tvDesc.setPadding(0, dp(7), 0, 0);
            tvDesc.setMaxLines(3);
            tvDesc.setEllipsize(TextUtils.TruncateAt.END);
            card.addView(tvDesc);
        }

        // Metadatos versión/tamaño + botón acción
        LinearLayout bottom = new LinearLayout(this);
        bottom.setOrientation(LinearLayout.HORIZONTAL);
        bottom.setGravity(Gravity.CENTER_VERTICAL);
        bottom.setPadding(0, dp(10), 0, 0);

        String verStr = app.versionName.isEmpty() ? "sin versión" : ("v" + app.versionName);
        if (app.versionCode > 0) verStr += " (" + app.versionCode + ")";
        String metaStr = verStr + "  ·  " + CatalogManager.formatSize(app.sizeBytes);
        if (app.cached && app.sha256.length() >= 8) {
            metaStr += "\nsha256:" + app.sha256.substring(0, 12);
        }

        TextView tvMeta = new TextView(this);
        tvMeta.setText(metaStr);
        tvMeta.setTextColor(COL_MUTED);
        tvMeta.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        tvMeta.setTypeface(Typeface.MONOSPACE);
        bottom.addView(tvMeta, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        if (app.localSideload) {
            Button btnDel = makeSmallActionButton("DELETE", COL_RED);
            btnDel.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    CatalogManager.getInstance(MainActivity.this).removeLocalApk(app.id);
                    MipBridgeService.appendLog(MainActivity.this, "APK local eliminado: " + app.name);
                    rebuildCatalogCards();
                }
            });
            bottom.addView(btnDel);
        } else {
            boolean busy = downloadingIds.contains(app.id);
            String label = busy ? "DOWNLOADING..." : (app.cached ? "RE-CACHE" : "CACHE APK");
            int color = busy ? COL_MUTED : (app.cached ? COL_JADE : COL_CYAN);
            Button btnCache = makeSmallActionButton(label, color);
            btnCache.setEnabled(!busy);
            btnCache.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    onCacheApkClicked(app);
                }
            });
            bottom.addView(btnCache);
        }

        card.addView(bottom);
        return card;
    }

    private void onToggleBridgeClicked() {
        if (MipBridgeService.running) {
            Intent stop = new Intent(this, MipBridgeService.class);
            stop.setAction(MipBridgeService.ACTION_STOP);
            startService(stop);
            return;
        }
        if (ensureRuntimePermissions()) {
            startBridgeServiceNow();
        } else {
            pendingStartBridge = true;
        }
    }

    private boolean ensureRuntimePermissions() {
        List<String> missing = new ArrayList<String>();
        if (Build.VERSION.SDK_INT >= 31) {
            if (checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
                missing.add(Manifest.permission.BLUETOOTH_CONNECT);
            }
            if (checkSelfPermission(Manifest.permission.BLUETOOTH_SCAN) != PackageManager.PERMISSION_GRANTED) {
                missing.add(Manifest.permission.BLUETOOTH_SCAN);
            }
        }
        if (Build.VERSION.SDK_INT >= 33) {
            if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                missing.add(Manifest.permission.POST_NOTIFICATIONS);
            }
        }
        if (missing.isEmpty()) {
            return true;
        }
        requestPermissions(missing.toArray(new String[0]), REQ_PERMISSIONS);
        return false;
    }

    private void startBridgeServiceNow() {
        Intent start = new Intent(this, MipBridgeService.class);
        start.setAction(MipBridgeService.ACTION_START);
        if (Build.VERSION.SDK_INT >= 26) {
            startForegroundService(start);
        } else {
            startService(start);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode != REQ_PERMISSIONS) return;

        boolean btConnectOk = Build.VERSION.SDK_INT < 31 ||
                checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED;

        if (btConnectOk && pendingStartBridge) {
            pendingStartBridge = false;
            startBridgeServiceNow();
        } else if (!btConnectOk) {
            pendingStartBridge = false;
            MipBridgeService.appendLog(this, "Permiso BLUETOOTH_CONNECT requerido para el puente MIP");
            Toast.makeText(this, "Concede permiso de dispositivos cercanos (Bluetooth)", Toast.LENGTH_LONG).show();
        }
    }

    private void onSyncGitHubClicked() {
        if (syncing) return;
        syncing = true;
        btnSync.setText("SYNCING...");
        btnSync.setEnabled(false);

        ioPool.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    CatalogManager.getInstance(MainActivity.this).syncFromGitHub(new CatalogManager.LogCallback() {
                        @Override
                        public void onLog(String message) {
                            MipBridgeService.appendLog(MainActivity.this, message);
                        }
                    });
                } catch (final Exception e) {
                    MipBridgeService.appendLog(MainActivity.this, "Error SYNC: " + e.getMessage());
                } finally {
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            syncing = false;
                            btnSync.setText("SYNC GITHUB");
                            btnSync.setEnabled(true);
                            rebuildCatalogCards();
                            refreshLiveState();
                        }
                    });
                }
            }
        });
    }

    private void onUpdateCompanionClicked() {
        if (checkingUpdate) return;
        checkingUpdate = true;
        btnUpdate.setText("CHECKING...");
        btnUpdate.setEnabled(false);

        ioPool.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    final SelfUpdater.UpdateInfo info = SelfUpdater.fetchLatest();
                    if (info == null) {
                        MipBridgeService.appendLog(MainActivity.this, "Sin APK de Companion en el último release");
                        return;
                    }
                    final java.io.File apk = SelfUpdater.download(MainActivity.this, info, new CatalogManager.LogCallback() {
                        @Override
                        public void onLog(String message) {
                            MipBridgeService.appendLog(MainActivity.this, message);
                        }
                    });
                    final String valErr = SelfUpdater.validate(MainActivity.this, apk);
                    if (SelfUpdater.UP_TO_DATE.equals(valErr)) {
                        final String msg = "Companion ya está actualizado (v" + CatalogManager.COMPANION_VERSION + ")";
                        MipBridgeService.appendLog(MainActivity.this, msg);
                        runOnUiThread(new Runnable() {
                            @Override
                            public void run() {
                                Toast.makeText(MainActivity.this, msg, Toast.LENGTH_SHORT).show();
                            }
                        });
                        return;
                    }
                    if (valErr != null) {
                        MipBridgeService.appendLog(MainActivity.this, "Update rechazado: " + valErr);
                        return;
                    }
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            if (Build.VERSION.SDK_INT >= 26 && !getPackageManager().canRequestPackageInstalls()) {
                                Toast.makeText(MainActivity.this,
                                        "Permite 'Instalar apps desconocidas' y vuelve a pulsar UPDATE",
                                        Toast.LENGTH_LONG).show();
                                try {
                                    Intent perm = new Intent(
                                            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                            Uri.parse("package:" + getPackageName()));
                                    startActivity(perm);
                                } catch (Exception e) {
                                    MipBridgeService.appendLog(MainActivity.this, "Error abriendo ajustes: " + e.getMessage());
                                }
                                return;
                            }
                            ioPool.execute(new Runnable() {
                                @Override
                                public void run() {
                                    try {
                                        SelfUpdater.install(MainActivity.this, apk);
                                        MipBridgeService.appendLog(MainActivity.this, "Instalador lanzado (" + info.tag + ")");
                                    } catch (Exception e) {
                                        MipBridgeService.appendLog(MainActivity.this, "Error lanzando instalador: " + e.getMessage());
                                    }
                                }
                            });
                        }
                    });
                } catch (Exception e) {
                    MipBridgeService.appendLog(MainActivity.this, "Error UPDATE: " + e.getMessage());
                } finally {
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            checkingUpdate = false;
                            btnUpdate.setText("UPDATE");
                            btnUpdate.setEnabled(true);
                            refreshLiveState();
                        }
                    });
                }
            }
        });
    }

    @Override
    @SuppressWarnings("deprecation")
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        if (intent != null && SelfUpdater.ACTION_INSTALL_STATUS.equals(intent.getAction())) {
            int status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, -999);
            if (status == PackageInstaller.STATUS_PENDING_USER_ACTION) {
                Intent confirm;
                if (Build.VERSION.SDK_INT >= 33) {
                    confirm = intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent.class);
                } else {
                    confirm = intent.getParcelableExtra(Intent.EXTRA_INTENT);
                }
                if (confirm != null) {
                    confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    try {
                        startActivity(confirm);
                    } catch (Exception e) {
                        MipBridgeService.appendLog(this, "Error confirmando instalación: " + e.getMessage());
                    }
                }
            } else if (status == PackageInstaller.STATUS_SUCCESS) {
                MipBridgeService.appendLog(this, "Companion actualizado correctamente");
            } else {
                String msg = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE);
                MipBridgeService.appendLog(this, "Instalación fallida: " + (msg != null ? msg : ("status " + status)));
            }
            refreshLiveState();
        }
    }

    private void onCacheApkClicked(final CatalogManager.AppEntry app) {
        if (downloadingIds.contains(app.id)) return;
        downloadingIds.add(app.id);
        rebuildCatalogCards();

        ioPool.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    CatalogManager cm = CatalogManager.getInstance(MainActivity.this);
                    if (app.downloadUrl == null || app.downloadUrl.isEmpty()) {
                        cm.syncFromGitHub(new CatalogManager.LogCallback() {
                            @Override
                            public void onLog(String message) {
                                MipBridgeService.appendLog(MainActivity.this, message);
                            }
                        });
                    }
                    cm.downloadApk(app.id, new CatalogManager.LogCallback() {
                        @Override
                        public void onLog(String message) {
                            MipBridgeService.appendLog(MainActivity.this, message);
                        }
                    });
                } catch (final Exception e) {
                    MipBridgeService.appendLog(MainActivity.this, "Error descargando " + app.id + ": " + e.getMessage());
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            Toast.makeText(MainActivity.this, e.getMessage(), Toast.LENGTH_LONG).show();
                        }
                    });
                } finally {
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            downloadingIds.remove(app.id);
                            rebuildCatalogCards();
                            refreshLiveState();
                        }
                    });
                }
            }
        });
    }

    private void onPickLocalApkClicked() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        intent.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{
                "application/vnd.android.package-archive",
                "application/octet-stream"
        });
        try {
            startActivityForResult(intent, REQ_PICK_APK);
        } catch (Exception e) {
            Toast.makeText(this, "No se pudo abrir el selector de archivos", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_PICK_APK && resultCode == RESULT_OK && data != null) {
            final Uri uri = data.getData();
            if (uri == null) return;
            ioPool.execute(new Runnable() {
                @Override
                public void run() {
                    try {
                        final CatalogManager.AppEntry imported = CatalogManager.getInstance(MainActivity.this)
                                .importLocalApk(uri, new CatalogManager.LogCallback() {
                                    @Override
                                    public void onLog(String message) {
                                        MipBridgeService.appendLog(MainActivity.this, message);
                                    }
                                });
                        runOnUiThread(new Runnable() {
                            @Override
                            public void run() {
                                Toast.makeText(MainActivity.this,
                                        "Importado: " + imported.name, Toast.LENGTH_SHORT).show();
                                rebuildCatalogCards();
                                refreshLiveState();
                            }
                        });
                    } catch (final Exception e) {
                        MipBridgeService.appendLog(MainActivity.this, "Error importando APK: " + e.getMessage());
                        runOnUiThread(new Runnable() {
                            @Override
                            public void run() {
                                Toast.makeText(MainActivity.this, e.getMessage(), Toast.LENGTH_LONG).show();
                            }
                        });
                    }
                }
            });
        }
    }

    private void showCatalogUrlDialog() {
        final CatalogManager cm = CatalogManager.getInstance(this);
        final EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        input.setText(cm.getCatalogUrl());
        input.setTextColor(COL_TEXT);
        input.setHintTextColor(COL_MUTED);
        input.setSingleLine(false);
        input.setPadding(dp(16), dp(12), dp(16), dp(12));

        AlertDialog.Builder b = new AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert);
        b.setTitle("Catalog JSON URL");
        b.setView(input);
        b.setPositiveButton("Guardar", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                cm.setCatalogUrl(input.getText().toString());
                MipBridgeService.appendLog(MainActivity.this, "URL de catálogo actualizada: " + cm.getCatalogUrl());
                onSyncGitHubClicked();
            }
        });
        b.setNeutralButton("Default", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                cm.setCatalogUrl(CatalogManager.DEFAULT_CATALOG_URL);
                MipBridgeService.appendLog(MainActivity.this, "URL restaurada a default");
            }
        });
        b.setNegativeButton("Cancelar", null);
        b.show();
    }

    private LinearLayout makeCard(int bgColor, int strokeColor) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(makeRoundedBg(bgColor, strokeColor, dp(12)));
        card.setPadding(dp(14), dp(13), dp(14), dp(13));
        return card;
    }

    private Button makePillButton(String text, int bgColor, int txtColor) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextColor(txtColor);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        b.setTypeface(Typeface.SANS_SERIF, Typeface.BOLD);
        b.setAllCaps(true);
        b.setBackground(makeRoundedBg(bgColor, bgColor, dp(8)));
        b.setPadding(dp(14), dp(8), dp(14), dp(8));
        b.setMinHeight(dp(38));
        b.setMinimumHeight(dp(38));
        return b;
    }

    private Button makeOutlineButton(String text, int accentColor) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextColor(accentColor);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        b.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        b.setAllCaps(true);
        b.setBackground(makeRoundedBg(COL_CARD, accentColor, dp(8)));
        b.setPadding(dp(8), dp(6), dp(8), dp(6));
        return b;
    }

    private Button makeSmallActionButton(String text, int accentColor) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextColor(accentColor);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        b.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        b.setAllCaps(true);
        b.setBackground(makeRoundedBg(0xFF080D15, accentColor, dp(8)));
        b.setPadding(dp(12), dp(6), dp(12), dp(6));
        b.setMinHeight(dp(34));
        b.setMinimumHeight(dp(34));
        return b;
    }

    private GradientDrawable makeRoundedBg(int fillColor, int strokeColor, int radiusPx) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fillColor);
        d.setCornerRadius(radiusPx);
        d.setStroke(dp(1), strokeColor);
        return d;
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
