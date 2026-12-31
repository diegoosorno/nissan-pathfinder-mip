package com.pathfinder.dashboardr52;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.Locale;

/**
 * Vista 1 — Tablero Analógico (Clásica):
 *  - Tacómetro analógico (0..8 x1000 RPM, zona roja 6500 RPM) a la izquierda
 *  - Columna central compacta (marcha, odómetro, autonomía DTE, Eco Score, testigos)
 *  - Velocímetro analógico (0..260 km/h) a la derecha
 *  - Barra inferior con 2 medidores analógicos de temperatura (refrigerante C–H, aceite C–H)
 *    y cuadrícula 2×2 de telemetría (presión aceite, acelerador, volante y consumo).
 */
public class AnalogClusterView extends LinearLayout implements ClusterSkin {

    private final AnalogGaugeView rpmGauge;
    private final AnalogGaugeView speedGauge;

    // Columna central
    private final LinearLayout centerCol;
    private final TextView lblGear;
    private final TextView lblOdo;
    private final TextView lblDte;
    private final TextView lblEco;
    private final TextView tvGear;
    private final TextView tvGearRaw;
    private final TextView tvOdo;
    private final TextView tvDte;
    private final TextView tvEco;
    private final TextView tvBadges;

    // Barra inferior: 2 relojes analógicos de temperatura (Refrig., Aceite) + 4 métricas (2x2)
    private final LinearLayout bottomBar;
    private final MiniAnalogGaugeView coolantGauge;
    private final MiniAnalogGaugeView oilTempGauge;
    private final TextView[] cardTitle = new TextView[4];
    private final TextView[] cardValue = new TextView[4];
    private final LinearLayout[] cards = new LinearLayout[4];

    private boolean nightMode = true;

