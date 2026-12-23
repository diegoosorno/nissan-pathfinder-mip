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
 * Vista 1 — Tablero Analógico:
 *  - Velocímetro analógico (0..240 km/h) a la izquierda
 *  - Columna central compacta (marcha, odómetro, autonomía DTE, Eco Score, testigos)
 *  - Tacómetro analógico (0..8 x1000 RPM, zona roja 6500 RPM) a la derecha
 *  - Barra inferior con 6 métricas críticas en vivo (refrigerante, aceite, presión,
 *    acelerador, ángulo de volante y consumo).
 */
public class AnalogClusterView extends LinearLayout {

    private final AnalogGaugeView speedGauge;
    private final AnalogGaugeView rpmGauge;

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

    // Barra inferior de 6 tarjetas
    private final LinearLayout bottomBar;
    private final TextView[] cardTitle = new TextView[6];
    private final TextView[] cardValue = new TextView[6];
    private final LinearLayout[] cards = new LinearLayout[6];

    private boolean nightMode = true;

    public AnalogClusterView(Context ctx) {
        super(ctx);
        setOrientation(VERTICAL);

        // Fila superior: Velocímetro + Columna central + Tacómetro
        LinearLayout topRow = new LinearLayout(ctx);
        topRow.setOrientation(HORIZONTAL);
        topRow.setPadding(6, 4, 6, 2);

        speedGauge = new AnalogGaugeView(
                ctx, "VELOCIDAD", "km/h",
                0f, 240f, 20f, 2, 200f, 1f, "%.0f");
        topRow.addView(speedGauge, new LayoutParams(0, LayoutParams.FILL_PARENT, 1.0f));

        // Columna central (compacta para 800x480)
        centerCol = new LinearLayout(ctx);
        centerCol.setOrientation(VERTICAL);
        centerCol.setGravity(Gravity.CENTER);
        centerCol.setPadding(4, 6, 4, 6);

        lblGear = makeSmallLabel(ctx, I18n.t("MARCHA", "GEAR"));
        tvGear = new TextView(ctx);
        tvGear.setGravity(Gravity.CENTER);
        tvGear.setTextSize(28f);
        tvGear.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        tvGear.setText("--");

        tvGearRaw = new TextView(ctx);
        tvGearRaw.setGravity(Gravity.CENTER);
        tvGearRaw.setTextSize(9.5f);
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
        tvBadges.setTextSize(11f);
        tvBadges.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
        tvBadges.setPadding(2, 8, 2, 2);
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

        topRow.addView(centerCol, new LayoutParams(112, LayoutParams.FILL_PARENT));

        rpmGauge = new AnalogGaugeView(
                ctx, "TACÓMETRO", "x1000 RPM",
                0f, 8000f, 1000f, 2, 6500f, 1000f, "%.0f");
        topRow.addView(rpmGauge, new LayoutParams(0, LayoutParams.FILL_PARENT, 1.0f));

        addView(topRow, new LayoutParams(LayoutParams.FILL_PARENT, 0, 1.0f));

        // Fila inferior: barra minimalista Horizon con 6 métricas separadas por líneas finas
        View topRule = new View(ctx);
        topRule.setBackgroundColor(Color.argb(110, 48, 68, 92));
        addView(topRule, new LayoutParams(LayoutParams.FILL_PARENT, 1));

        bottomBar = new LinearLayout(ctx);
        bottomBar.setOrientation(HORIZONTAL);
        bottomBar.setPadding(6, 3, 6, 4);

        String[] titles = new String[] {
            "REFRIG.", "ACEITE °C", "PRES. ACEITE",
            "ACELERADOR", "VOLANTE", "CONSUMO"
        };

        for (int i = 0; i < 6; i++) {
            if (i > 0) {
                View sep = new View(ctx);
                sep.setBackgroundColor(Color.argb(90, 48, 68, 92));
                LayoutParams sepLp = new LayoutParams(1, LayoutParams.FILL_PARENT);
                sepLp.setMargins(0, 8, 0, 8);
                bottomBar.addView(sep, sepLp);
            }
            LinearLayout card = new LinearLayout(ctx);
            card.setOrientation(VERTICAL);
            card.setGravity(Gravity.CENTER);
            card.setPadding(3, 3, 3, 3);

            TextView t = new TextView(ctx);
            t.setGravity(Gravity.CENTER);
            t.setSingleLine(true);
            t.setTextSize(9.5f);
            t.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
            t.setText(titles[i]);

            TextView v = new TextView(ctx);
            v.setGravity(Gravity.CENTER);
            v.setSingleLine(true);
            v.setTextSize(14.5f);
            v.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
            v.setText("---");

            card.addView(t);
            card.addView(v);

            LayoutParams lp = new LayoutParams(0, LayoutParams.FILL_PARENT, 1.0f);
            bottomBar.addView(card, lp);

            cards[i] = card;
            cardTitle[i] = t;
            cardValue[i] = v;
        }

        addView(bottomBar, new LayoutParams(LayoutParams.FILL_PARENT, 62));
        refreshLanguage();
        applyTheme();
    }

