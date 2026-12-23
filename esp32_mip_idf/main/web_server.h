#pragma once
/*
 * web_server.h — Servidor HTTP, Dashboard y OTA streaming nativo ESP-IDF
 */

#include <stdint.h>

#define FW_VERSION "2.2.0-idf"

struct WifiNetInfo {
  bool     staConnected;
  bool     apFallback;
  char     ip[20];
  int8_t   rssi;
};

// Callback que provee estado de red actualizado al servidor HTTP
typedef WifiNetInfo (*WifiInfoProvider)();

bool webServerStart(WifiInfoProvider wifiProvider);