    public AnalogClusterView(Context ctx) {
        super(ctx);
        setOrientation(VERTICAL);

        // Fila superior: Tacómetro (izq) + Columna central + Velocímetro 0..260 km/h (der)
        LinearLayout topRow = new LinearLayout(ctx);
        topRow.setOrientation(HORIZONTAL);
        topRow.setPadding(6, 2, 6, 2);

        rpmGauge = new AnalogGaugeView(
                ctx, "TACÓMETRO", "x1000 RPM",
                0f, 8000f, 1000f, 2, 6500f, 1000f, "%.0f");
        topRow.addView(rpmGauge, new LayoutParams(0, LayoutParams.FILL_PARENT, 1.0f));

        // Columna central (compacta para 800x480)
        centerCol = new LinearLayout(ctx);
        centerCol.setOrientation(VERTICAL);
        centerCol.setGravity(Gravity.CENTER);
        centerCol.setPadding(3, 2, 3, 2);

        lblGear = makeSmallLabel(ctx, I18n.t("MARCHA", "GEAR"));
        tvGear = new TextView(ctx);
        tvGear.setGravity(Gravity.CENTER);
        tvGear.setTextSize(26f);
        tvGear.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        tvGear.setText("--");

        tvGearRaw = new TextView(ctx);
        tvGearRaw.setGravity(Gravity.CENTER);
        tvGearRaw.setTextSize(9f);
        tvGearRaw.setTypeface(Typeface.MONOSPACE);
        tvGearRaw.setTextColor(Color.rgb(122, 138, 158));
        tvGearRaw.setText("");

        lblOdo = makeSmallLabel(ctx, I18n.t("ODÓMETRO", "ODOMETER"));
        tvOdo = makeCenterValue(ctx, "--- km");

        lblDte = makeSmallLabel(ctx, I18n.t("AUTONOMÍA", "RANGE"));
        tvDte = makeCenterValue(ctx, "--- km");

        lblEco = makeSmallLabel(ctx, "ECO SCORE");
        tvEco = makeCenterValue(ctx, "---");

        tvBadges = new TextView(ctx);
        tvBadges.setGravity(Gravity.CENTER);
        tvBadges.setTextSize(10.5f);
        tvBadges.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
        tvBadges.setPadding(2, 5, 2, 0);
        tvBadges.setText("");

        centerCol.addView(lblGear);
        centerCol.addView(tvGear);
        centerCol.addView(tvGearRaw);
        centerCol.addView(lblOdo);
        centerCol.addView(tvOdo);
        centerCol.addView(lblDte);
        centerCol.addView(tvDte);
        centerCol.addView(lblEco);
        centerCol.addView(tvEco);
        centerCol.addView(tvBadges);

        topRow.addView(centerCol, new LayoutParams(116, LayoutParams.FILL_PARENT));

        speedGauge = new AnalogGaugeView(
                ctx, "VELOCIDAD", "km/h",
                0f, 260f, 20f, 2, 220f, 1f, "%.0f");
        topRow.addView(speedGauge, new LayoutParams(0, LayoutParams.FILL_PARENT, 1.0f));

        addView(topRow, new LayoutParams(LayoutParams.FILL_PARENT, 0, 1.0f));

        // Separador horizontal Horizon
        View topRule = new View(ctx);
        topRule.setBackgroundColor(Color.argb(110, 48, 68, 92));
        addView(topRule, new LayoutParams(LayoutParams.FILL_PARENT, 1));

        // Fila inferior (108 px): 2 medidores analógicos de temperatura + cuadrícula 2x2 de telemetría
        bottomBar = new LinearLayout(ctx);
        bottomBar.setOrientation(HORIZONTAL);
        bottomBar.setPadding(6, 3, 6, 3);

        coolantGauge = new MiniAnalogGaugeView(
                ctx, I18n.t("REFRIG.", "COOLANT"),
                "C", "90", "H", 50f, 130f, 100f, 108f, true);
        oilTempGauge = new MiniAnalogGaugeView(
                ctx, I18n.t("ACEITE °C", "OIL TEMP"),
                "C", "100", "H", 50f, 150f, 112f, 122f, true);

        bottomBar.addView(coolantGauge, new LayoutParams(0, LayoutParams.FILL_PARENT, 1.0f));
        bottomBar.addView(makeVertSep(ctx));
        bottomBar.addView(oilTempGauge, new LayoutParams(0, LayoutParams.FILL_PARENT, 1.0f));
        bottomBar.addView(makeVertSep(ctx));

        // Cuadrícula 2x2 a la derecha para Presión aceite, Acelerador, Volante y Consumo
        LinearLayout rightGrid = new LinearLayout(ctx);
        rightGrid.setOrientation(VERTICAL);

        String[] titles = new String[] {
            "PRES. ACEITE", "ACELERADOR", "VOLANTE", "CONSUMO"
        };

        for (int row = 0; row < 2; row++) {
            if (row == 1) {
                View hSep = new View(ctx);
                hSep.setBackgroundColor(Color.argb(80, 48, 68, 92));
                LayoutParams hLp = new LayoutParams(LayoutParams.FILL_PARENT, 1);
                hLp.setMargins(6, 0, 6, 0);
                rightGrid.addView(hSep, hLp);
            }
            LinearLayout rLay = new LinearLayout(ctx);
            rLay.setOrientation(HORIZONTAL);
            for (int col = 0; col < 2; col++) {
                int idx = row * 2 + col;
                if (col == 1) {
                    rLay.addView(makeVertSep(ctx));
                }
                LinearLayout card = new LinearLayout(ctx);
                card.setOrientation(VERTICAL);
                card.setGravity(Gravity.CENTER);
                card.setPadding(4, 1, 4, 1);

                TextView t = new TextView(ctx);
                t.setGravity(Gravity.CENTER);
                t.setSingleLine(true);
                t.setTextSize(9.5f);
                t.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
                t.setText(titles[idx]);

                TextView v = new TextView(ctx);
                v.setGravity(Gravity.CENTER);
                v.setSingleLine(true);
                v.setTextSize(14f);
                v.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
                v.setText("---");

                card.addView(t);
                card.addView(v);

                rLay.addView(card, new LayoutParams(0, LayoutParams.FILL_PARENT, 1.0f));
                cards[idx] = card;
                cardTitle[idx] = t;
                cardValue[idx] = v;
            }
            rightGrid.addView(rLay, new LayoutParams(LayoutParams.FILL_PARENT, 0, 1.0f));
        }

        bottomBar.addView(rightGrid, new LayoutParams(0, LayoutParams.FILL_PARENT, 2.2f));
        addView(bottomBar, new LayoutParams(LayoutParams.FILL_PARENT, 108));

        refreshLanguage();
        applyTheme();
    }