    public void refreshLanguage() {
        speedGauge.setTitle(I18n.t("VELOCIDAD", "SPEED"));
        rpmGauge.setTitle(I18n.t("TACÓMETRO", "TACHOMETER"));
        lblGear.setText(I18n.t("MARCHA", "GEAR"));
        lblOdo.setText(I18n.t("ODÓMETRO", "ODOMETER"));
        lblDte.setText(I18n.t("AUTONOMÍA", "RANGE"));
        lblEco.setText("ECO SCORE");
        cardTitle[0].setText(I18n.t("REFRIG.", "COOLANT"));
        cardTitle[1].setText(I18n.t("ACEITE °C", "OIL TEMP"));
        cardTitle[2].setText(I18n.t("PRES. ACEITE", "OIL PRESS."));
        cardTitle[3].setText(I18n.t("ACELERADOR", "THROTTLE"));
        cardTitle[4].setText(I18n.t("VOLANTE", "STEERING"));
        cardTitle[5].setText(I18n.t("CONSUMO", "FUEL ECON"));
    }

    private TextView makeSmallLabel(Context ctx, String text) {
        TextView tv = new TextView(ctx);
        tv.setGravity(Gravity.CENTER);
        tv.setTextSize(9.5f);
        tv.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        tv.setTextColor(Color.rgb(138, 152, 170));
        tv.setPadding(0, 6, 0, 0);
        tv.setText(text);
        return tv;
    }

    private TextView makeCenterValue(Context ctx, String text) {
        TextView tv = new TextView(ctx);
        tv.setGravity(Gravity.CENTER);
        tv.setTextSize(13f);
        tv.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
        tv.setText(text);
        return tv;
    }

    public void setNightMode(boolean night) {
        if (this.nightMode != night) {
            this.nightMode = night;
            applyTheme();
        }
    }

    private void applyTheme() {
        setBackgroundColor(nightMode ? Color.rgb(5, 7, 11) : Color.rgb(237, 241, 246));
        speedGauge.setNightMode(nightMode);
        rpmGauge.setNightMode(nightMode);

        int mainTxt = nightMode ? Color.rgb(242, 247, 255) : Color.rgb(16, 24, 34);
        int cardBg  = Color.TRANSPARENT;
        int titleCl = nightMode ? Color.rgb(118, 140, 166) : Color.rgb(88, 102, 120);

        tvGear.setTextColor(nightMode ? Color.rgb(232, 126, 58) : Color.rgb(198, 92, 30)); // Cobre Akatsuki
        tvOdo.setTextColor(mainTxt);
        tvDte.setTextColor(mainTxt);
        tvEco.setTextColor(nightMode ? Color.rgb(56, 214, 132) : Color.rgb(24, 152, 84));

        for (int i = 0; i < 6; i++) {
            cards[i].setBackgroundColor(cardBg);
            cardTitle[i].setTextColor(titleCl);
            cardValue[i].setTextColor(mainTxt);
        }
    }

