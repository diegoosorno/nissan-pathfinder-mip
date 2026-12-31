package com.pathfinder.dashboardr52;

import android.content.ContentResolver;
import android.content.Context;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.Locale;

/**
 * Vista 3 — Raw Data y Diagnóstico:
 *  - Selector Modo Demo (para pruebas sin motor encendido), Tema (Auto / Noche / Día)
 *    y recarga de Factory Specs
 *  - Subfiltros: [42 CAN], [SOLO ACTIVAS], [FACTORY SPECS], [ACERCA DE / ABOUT]
 *  - Consulta en solo lectura de content://com.ygomi.FactoryConfigProvider/factoryConfig18/19/30/31.
 */
public class TechInfoView extends LinearLayout {

    public interface ActionsListener {
        void onToggleDemo();
        void onCycleTheme();
    }

    private static final int FILTER_ALL_CAN  = 0;
    private static final int FILTER_ACTIVE   = 1;
    private static final int FILTER_FACTORY  = 2;
    private static final int FILTER_ABOUT    = 3;

    private final ActionsListener listener;
    private final Button btnDemo;
    private final Button btnTheme;
    private final Button btnRefresh;
    private final Button[] filterBtns = new Button[4];
    private final TextView tvSummary;
    private final TextView tvBody;

    private int activeFilter = FILTER_ALL_CAN;
    private boolean nightMode = true;
    private String cachedFactorySpecs = null;
    private CanSensors lastSensors = null;

