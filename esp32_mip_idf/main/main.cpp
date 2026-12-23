/*
 * main.cpp — Punto de entrada ESP-IDF 5.3.1 del ESP32 MIP Smartphone Emulator
 *
 * Secuencia de arranque:
 *   1. NVS + confirmación de imagen OTA válida (cancela rollback tras arrancar OK)
 *   2. RingLog thread-safe
 *   3. WiFi STA (reconexión automática) con respaldo AP WPA2 (`AP_FALLBACK_SSID`)
 *   4. Bluetooth Classic Smartphone (`CoD 0x5A020C`, A2DP Source, HFP AG,
 *      servidor RFCOMM "MIP" + registro SDP custom 128-bit `3d92d640-ad7f-11e0-b780-0002a5d5c51b`)
 *   5. Servidor HTTP + Dashboard + OTA streaming (`POST /api/firmware`)
 */
#include "config.h"
#include "bt_mip.h"
#include "ring_log.h"
#include "slip_netif.h"
#include "web_server.h"

#include <stdio.h>
#include <string.h>
#include "freertos/FreeRTOS.h"
#include "freertos/event_groups.h"
#include "freertos/task.h"
#include "esp_event.h"
#include "esp_netif.h"
#include "esp_ota_ops.h"
#include "esp_system.h"
#include "esp_wifi.h"
#include "nvs_flash.h"

static EventGroupHandle_t s_wifiEvents  = nullptr;
static constexpr EventBits_t WIFI_GOT_IP_BIT = BIT0;

static volatile bool s_staConnected = false;
static volatile bool s_apFallback   = false;
static char          s_ipStr[20]    = "-";

static void wifiEventHandler(void*, esp_event_base_t base, int32_t id, void* data) {
  if (base == WIFI_EVENT && id == WIFI_EVENT_STA_START) {
    esp_wifi_connect();
  } else if (base == WIFI_EVENT && id == WIFI_EVENT_STA_DISCONNECTED) {
    s_staConnected = false;
    if (!s_apFallback) {
      ringLogf("[WiFi] Desconectado de '%s'; reintentando...", WIFI_SSID);
      esp_wifi_connect();
    }
  } else if (base == IP_EVENT && id == IP_EVENT_STA_GOT_IP) {
    auto* evt = (ip_event_got_ip_t*)data;
    snprintf(s_ipStr, sizeof(s_ipStr), IPSTR, IP2STR(&evt->ip_info.ip));
    s_staConnected = true;
    s_apFallback   = false;
    wifi_ap_record_t ap = {};
    int rssi = (esp_wifi_sta_get_ap_info(&ap) == ESP_OK) ? ap.rssi : 0;
    ringLogf("[WiFi] OK. IP: %s (RSSI %d dBm)", s_ipStr, rssi);
    if (s_wifiEvents) xEventGroupSetBits(s_wifiEvents, WIFI_GOT_IP_BIT);
  }
}

static WifiNetInfo getWifiInfo() {
  WifiNetInfo info = {};
  info.staConnected = s_staConnected;
  info.apFallback   = s_apFallback;
  strncpy(info.ip, s_ipStr, sizeof(info.ip) - 1);
  if (s_staConnected) {
    wifi_ap_record_t ap = {};
    if (esp_wifi_sta_get_ap_info(&ap) == ESP_OK) {
      info.rssi = ap.rssi;
    }
  }
  return info;
}

