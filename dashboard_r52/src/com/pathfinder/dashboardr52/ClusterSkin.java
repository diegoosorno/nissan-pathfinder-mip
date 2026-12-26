package com.pathfinder.dashboardr52;

import android.view.View;

/**
 * Contrato común para las skins intercambiables del tablero (TABLERO / CLUSTER).
 * Todas las implementaciones deben ser 100 % compatibles con Android 2.3.7 (API 10).
 */
public interface ClusterSkin {
    View getView();
    String getButtonLabel();
    void setNightMode(boolean night);
    void updateFromSensors(CanSensors sensors);
    void refreshLanguage();
}
