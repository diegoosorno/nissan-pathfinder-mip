package org.openit5.companion;

import android.service.notification.NotificationListenerService;

/**
 * Listener ligero necesario para consultar MediaSessionManager.getActiveSessions(...)
 * sin root y exponer metadatos, carátulas y controles multimedia al head unit IT Gen 5.
 */
public final class MediaNotificationListener extends NotificationListenerService {

    private static volatile boolean connected = false;

    public static boolean isConnected() {
        return connected;
    }

    @Override
    public void onListenerConnected() {
        super.onListenerConnected();
        connected = true;
        MipBridgeService.appendLog(this, "Media Bridge conectado (acceso a notificaciones activo)");
        MipBridgeService.broadcastState(this);
    }

    @Override
    public void onListenerDisconnected() {
        super.onListenerDisconnected();
        connected = false;
        MipBridgeService.appendLog(this, "Media Bridge desconectado");
        MipBridgeService.broadcastState(this);
    }
}