static void startWifi() {
  s_wifiEvents = xEventGroupCreate();

  ESP_ERROR_CHECK(esp_netif_init());
  ESP_ERROR_CHECK(esp_event_loop_create_default());
  esp_netif_create_default_wifi_sta();

  wifi_init_config_t cfg = WIFI_INIT_CONFIG_DEFAULT();
  ESP_ERROR_CHECK(esp_wifi_init(&cfg));

  ESP_ERROR_CHECK(esp_event_handler_register(WIFI_EVENT, ESP_EVENT_ANY_ID, &wifiEventHandler, nullptr));
  ESP_ERROR_CHECK(esp_event_handler_register(IP_EVENT, IP_EVENT_STA_GOT_IP, &wifiEventHandler, nullptr));

  wifi_config_t staCfg = {};
  strncpy((char*)staCfg.sta.ssid, WIFI_SSID, sizeof(staCfg.sta.ssid) - 1);
  strncpy((char*)staCfg.sta.password, WIFI_PASS, sizeof(staCfg.sta.password) - 1);
  staCfg.sta.threshold.authmode = WIFI_AUTH_WPA2_PSK;

  ESP_ERROR_CHECK(esp_wifi_set_mode(WIFI_MODE_STA));
  ESP_ERROR_CHECK(esp_wifi_set_config(WIFI_IF_STA, &staCfg));
  ESP_ERROR_CHECK(esp_wifi_set_ps(WIFI_PS_MIN_MODEM)); // requerido por coexistencia BT+WiFi
  ESP_ERROR_CHECK(esp_wifi_start());

  ringLogf("[WiFi] Conectando a '%s'...", WIFI_SSID);
  EventBits_t bits = xEventGroupWaitBits(s_wifiEvents, WIFI_GOT_IP_BIT,
                                         pdFALSE, pdTRUE, pdMS_TO_TICKS(15000));

  if (!(bits & WIFI_GOT_IP_BIT)) {
    ringLogf("[WiFi] STA sin conexión tras 15 s -> activando AP de respaldo '%s'", AP_FALLBACK_SSID);
    s_apFallback = true;
    esp_netif_create_default_wifi_ap();
    wifi_config_t apCfg = {};
    strncpy((char*)apCfg.ap.ssid, AP_FALLBACK_SSID, sizeof(apCfg.ap.ssid) - 1);
    apCfg.ap.ssid_len       = (uint8_t)strlen(AP_FALLBACK_SSID);
    apCfg.ap.max_connection = 4;
    if (strlen(AP_FALLBACK_PASS) >= 8) {
      strncpy((char*)apCfg.ap.password, AP_FALLBACK_PASS, sizeof(apCfg.ap.password) - 1);
      apCfg.ap.authmode = WIFI_AUTH_WPA2_PSK;
    } else {
      apCfg.ap.authmode = WIFI_AUTH_OPEN;
    }
    ESP_ERROR_CHECK(esp_wifi_set_mode(WIFI_MODE_AP));
    ESP_ERROR_CHECK(esp_wifi_set_config(WIFI_IF_AP, &apCfg));
    snprintf(s_ipStr, sizeof(s_ipStr), "192.168.4.1");
  }
}

extern "C" void app_main(void) {
  // 1) NVS (requerido por WiFi y claves de emparejamiento Bluetooth)
  esp_err_t ret = nvs_flash_init();
  if (ret == ESP_ERR_NVS_NO_FREE_PAGES || ret == ESP_ERR_NVS_NEW_VERSION_FOUND) {
    ESP_ERROR_CHECK(nvs_flash_erase());
    ret = nvs_flash_init();
  }
  ESP_ERROR_CHECK(ret);

  ringLogInit();
  ringLogf("=== ESP32 MIP Smartphone Emulator v%s (ESP-IDF) ===", FW_VERSION);
  ringLogf("[SYS] Heap inicial: %lu B", (unsigned long)esp_get_free_heap_size());

  // 2) WiFi STA / AP fallback
  startWifi();
  ringLogf("[SYS] Heap tras WiFi: %lu B", (unsigned long)esp_get_free_heap_size());

  // 3) Arrancar servidor HTTP + OTA ANTES de inicializar los perfiles BT
  //    para garantizar acceso remoto/OTA y rollback seguro si falla HTTP.
  if (webServerStart(getWifiInfo)) {
    esp_ota_mark_app_valid_cancel_rollback();
  } else {
    ringLogf("[SYS] ERROR CRÍTICO: HTTP no arrancó; rollback OTA permanece activo");
  }
  ringLogf("[SYS] Heap tras HTTP: %lu B", (unsigned long)esp_get_free_heap_size());

  // 4) Interfaz LwIP SLIP (192.168.0.3/24) + Servidor HAP :8080/:8090/:1080
  slipNetifStart();

  // 5) Bluetooth Classic Smartphone (CoD + A2DP + HFP AG + SDP MIP 128-bit + SPP)
  btMipInit();
  ringLogf("[SYS] Heap tras BT+SLIP: %lu B", (unsigned long)esp_get_free_heap_size());

  // Loop de mantenimiento liviano
  for (;;) {
    vTaskDelay(pdMS_TO_TICKS(10000));
  }
}