    private View makeVertSep(Context ctx) {
        View sep = new View(ctx);
        sep.setBackgroundColor(Color.argb(85, 48, 68, 92));
        LayoutParams sepLp = new LayoutParams(1, LayoutParams.FILL_PARENT);
        sepLp.setMargins(0, 8, 0, 8);
        sep.setLayoutParams(sepLp);
        return sep;
    }

    @Override
    public View getView() {
        return this;
    }

    @Override
    public String getButtonLabel() {
        return I18n.t("CLÁSICA", "CLASSIC");
    }

    @Override
    public void refreshLanguage() {
        rpmGauge.setTitle(I18n.t("TACÓMETRO", "TACHOMETER"));
        speedGauge.setTitle(I18n.t("VELOCIDAD", "SPEED"));
        lblGear.setText(I18n.t("MARCHA", "GEAR"));
        lblOdo.setText(I18n.t("ODÓMETRO", "ODOMETER"));
        lblDte.setText(I18n.t("AUTONOMÍA", "RANGE"));
        lblEco.setText("ECO SCORE");
        coolantGauge.setTitle(I18n.t("REFRIG.", "COOLANT"));
        oilTempGauge.setTitle(I18n.t("ACEITE °C", "OIL TEMP"));
        cardTitle[0].setText(I18n.t("PRES. ACEITE", "OIL PRESS."));
        cardTitle[1].setText(I18n.t("ACELERADOR", "THROTTLE"));
        cardTitle[2].setText(I18n.t("VOLANTE", "STEERING"));
        cardTitle[3].setText(I18n.t("CONSUMO", "FUEL ECON"));
    }

    private TextView makeSmallLabel(Context ctx, String text) {
        TextView tv = new TextView(ctx);
        tv.setGravity(Gravity.CENTER);
        tv.setTextSize(9f);
        tv.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        tv.setTextColor(Color.rgb(138, 152, 170));
        tv.setPadding(0, 4, 0, 0);
        tv.setText(text);
        return tv;
    }

    private TextView makeCenterValue(Context ctx, String text) {
        TextView tv = new TextView(ctx);
        tv.setGravity(Gravity.CENTER);
        tv.setTextSize(12.5f);
        tv.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
        tv.setText(text);
        return tv;
    }

    @Override
    public void setNightMode(boolean night) {
        if (this.nightMode != night) {
            this.nightMode = night;
            applyTheme();
        }
    }

    private void applyTheme() {
        setBackgroundColor(nightMode ? Color.rgb(5, 7, 11) : Color.rgb(237, 241, 246));
        rpmGauge.setNightMode(nightMode);
        speedGauge.setNightMode(nightMode);
        coolantGauge.setNightMode(nightMode);
        oilTempGauge.setNightMode(nightMode);

        int mainTxt = nightMode ? Color.rgb(242, 247, 255) : Color.rgb(16, 24, 34);
        int titleCl = nightMode ? Color.rgb(118, 140, 166) : Color.rgb(88, 102, 120);

        tvGear.setTextColor(nightMode ? Color.rgb(232, 126, 58) : Color.rgb(198, 92, 30)); // Cobre Akatsuki
        tvOdo.setTextColor(mainTxt);
        tvDte.setTextColor(mainTxt);
        tvEco.setTextColor(nightMode ? Color.rgb(56, 214, 132) : Color.rgb(24, 152, 84));

        for (int i = 0; i < 4; i++) {
            cards[i].setBackgroundColor(Color.TRANSPARENT);
            cardTitle[i].setTextColor(titleCl);
            cardValue[i].setTextColor(mainTxt);
        }
    }