    /** Actualiza los valores objetivo desde CanSensors y avanza suavizado de agujas. */
    public void updateFromSensors(CanSensors s) {
        // Velocímetro: prioriza CAN (17); si no hay CAN pero hay GPS, muestra nota GPS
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

        // Tacómetro: CAN (13) + nota de par efectivo si está activo (12)
        boolean hasRpm = s.hasValue(CanSensors.TYPE_ENGINE_RPM);
        float rpm = s.getValue(CanSensors.TYPE_ENGINE_RPM, 0f);
        String rpmNote = "";
        if (s.hasValue(CanSensors.TYPE_EFFECTIVE_TORQUE)) {
            rpmNote = String.format(Locale.US, "%.0f N·m", s.getValue(CanSensors.TYPE_EFFECTIVE_TORQUE, 0f));
        }
        rpmGauge.setValue(rpm, hasRpm, rpmNote);

        speedGauge.tickAnimation();
        rpmGauge.tickAnimation();

        // Columna central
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

        if (s.hasValue(CanSensors.TYPE_DISTANCE_TO_EMPTY)) {
            float dte = s.getValue(CanSensors.TYPE_DISTANCE_TO_EMPTY, 0f);
            boolean low = s.hasValue(CanSensors.TYPE_FUEL_LOW) && s.getValue(CanSensors.TYPE_FUEL_LOW, 0f) >= 0.5f;
            if (dte >= 6553.0f || low) {
                tvDte.setText(I18n.t("BAJO", "LOW"));
                tvDte.setTextColor(Color.rgb(255, 84, 56));
            } else {
                tvDte.setText(String.format(Locale.US, "%.0f km", dte));
                tvDte.setTextColor(nightMode ? Color.rgb(240, 246, 252) : Color.rgb(20, 26, 36));
            }
        } else {
            tvDte.setText("--- km");
        }

        if (s.hasValue(CanSensors.TYPE_ECO_MODE)) {
            tvEco.setText(String.format(Locale.US, "%.0f/100", s.getValue(CanSensors.TYPE_ECO_MODE, 0f)));
        } else {
            tvEco.setText("---");
        }

        // Testigos rápidos (Freno de mano / Faros / Reserva)
        StringBuilder b = new StringBuilder();
        if (s.hasValue(CanSensors.TYPE_HAND_BRAKE) && s.getValue(CanSensors.TYPE_HAND_BRAKE, 0f) >= 0.5f) {
            b.append("[PARK] ");
        }
        if (s.hasValue(CanSensors.TYPE_FUEL_LOW) && s.getValue(CanSensors.TYPE_FUEL_LOW, 0f) >= 0.5f) {
            b.append("[FUEL] ");
        }
        if (s.hasValue(CanSensors.TYPE_ILLUMI) && s.getValue(CanSensors.TYPE_ILLUMI, 0f) >= 0.5f) {
            b.append(I18n.t("[LUZ]", "[LIGHTS]"));
        }
        tvBadges.setText(b.toString().trim());
        tvBadges.setTextColor(b.indexOf("PARK") >= 0 || b.indexOf("FUEL") >= 0
                ? Color.rgb(255, 92, 62) : Color.rgb(98, 206, 255));

        int normalColor = nightMode ? Color.rgb(240, 246, 252) : Color.rgb(20, 26, 36);

        // Tarjeta 0: Refrigerante (°C)
        if (s.hasValue(CanSensors.TYPE_ENGINE_COOLANT_TEMPERATURE)) {
            float c = s.getValue(CanSensors.TYPE_ENGINE_COOLANT_TEMPERATURE, 0f);
            cardValue[0].setText(String.format(Locale.US, "%.0f °C", c));
            if (c >= 108f) cardValue[0].setTextColor(Color.rgb(255, 68, 56));
            else if (c >= 100f) cardValue[0].setTextColor(Color.rgb(255, 184, 48));
            else if (c < 50f) cardValue[0].setTextColor(Color.rgb(92, 188, 255));
            else cardValue[0].setTextColor(Color.rgb(88, 224, 134));
        } else {
            cardValue[0].setText("--- °C");
            cardValue[0].setTextColor(normalColor);
        }

        // Tarjeta 1: Temperatura aceite (°C)
        if (s.hasValue(CanSensors.TYPE_ENGINE_OIL_TEMPERATURE)) {
            float o = s.getValue(CanSensors.TYPE_ENGINE_OIL_TEMPERATURE, 0f);
            cardValue[1].setText(String.format(Locale.US, "%.0f °C", o));
            if (o >= 122f) cardValue[1].setTextColor(Color.rgb(255, 68, 56));
            else if (o >= 112f) cardValue[1].setTextColor(Color.rgb(255, 184, 48));
            else cardValue[1].setTextColor(Color.rgb(88, 224, 134));
        } else {
            cardValue[1].setText("--- °C");
            cardValue[1].setTextColor(normalColor);
        }

        // Tarjeta 2: Presión de aceite (MPa -> PSI)
        if (s.hasValue(CanSensors.TYPE_ENGINE_OIL_PRESSURE)) {
            float mpa = s.getValue(CanSensors.TYPE_ENGINE_OIL_PRESSURE, 0f);
            float psi = mpa * 145.04f;
            cardValue[2].setText(String.format(Locale.US, "%.0f PSI", psi));
            if (psi < 10f && rpm > 900f) cardValue[2].setTextColor(Color.rgb(255, 68, 56));
            else cardValue[2].setTextColor(Color.rgb(112, 212, 255));
        } else {
            cardValue[2].setText("--- PSI");
            cardValue[2].setTextColor(normalColor);
        }

        // Tarjeta 3: Pedal acelerador (%)
        if (s.hasValue(CanSensors.TYPE_ACCELERATOR_PEDAL_POSITION)) {
            float acc = s.getValue(CanSensors.TYPE_ACCELERATOR_PEDAL_POSITION, 0f);
            if (acc > 100f) acc = 100f;
            cardValue[3].setText(String.format(Locale.US, "%.0f %%", acc));
            cardValue[3].setTextColor(acc > 70f ? Color.rgb(255, 152, 48) : normalColor);
        } else {
            cardValue[3].setText("--- %");
            cardValue[3].setTextColor(normalColor);
        }

        // Tarjeta 4: Ángulo volante (°) — Nissan CAN: positivo = Derecha, negativo = Izquierda
        if (s.hasValue(CanSensors.TYPE_STEERING_ANGLE)) {
            float ang = s.getValue(CanSensors.TYPE_STEERING_ANGLE, 0f);
            String dir = ang > 2f ? I18n.t("D", "R") : (ang < -2f ? I18n.t("I", "L") : "");
            cardValue[4].setText(String.format(Locale.US, "%.0f° %s", Math.abs(ang), dir).trim());
            cardValue[4].setTextColor(normalColor);
        } else {
            cardValue[4].setText("---°");
            cardValue[4].setTextColor(normalColor);
        }

        // Tarjeta 5: Consumo (promedio o instantáneo km/L)
        if (s.hasValue(CanSensors.TYPE_AVERAGE_OF_FUEL_CONSUMPTION)) {
            float avg = s.getValue(CanSensors.TYPE_AVERAGE_OF_FUEL_CONSUMPTION, 0f);
            if (avg > 0f && avg < 400f) {
                cardValue[5].setText(String.format(Locale.US, "%.1f km/L", avg));
            } else {
                cardValue[5].setText("--- km/L");
            }
            cardValue[5].setTextColor(Color.rgb(88, 224, 134));
        } else if (s.hasValue(CanSensors.TYPE_MOMENT_FUEL_CONSUMPTION)) {
            float mom = s.getValue(CanSensors.TYPE_MOMENT_FUEL_CONSUMPTION, 0f);
            cardValue[5].setText(String.format(Locale.US, "%.1f km/L", mom));
            cardValue[5].setTextColor(Color.rgb(88, 224, 134));
        } else {
            cardValue[5].setText("--- km/L");
            cardValue[5].setTextColor(normalColor);
        }
    }
}