    public TechInfoView(Context ctx, ActionsListener listener) {
        super(ctx);
        this.listener = listener;
        setOrientation(VERTICAL);
        setPadding(8, 6, 8, 6);

        // Barra superior de acciones rápidas (sin botón Term.apk)
        LinearLayout actionBar = new LinearLayout(ctx);
        actionBar.setOrientation(HORIZONTAL);

        btnDemo = makeActionButton(ctx, "DEMO: OFF", Color.rgb(24, 34, 48));
        btnDemo.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                if (TechInfoView.this.listener != null) {
                    TechInfoView.this.listener.onToggleDemo();
                }
            }
        });

        btnTheme = makeActionButton(ctx, "TEMA: AUTO", Color.rgb(24, 34, 48));
        btnTheme.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                if (TechInfoView.this.listener != null) {
                    TechInfoView.this.listener.onCycleTheme();
                }
            }
        });

        btnRefresh = makeActionButton(ctx, I18n.t("RELEER SPECS", "RELOAD SPECS"), Color.rgb(20, 62, 94));
        btnRefresh.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                cachedFactorySpecs = readFactorySpecs(getContext());
                if (activeFilter == FILTER_FACTORY) {
                    tvBody.setText(cachedFactorySpecs);
                }
            }
        });

        addRowBtn(actionBar, btnDemo, 1.0f);
        addRowBtn(actionBar, btnTheme, 1.0f);
        addRowBtn(actionBar, btnRefresh, 1.0f);
        addView(actionBar, new LayoutParams(LayoutParams.FILL_PARENT, 42));

        // Barra de subfiltros
        LinearLayout filterBar = new LinearLayout(ctx);
        filterBar.setOrientation(HORIZONTAL);
        filterBar.setPadding(0, 4, 0, 4);

        String[] labels = new String[] { "42 SEÑALES CAN", "SOLO ACTIVAS", "FACTORY SPECS", "ACERCA DE" };
        for (int i = 0; i < 4; i++) {
            final int idx = i;
            Button b = makeActionButton(ctx, labels[i], Color.rgb(36, 44, 58));
            b.setTextSize(11.5f);
            b.setOnClickListener(new OnClickListener() {
                @Override
                public void onClick(View v) {
                    activeFilter = idx;
                    styleFilterButtons();
                    if (lastSensors != null) {
                        refreshData(lastSensors);
                    }
                }
            });
            filterBtns[i] = b;
            addRowBtn(filterBar, b, 1.0f);
        }
        addView(filterBar, new LayoutParams(LayoutParams.FILL_PARENT, 38));

        // Resumen superior
        tvSummary = new TextView(ctx);
        tvSummary.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
        tvSummary.setTextSize(12f);
        tvSummary.setPadding(6, 3, 6, 4);
        addView(tvSummary, new LayoutParams(LayoutParams.FILL_PARENT, LayoutParams.WRAP_CONTENT));

        // Área scrollable monospace (compacta para caber en 1 sola línea en 800px)
        ScrollView scroll = new ScrollView(ctx);
        tvBody = new TextView(ctx);
        tvBody.setTypeface(Typeface.MONOSPACE);
        tvBody.setTextSize(10.5f);
        tvBody.setPadding(6, 4, 6, 12);
        scroll.addView(tvBody, new LayoutParams(LayoutParams.FILL_PARENT, LayoutParams.WRAP_CONTENT));
        addView(scroll, new LayoutParams(LayoutParams.FILL_PARENT, 0, 1.0f));

        styleFilterButtons();
        refreshLanguage();
        applyTheme();
    }

    public void refreshLanguage() {
        btnRefresh.setText(I18n.t("RELEER SPECS", "RELOAD SPECS"));
        filterBtns[0].setText(I18n.t("42 SEÑALES CAN", "42 CAN SIGNALS"));
        filterBtns[1].setText(I18n.t("SOLO ACTIVAS", "ACTIVE ONLY"));
        filterBtns[2].setText("FACTORY SPECS");
        filterBtns[3].setText(I18n.t("ACERCA DE", "ABOUT"));
    }

    private Button makeActionButton(Context ctx, String text, int bgColor) {
        Button b = new Button(ctx);
        b.setText(text);
        b.setTextSize(12f);
        b.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        b.setTextColor(Color.WHITE);
        b.setBackgroundColor(bgColor);
        b.setGravity(Gravity.CENTER);
        b.setPadding(4, 2, 4, 2);
        return b;
    }

    private void addRowBtn(LinearLayout row, Button b, float weight) {
        LayoutParams lp = new LayoutParams(0, LayoutParams.FILL_PARENT, weight);
        lp.setMargins(3, 0, 3, 0);
        row.addView(b, lp);
    }

    private void styleFilterButtons() {
        for (int i = 0; i < filterBtns.length; i++) {
            if (i == activeFilter) {
                filterBtns[i].setBackgroundColor(nightMode ? Color.rgb(212, 110, 44) : Color.rgb(198, 92, 30));
            } else {
                filterBtns[i].setBackgroundColor(nightMode ? Color.rgb(18, 25, 36) : Color.rgb(112, 126, 146));
            }
        }
    }

    public void setNightMode(boolean night) {
        if (this.nightMode != night) {
            this.nightMode = night;
            applyTheme();
            styleFilterButtons();
        }
    }

    private void applyTheme() {
        setBackgroundColor(nightMode ? Color.rgb(5, 7, 11) : Color.rgb(237, 241, 246));
        tvSummary.setBackgroundColor(nightMode ? Color.rgb(12, 18, 28) : Color.rgb(216, 224, 236));
        tvSummary.setTextColor(nightMode ? Color.rgb(56, 212, 255) : Color.rgb(0, 122, 162));
        tvBody.setBackgroundColor(nightMode ? Color.rgb(8, 12, 18) : Color.rgb(248, 250, 253));
        tvBody.setTextColor(nightMode ? Color.rgb(214, 228, 244) : Color.rgb(20, 28, 40));
    }

    public void updateButtonLabels(boolean demoOn, String themeLabel) {
        btnDemo.setText(demoOn ? "DEMO: ON" : "DEMO: OFF");
        btnDemo.setBackgroundColor(demoOn ? Color.rgb(212, 110, 44) : Color.rgb(24, 34, 48));
        btnTheme.setText(I18n.t("TEMA: ", "THEME: ") + themeLabel);
    }

    public void refreshData(CanSensors s) {
        if (s == null) return;
        this.lastSensors = s;

        tvSummary.setText(String.format(Locale.US,
                "%s: %d/42 | CAN: %d/42 | GPS: %s | %s: %s | %s",
                I18n.t("HAL", "HAL"), s.getRegisteredCount(), s.getActiveRealCount(),
                s.hasGps ? s.gpsProviderUsed : I18n.t("sin fix", "no fix"),
                I18n.t("Fuente", "Src"),
                s.isDemoMode() ? "DEMO" : "CAN",
                I18n.langCode()));

        if (activeFilter == FILTER_FACTORY) {
            if (cachedFactorySpecs == null) {
                cachedFactorySpecs = readFactorySpecs(getContext());
            }
            tvBody.setText(cachedFactorySpecs);
            return;
        }

        if (activeFilter == FILTER_ABOUT) {
            tvBody.setText(buildAboutText(s));
            return;
        }

        // Tabla compacta de 42 señales CAN (1 línea exacta por sensor en 800px)
        StringBuilder sb = new StringBuilder(3072);
        sb.append(I18n.t(
                "ID|EST|VALOR        |MIN..MAX     |EVTS|SEÑAL\n",
                "ID|ST |VALUE        |MIN..MAX     |EVTS|SIGNAL\n"));
        sb.append("--+---+-------------+-------------+----+----------------------------\n");

        int shown = 0;
        for (int i = 0; i < CanSensors.SPECS.length; i++) {
            CanSensors.Spec sp = CanSensors.SPECS[i];
            boolean hasReal = s.hasRealValue(sp.type);
            boolean hasAny  = s.hasValue(sp.type);
            if (activeFilter == FILTER_ACTIVE && !hasAny) {
                continue;
            }
            shown++;

            String est = hasReal ? "OK " : (s.isDemoMode() ? "SIM" : (s.isRegistered(sp.type) ? "REG" : "---"));
            String valStr;
            if (hasAny) {
                float v = s.getValue(sp.type, 0f);
                if (sp.type == CanSensors.TYPE_ENGINE_OIL_PRESSURE) {
                    valStr = String.format(Locale.US, "%.2fM/%.0fP", v, v * 145.04f);
                } else {
                    valStr = String.format(Locale.US, "%.2f %s", v, sp.unit);
                }
            } else {
                valStr = "---";
            }

            String rangeStr;
            if (hasReal) {
                rangeStr = String.format(Locale.US, "%.1f..%.1f", s.getMinObs(sp.type), s.getMaxObs(sp.type));
            } else {
                rangeStr = "-";
            }

            sb.append(String.format(Locale.US, "%2d|%3s|%-13s|%-13s|%4d|%s\n",
                    sp.type, est, truncate(valStr, 13), truncate(rangeStr, 13),
                    s.getEventCount(sp.type), truncate(sp.getLabel(), 28)));
        }

        if (shown == 0) {
            sb.append(I18n.t(
                    "\n(Aún no llegan eventos CAN reales; enciende motor o activa DEMO para probar.)\n",
                    "\n(No live CAN events yet; start engine or enable DEMO to preview.)\n"));
        }
        tvBody.setText(sb.toString());
    }

    private String buildAboutText(CanSensors s) {
        StringBuilder sb = new StringBuilder(1280);
        sb.append(I18n.t("=== ACERCA DE OPENIT5 DASH ===\n", "=== ABOUT OPENIT5 DASH ===\n"));
        sb.append(I18n.t("Aplicación / Versión    : ", "Application / Version   : "))
                .append("OpenIT5 Dash v2.4 (Multi-Skin Cluster)\n");
        sb.append(I18n.t("Paquete                 : ", "Package                 : "))
                .append("com.pathfinder.dashboardr52\n");
        sb.append(I18n.t("Idioma vehículo (Locale): ", "Vehicle Language        : "))
                .append(Locale.getDefault().toString())
                .append(" -> ").append(I18n.langCode()).append('\n');

        sb.append(I18n.t("\n=== DIAGNÓSTICO DE SENSORES ===\n", "\n=== SENSOR DIAGNOSTICS ===\n"));
        sb.append(String.format(Locale.US,
                I18n.t("Tacómetro RPM           : %.0f rpm (evts13=%d, fuente=%s)\n",
                       "Tachometer RPM          : %.0f rpm (evts13=%d, src=%s)\n"),
                s.getEffectiveRpm(),
                s.getEventCount(CanSensors.TYPE_ENGINE_RPM),
                s.getRpmSourceLabel()));
        sb.append(String.format(Locale.US,
                I18n.t("Faros / Iluminación     : %s (src=%s, dispMode=%d/%d, lst=%s, ui=%d)\n",
                       "Headlights / Illum.     : %s (src=%s, dispMode=%d/%d, lst=%s, ui=%d)\n"),
                s.isHeadlightsOn() ? "ON" : "OFF",
                s.getHeadlightsSource(),
                s.iviDisplayMode,
                s.iviDisplayModeEvents,
                s.displayListenerActive ? "OK" : "NO",
                s.uiNightMode));
        sb.append(String.format(Locale.US,
                I18n.t("Freno de mano / PKB     : %s (src=%s, evts45=%d, restr=%d/%d)\n",
                       "Parking Brake / PKB     : %s (src=%s, evts45=%d, restr=%d/%d)\n"),
                s.hasHandBrakeSignal() ? (s.isHandBrakeOn() ? "ON" : "OFF") : I18n.t("N/D", "N/A"),
                s.getHandBrakeSource(),
                s.getEventCount(CanSensors.TYPE_HAND_BRAKE),
                s.vehicleRestrictionState,
                s.restrictionEvents));

        sb.append(I18n.t("\n=== GPS NATIVO CLARION (LocationManager) ===\n", "\n=== CLARION NATIVE GPS (LocationManager) ===\n"));
        sb.append(I18n.t("Proveedores disponibles : ", "Available providers     : ")).append(s.gpsAllProviders).append('\n');
        sb.append(I18n.t("Proveedor en uso        : ", "Active provider         : ")).append(s.gpsProviderUsed).append('\n');
        if (s.hasGps) {
            sb.append(String.format(Locale.US, I18n.t("Latitud / Longitud      : %.6f, %.6f\n", "Latitude / Longitude    : %.6f, %.6f\n"), s.gpsLat, s.gpsLon));
            sb.append(String.format(Locale.US, I18n.t("Rumbo (bearing)         : %.1f°\n", "Bearing                 : %.1f°\n"), s.gpsBearing));
            String spdSrc = s.gpsSpeedDerived ? "ΔGPS" : I18n.t("nativo", "native");
            sb.append(String.format(Locale.US,
                    I18n.t("Velocidad GPS           : %.1f km/h (%s, fixes=%d)\n",
                           "GPS Speed               : %.1f km/h (%s, fixes=%d)\n"),
                    s.gpsSpeedKmh, spdSrc, s.gpsFixCount));
        } else {
            sb.append(I18n.t("Estado GPS              : Esperando posición del proveedor 'ivi'...\n",
                             "GPS Status              : Waiting for fix from 'ivi' provider...\n"));
        }

        sb.append(I18n.t("\n=== HARDWARE / HEAD UNIT ===\n", "\n=== HARDWARE / HEAD UNIT ===\n"));
        sb.append(I18n.t("Modelo / Producto       : ", "Model / Product         : ")).append(Build.MODEL).append(" / ").append(Build.PRODUCT).append('\n');
        sb.append("Android / SDK           : ").append(Build.VERSION.RELEASE).append(" (API ").append(Build.VERSION.SDK_INT).append(")\n");
        sb.append("ABI CPU                 : ").append(Build.CPU_ABI).append('\n');
        sb.append("Fingerprint             : ").append(Build.FINGERPRINT).append('\n');
        return sb.toString();
    }

    private String readFactorySpecs(Context ctx) {
        StringBuilder sb = new StringBuilder(2048);
        sb.append(I18n.t("=== FACTORY SPECS (solo lectura) ===\n", "=== FACTORY SPECS (read-only) ===\n"));
        String[] tables = new String[] {
            "factoryConfig31",
            "factoryConfig18",
            "factoryConfig19",
            "factoryConfig30",
            "systemproperty"
        };
        ContentResolver cr = ctx.getContentResolver();
        for (int t = 0; t < tables.length; t++) {
            String uriStr = "content://com.ygomi.FactoryConfigProvider/" + tables[t];
            sb.append("\n--- ").append(tables[t]).append(" ---\n");
            Cursor c = null;
            try {
                c = cr.query(Uri.parse(uriStr), null, null, null, null);
                if (c == null) {
                    sb.append(I18n.t("  (Cursor nulo — proveedor no disponible)\n", "  (Null cursor — provider unavailable)\n"));
                } else if (!c.moveToFirst()) {
                    sb.append(I18n.t("  (Tabla vacía)\n", "  (Empty table)\n"));
                } else {
                    int cols = c.getColumnCount();
                    int rows = 0;
                    do {
                        // Evita inundar con 180 filas vacías de factoryConfig30
                        StringBuilder line = new StringBuilder();
                        boolean skipZeroApp = false;
                        for (int k = 0; k < cols; k++) {
                            String colName = c.getColumnName(k);
                            String val = c.getString(k);
                            if (k > 0) line.append(" | ");
                            line.append(colName).append("=").append(val);
                            if ("factoryConfig30".equals(tables[t]) && "value".equals(colName) && "0".equals(val)) {
                                skipZeroApp = true;
                            }
                        }
                        if (!skipZeroApp || rows < 12) {
                            sb.append("  ").append(line.toString()).append('\n');
                        }
                        rows++;
                    } while (c.moveToNext());
                    sb.append(I18n.t("  [Total filas: ", "  [Total rows: ")).append(rows).append("]\n");
                }
            } catch (Exception e) {
                sb.append("  Error: ").append(e.getClass().getSimpleName()).append(": ").append(e.getMessage()).append('\n');
            } finally {
                if (c != null) {
                    try { c.close(); } catch (Exception ignored) {}
                }
            }
        }
        return sb.toString();
    }

    private static String truncate(String s, int max) {
        if (s == null) return "";
        return s.length() <= max ? s : s.substring(0, max);
    }
}