    @Override
    public void updateFromSensors(CanSensors s) {
        // Tacómetro (izquierda): CAN (13) con respaldo POWER/TORQUE si 13 no responde
        boolean hasRpm = s.hasEffectiveRpm();
        float rpm = s.getEffectiveRpm();
        String rpmNote = "";
        if (s.hasValue(CanSensors.TYPE_EFFECTIVE_TORQUE)) {
            rpmNote = String.format(Locale.US, "%.0f N·m", s.getValue(CanSensors.TYPE_EFFECTIVE_TORQUE, 0f));
        } else if (s.isRpmDerived()) {
            rpmNote = "EST";
        }
        rpmGauge.setValue(rpm, hasRpm, rpmNote);

        // Velocímetro (derecha): prioriza CAN (17); si no hay CAN pero hay GPS, muestra nota GPS
        boolean hasCanSpeed = s.hasValue(CanSensors.TYPE_VEHICLE_SPEED);
        float speed = s.getValue(CanSensors.TYPE_VEHICLE_SPEED, 0f);
        String speedNote = "";
        if (!hasCanSpeed && s.hasGps) {
            speed = s.gpsSpeedKmh;
            hasCanSpeed = true;
            speedNote = "GPS";
        } else if (s.hasGps) {
            speedNote = String.format(Locale.US, "GPS %.0f", s.gpsSpeedKmh);
        }
        speedGauge.setValue(speed, hasCanSpeed, speedNote);

        // Columna central: marcha, odómetro, autonomía DTE, Eco Score
        if (s.hasValue(CanSensors.TYPE_GEAR_POSITION)) {
            float rawGear = s.getValue(CanSensors.TYPE_GEAR_POSITION, 0f);
            tvGear.setText(CanSensors.formatGear(rawGear));
            tvGearRaw.setText(String.format(Locale.US, "CAN:%d", Math.round(rawGear)));
        } else {
            tvGear.setText("--");
            tvGearRaw.setText("");
        }

        if (s.hasValue(CanSensors.TYPE_DISTANCETOTALIZER)) {
            tvOdo.setText(String.format(Locale.US, "%.0f km", s.getValue(CanSensors.TYPE_DISTANCETOTALIZER, 0f)));
        } else {
            tvOdo.setText("--- km");
        }

        boolean fuelLow = s.isFuelLow();
        int normalDteColor = nightMode ? Color.rgb(240, 246, 252) : Color.rgb(20, 26, 36);
        if (s.hasValue(CanSensors.TYPE_DISTANCE_TO_EMPTY)) {
            float dte = s.getValue(CanSensors.TYPE_DISTANCE_TO_EMPTY, 0f);
            if (fuelLow) {
                tvDte.setText(dte > 0f && dte < 6553.0f
                        ? String.format(Locale.US, "%.0f km", dte)
                        : I18n.t("BAJO", "LOW"));
                tvDte.setTextColor(Color.rgb(255, 84, 56));
            } else if (dte >= 6553.0f) {
                tvDte.setText("--- km");
                tvDte.setTextColor(normalDteColor);
            } else {
                tvDte.setText(String.format(Locale.US, "%.0f km", dte));
                tvDte.setTextColor(normalDteColor);
            }
        } else {
            tvDte.setText("--- km");
            tvDte.setTextColor(normalDteColor);
        }

        if (s.hasValue(CanSensors.TYPE_ECO_MODE)) {
            tvEco.setText(String.format(Locale.US, "%.0f/100", s.getValue(CanSensors.TYPE_ECO_MODE, 0f)));
        } else {
            tvEco.setText("---");
        }

        // Testigos rápidos (Freno de mano / Reserva / Faros)
        StringBuilder b = new StringBuilder();
        if (s.isHandBrakeOn()) {
            b.append("[PARK] ");
        }
        if (fuelLow) {
            b.append("[FUEL] ");
        }
        if (s.isHeadlightsOn()) {
            b.append(I18n.t("[LUZ]", "[LIGHTS]"));
        }
        tvBadges.setText(b.toString().trim());
        tvBadges.setTextColor(b.indexOf("PARK") >= 0 || b.indexOf("FUEL") >= 0
                ? Color.rgb(255, 92, 62)
                : (nightMode ? Color.rgb(98, 206, 255) : Color.rgb(0, 114, 158)));

        // Reloj analógico 1: Refrigerante (°C)
        if (s.hasValue(CanSensors.TYPE_ENGINE_COOLANT_TEMPERATURE)) {
            float c = s.getValue(CanSensors.TYPE_ENGINE_COOLANT_TEMPERATURE, 0f);
            coolantGauge.setValue(c, true, String.format(Locale.US, "%.0f °C", c), c >= 108f);
        } else {
            coolantGauge.setValue(50f, false, "--- °C", false);
        }

        // Reloj analógico 2: Temperatura aceite (°C)
        if (s.hasValue(CanSensors.TYPE_ENGINE_OIL_TEMPERATURE)) {
            float o = s.getValue(CanSensors.TYPE_ENGINE_OIL_TEMPERATURE, 0f);
            oilTempGauge.setValue(o, true, String.format(Locale.US, "%.0f °C", o), o >= 122f);
        } else {
            oilTempGauge.setValue(50f, false, "--- °C", false);
        }

        rpmGauge.tickAnimation();
        speedGauge.tickAnimation();
        coolantGauge.tickAnimation();
        oilTempGauge.tickAnimation();

        int normalColor = nightMode ? Color.rgb(240, 246, 252) : Color.rgb(20, 26, 36);

        // Tarjeta 0: Presión de aceite (MPa -> PSI)
        if (s.hasValue(CanSensors.TYPE_ENGINE_OIL_PRESSURE)) {
            float mpa = s.getValue(CanSensors.TYPE_ENGINE_OIL_PRESSURE, 0f);
            float psi = mpa * 145.04f;
            cardValue[0].setText(String.format(Locale.US, "%.0f PSI", psi));
            if (psi < 10f && rpm > 900f) cardValue[0].setTextColor(Color.rgb(255, 68, 56));
            else cardValue[0].setTextColor(nightMode ? Color.rgb(112, 212, 255) : Color.rgb(0, 114, 158));
        } else {
            cardValue[0].setText("--- PSI");
            cardValue[0].setTextColor(normalColor);
        }

        // Tarjeta 1: Pedal acelerador (%)
        if (s.hasValue(CanSensors.TYPE_ACCELERATOR_PEDAL_POSITION)) {
            float acc = s.getValue(CanSensors.TYPE_ACCELERATOR_PEDAL_POSITION, 0f);
            if (acc > 100f) acc = 100f;
            cardValue[1].setText(String.format(Locale.US, "%.0f %%", acc));
            cardValue[1].setTextColor(acc > 70f ? Color.rgb(255, 152, 48) : normalColor);
        } else {
            cardValue[1].setText("--- %");
            cardValue[1].setTextColor(normalColor);
        }

        // Tarjeta 2: Ángulo volante (°) — Nissan CAN: positivo = Derecha, negativo = Izquierda
        if (s.hasValue(CanSensors.TYPE_STEERING_ANGLE)) {
            float ang = s.getValue(CanSensors.TYPE_STEERING_ANGLE, 0f);
            String dir = ang > 2f ? I18n.t("D", "R") : (ang < -2f ? I18n.t("I", "L") : "");
            cardValue[2].setText(String.format(Locale.US, "%.0f° %s", Math.abs(ang), dir).trim());
            cardValue[2].setTextColor(normalColor);
        } else {
            cardValue[2].setText("---°");
            cardValue[2].setTextColor(normalColor);
        }

        // Tarjeta 3: Consumo (promedio o instantáneo km/L)
        if (s.hasValue(CanSensors.TYPE_AVERAGE_OF_FUEL_CONSUMPTION)) {
            float avg = s.getValue(CanSensors.TYPE_AVERAGE_OF_FUEL_CONSUMPTION, 0f);
            if (avg > 0f && avg < 400f) {
                cardValue[3].setText(String.format(Locale.US, "%.1f km/L", avg));
            } else {
                cardValue[3].setText("--- km/L");
            }
            cardValue[3].setTextColor(nightMode ? Color.rgb(88, 224, 134) : Color.rgb(18, 128, 66));
        } else if (s.hasValue(CanSensors.TYPE_MOMENT_FUEL_CONSUMPTION)) {
            float mom = s.getValue(CanSensors.TYPE_MOMENT_FUEL_CONSUMPTION, 0f);
            cardValue[3].setText(String.format(Locale.US, "%.1f km/L", mom));
            cardValue[3].setTextColor(nightMode ? Color.rgb(88, 224, 134) : Color.rgb(18, 128, 66));
        } else {
            cardValue[3].setText("--- km/L");
            cardValue[3].setTextColor(normalColor);
        }
    }
}
