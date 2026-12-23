/*
 * slip_netif.cpp — Túnel IPv4 SLIP (RFC 1055) sobre Bluetooth RFCOMM
 *                  + Servidor HAP HTTP (:8080, :8090)
 *                  + Proxy SOCKS5 / SOCKS4 con salida real por WiFi (:1080)
 */
#include "slip_netif.h"
#include "bt_mip.h"
#include "ring_log.h"

#include <errno.h>
#include <fcntl.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include "freertos/FreeRTOS.h"
#include "freertos/semphr.h"
#include "freertos/task.h"
#include "esp_system.h"
#include "esp_timer.h"

#include "lwip/ip4_addr.h"
#include "lwip/netdb.h"
#include "lwip/netif.h"
#include "lwip/pbuf.h"
#include "lwip/sockets.h"
#include "lwip/tcpip.h"

static constexpr uint8_t SLIP_END     = 0xC0;
static constexpr uint8_t SLIP_ESC     = 0xDB;
static constexpr uint8_t SLIP_ESC_END = 0xDC;
static constexpr uint8_t SLIP_ESC_ESC = 0xDD;
static constexpr size_t  SLIP_MAX_PKT = 1600;

static struct netif       s_slipNetif;
static volatile bool      s_netifReady   = false;
static SemaphoreHandle_t  s_initSem      = nullptr;

// Estado del decodificador SLIP RX (usado desde el callback BTC/SPP)
static uint8_t  s_rxBuf[SLIP_MAX_PKT];
static size_t   s_rxLen   = 0;
static bool     s_rxInEsc = false;

static volatile uint32_t s_rxPkts      = 0;
static volatile uint32_t s_txPkts      = 0;
static volatile int      s_socksActive = 0;
static volatile bool     s_probingHu   = false;
static uint8_t           s_huIp[4]     = {192, 168, 0, 2};
static bool              s_huIpSeen    = false;

// Configuración dinámica de handsetProfile (mutable vía /api/hap/config)
static char s_gatewayUrl[128] = "http://192.168.0.3:8080/";
static char s_tetherUrl[128]  = "http://192.168.0.3:8080/";
static char s_country[8]      = "MX";

// ---------------------------------------------------------------------------
// TX: LwIP -> SLIP encode -> Bluetooth RFCOMM ("MIP")
// ---------------------------------------------------------------------------
static err_t slipNetifOutput(struct netif*, struct pbuf* p, const ip4_addr_t*) {
  // Si no hay vínculo RFCOMM activo, descartar silenciosamente para evitar spam de retransmisiones TCP
  if (!btMipIsConnected()) {
    return ERR_IF;
  }
  if (!p || p->tot_len == 0 || p->tot_len > SLIP_MAX_PKT) {
    return ERR_BUF;
  }

  static uint8_t rawBuf[SLIP_MAX_PKT];
  static uint8_t slipBuf[SLIP_MAX_PKT * 2 + 4];

  uint16_t rawLen = pbuf_copy_partial(p, rawBuf, p->tot_len, 0);
  if (rawLen == 0) return ERR_BUF;

  // Log compacto para paquetes clave (TCP SYN/FIN/RST o primeros paquetes)
  if (rawLen >= 40 && (rawBuf[0] >> 4) == 4 && rawBuf[9] == 6) {
    uint8_t ihl = (uint8_t)((rawBuf[0] & 0x0F) * 4);
    if (rawLen >= ihl + 14) {
      uint8_t flags = rawBuf[ihl + 13];
      if ((flags & 0x07) || s_txPkts < 6) {
        uint16_t sp = (uint16_t)((rawBuf[ihl] << 8) | rawBuf[ihl + 1]);
        uint16_t dp = (uint16_t)((rawBuf[ihl + 2] << 8) | rawBuf[ihl + 3]);
        ringLogf("[SLIP-TX] -> %u.%u.%u.%u:%u (sp=%u flags=0x%02X len=%u)",
                 rawBuf[16], rawBuf[17], rawBuf[18], rawBuf[19],
                 dp, sp, flags, (unsigned)rawLen);
      }
    }
  }

  size_t outLen = 0;
  slipBuf[outLen++] = SLIP_END;
  for (uint16_t i = 0; i < rawLen; i++) {
    uint8_t b = rawBuf[i];
    if (b == SLIP_END) {
      slipBuf[outLen++] = SLIP_ESC;
      slipBuf[outLen++] = SLIP_ESC_END;
    } else if (b == SLIP_ESC) {
      slipBuf[outLen++] = SLIP_ESC;
      slipBuf[outLen++] = SLIP_ESC_ESC;
    } else {
      slipBuf[outLen++] = b;
    }
  }
  slipBuf[outLen++] = SLIP_END;

  // Enviar por RFCOMM en trozos <= 512 B respetando congestión SPP (ruta silenciosa sin spam hex)
  size_t sent = 0;
  while (sent < outLen) {
    size_t chunk = (outLen - sent > 512) ? 512 : (outLen - sent);
    if (!btMipSendSlip(slipBuf + sent, chunk)) {
      return ERR_IF;
    }
    sent += chunk;
  }

  s_txPkts = s_txPkts + 1;
  return ERR_OK;
}

static err_t slipNetifInitCb(struct netif* netif) {
  netif->name[0] = 's';
  netif->name[1] = 'l';
  netif->mtu     = 1500;
  netif->output  = slipNetifOutput;
  netif->flags   = NETIF_FLAG_UP | NETIF_FLAG_LINK_UP;
  return ERR_OK;
}

static void registerSlipNetifInTcpip(void*) {
  ip4_addr_t ip, nm, gw;
  IP4_ADDR(&ip, 192, 168, 0, 3);   // IP exacta de Airbiquity (a.java:131)
  IP4_ADDR(&nm, 255, 255, 255, 0);
  IP4_ADDR(&gw, 192, 168, 0, 1);

  if (netif_add(&s_slipNetif, &ip, &nm, &gw, nullptr, slipNetifInitCb, tcpip_input) != nullptr) {
    netif_set_up(&s_slipNetif);
    netif_set_link_up(&s_slipNetif);
    s_netifReady = true;
  }
  if (s_initSem) xSemaphoreGive(s_initSem);
}

// ---------------------------------------------------------------------------
// RX: Bluetooth RFCOMM -> SLIP decode -> LwIP tcpip_input
// ---------------------------------------------------------------------------
void slipNetifResetRx() {
  s_rxLen   = 0;
  s_rxInEsc = false;
}

static void deliverIpPacketToLwip(const uint8_t* pkt, size_t len) {
  if (!s_netifReady || len < 4) return;

  uint8_t ver = (uint8_t)(pkt[0] >> 4);
  if (ver != 4 || len < 20) {
    ringLogf("[SLIP-RX] Trama no-IPv4 ignorada (ver=%u len=%u b0=0x%02X)",
             (unsigned)ver, (unsigned)len, pkt[0]);
    return;
  }

  s_rxPkts = s_rxPkts + 1;
  memcpy(s_huIp, pkt + 12, 4);
  s_huIpSeen = true;

  uint8_t proto = pkt[9];
  uint8_t ihl   = (uint8_t)((pkt[0] & 0x0F) * 4);
  if (proto == 6 && len >= (size_t)ihl + 14) {
    uint16_t sp = (uint16_t)((pkt[ihl] << 8) | pkt[ihl + 1]);
    uint16_t dp = (uint16_t)((pkt[ihl + 2] << 8) | pkt[ihl + 3]);
    uint8_t flags = pkt[ihl + 13];
    if ((flags & 0x07) || s_rxPkts <= 6) {
      ringLogf("[SLIP-RX] %u.%u.%u.%u:%u -> %u.%u.%u.%u:%u TCP flags=0x%02X len=%u",
               pkt[12], pkt[13], pkt[14], pkt[15], sp,
               pkt[16], pkt[17], pkt[18], pkt[19], dp,
               flags, (unsigned)len);
    }
  } else if (proto == 17 && len >= (size_t)ihl + 8) {
    uint16_t sp = (uint16_t)((pkt[ihl] << 8) | pkt[ihl + 1]);
    uint16_t dp = (uint16_t)((pkt[ihl + 2] << 8) | pkt[ihl + 3]);
    ringLogf("[SLIP-RX] %u.%u.%u.%u:%u -> %u.%u.%u.%u:%u UDP len=%u",
             pkt[12], pkt[13], pkt[14], pkt[15], sp,
             pkt[16], pkt[17], pkt[18], pkt[19], dp, (unsigned)len);
  } else {
    ringLogf("[SLIP-RX] %u.%u.%u.%u -> %u.%u.%u.%u proto=%u len=%u",
             pkt[12], pkt[13], pkt[14], pkt[15],
             pkt[16], pkt[17], pkt[18], pkt[19],
             (unsigned)proto, (unsigned)len);
  }

  struct pbuf* p = pbuf_alloc(PBUF_RAW, (u16_t)len, PBUF_RAM);
  if (!p) {
    ringLogf("[SLIP-RX] pbuf_alloc(%u) falló", (unsigned)len);
    return;
  }
  memcpy(p->payload, pkt, len);

  err_t err = s_slipNetif.input(p, &s_slipNetif);
  if (err != ERR_OK) {
    pbuf_free(p);
    ringLogf("[SLIP-RX] netif.input error=%d", (int)err);
  }
}

void slipNetifFeedBytes(const uint8_t* data, size_t len) {
  for (size_t i = 0; i < len; i++) {
    uint8_t b = data[i];
    if (b == SLIP_END) {
      if (s_rxLen > 0) {
        deliverIpPacketToLwip(s_rxBuf, s_rxLen);
        s_rxLen = 0;
      }
      s_rxInEsc = false;
      continue;
    }

    if (s_rxInEsc) {
      s_rxInEsc = false;
      if (b == SLIP_ESC_END)      b = SLIP_END;
      else if (b == SLIP_ESC_ESC) b = SLIP_ESC;
    } else if (b == SLIP_ESC) {
      s_rxInEsc = true;
      continue;
    }

    if (s_rxLen < SLIP_MAX_PKT) {
      s_rxBuf[s_rxLen++] = b;
    } else {
      s_rxLen = 0;
    }
  }
}

// ---------------------------------------------------------------------------
// Servidor TCP HAP (:8080, :8090) en 192.168.0.3
// ---------------------------------------------------------------------------
static int createListener(uint16_t port) {
  int fd = socket(AF_INET, SOCK_STREAM, IPPROTO_TCP);
  if (fd < 0) return -1;

  int yes = 1;
  setsockopt(fd, SOL_SOCKET, SO_REUSEADDR, &yes, sizeof(yes));

  struct sockaddr_in addr = {};
  addr.sin_family      = AF_INET;
  addr.sin_port        = htons(port);
  addr.sin_addr.s_addr = htonl((192UL << 24) | (168UL << 16) | (0UL << 8) | 3UL);

  if (bind(fd, (struct sockaddr*)&addr, sizeof(addr)) != 0) {
    ringLogf("[HAP] bind 192.168.0.3:%u falló (errno=%d)", (unsigned)port, errno);
    close(fd);
    return -1;
  }
  if (listen(fd, 4) != 0) {
    close(fd);
    return -1;
  }
  return fd;
}

static void sendHttpResponse(int cfd, int status, const char* reason,
                             const char* contentType, const char* body) {
  static char respBuf[1600];
  size_t bodyLen = body ? strlen(body) : 0;
  int hlen;
  // Formato HTTP/1.0 exacto usado por Airbiquity (com.airbiquity.e.c.a.l / b.a.f.c.a.n)
  if (contentType && bodyLen > 0) {
    hlen = snprintf(respBuf, sizeof(respBuf),
                    "HTTP/1.0 %d %s\r\n"
                    "Content-Type: %s\r\n"
                    "Content-Length: %u\r\n\r\n",
                    status, reason, contentType, (unsigned)bodyLen);
  } else {
    hlen = snprintf(respBuf, sizeof(respBuf),
                    "HTTP/1.0 %d %s\r\n"
                    "Content-Length: 0\r\n\r\n",
                    status, reason);
  }
  if (hlen < 0) return;

  if (bodyLen > 0 && (size_t)hlen + bodyLen < sizeof(respBuf)) {
    memcpy(respBuf + hlen, body, bodyLen);
    send(cfd, respBuf, (size_t)hlen + bodyLen, 0);
  } else {
    send(cfd, respBuf, (size_t)hlen, 0);
    if (bodyLen > 0) send(cfd, body, bodyLen, 0);
  }
}

static void handleHapHttpClient(int cfd, uint16_t port) {
  struct timeval tv = {3, 0};
  setsockopt(cfd, SOL_SOCKET, SO_RCVTIMEO, &tv, sizeof(tv));
  setsockopt(cfd, SOL_SOCKET, SO_SNDTIMEO, &tv, sizeof(tv));

  static char reqBuf[1536];
  int total = 0;
  while (total < (int)sizeof(reqBuf) - 1) {
    int r = recv(cfd, reqBuf + total, (size_t)(sizeof(reqBuf) - 1 - total), 0);
    if (r <= 0) break;
    total += r;
    reqBuf[total] = '\0';

    char* hdrEnd = strstr(reqBuf, "\r\n\r\n");
    if (hdrEnd) {
      int expectedBody = 0;
      char* cl = strstr(reqBuf, "Content-Length:");
      if (!cl) cl = strstr(reqBuf, "content-length:");
      if (cl && cl < hdrEnd) {
        expectedBody = atoi(cl + 15);
      }
      int haveBody = total - (int)((hdrEnd + 4) - reqBuf);
      if (haveBody >= expectedBody) break;
    }
  }

  if (total <= 0) return;

  char firstLine[128] = {0};
  char* eol = strstr(reqBuf, "\r\n");
  size_t flen = eol ? (size_t)(eol - reqBuf) : (size_t)total;
  if (flen >= sizeof(firstLine)) flen = sizeof(firstLine) - 1;
  memcpy(firstLine, reqBuf, flen);
  firstLine[flen] = '\0';

  ringLogf("[HAP:%u] %s (%d B)", (unsigned)port, firstLine, total);

  char* hostHdr = strstr(reqBuf, "\r\nHost:");
  if (!hostHdr) hostHdr = strstr(reqBuf, "\r\nhost:");
  if (hostHdr) {
    hostHdr += 7;
    while (*hostHdr == ' ') hostHdr++;
    char* hend = strstr(hostHdr, "\r\n");
    if (hend && hend > hostHdr) {
      size_t hsz = (size_t)(hend - hostHdr);
      if (hsz > 96) hsz = 96;
      ringLogf("[HAP:%u] Host: %.*s", (unsigned)port, (int)hsz, hostHdr);
    }
  }

  char* body = strstr(reqBuf, "\r\n\r\n");
  if (body && body[4] != '\0') {
    body += 4;
    size_t blen = strlen(body);
    size_t maxLog = (blen < 1024) ? blen : 1024;
    for (size_t off = 0; off < maxLog; off += 128) {
      size_t chunk = (maxLog - off > 128) ? 128 : (maxLog - off);
      ringLogf("[HAP:%u] BODY[%u]: %.*s", (unsigned)port, (unsigned)(off / 128), (int)chunk, body + off);
    }
  }

  // Respuestas compatibles con Denso/Clarion IT Gen 5 (verificado en NissanConnect 1.5.0)
  if (strstr(firstLine, "/hap/api/1.0/headUnitInformation")) {
    sendHttpResponse(cfd, 200, "OK", nullptr, nullptr);
  } else if (strstr(firstLine, "/hap/api/1.0/vehicleInformation")) {
    sendHttpResponse(cfd, 200, "OK", nullptr, nullptr);
  } else if (strstr(firstLine, "/hap/api/1.0/authenticationToken")) {
    sendHttpResponse(cfd, 200, "OK", "application/json",
                     "{\"authenticationToken\":\"mip-local-token\"}");
  } else if (strstr(firstLine, "/hap/api/1.0/handsetLocation")) {
    sendHttpResponse(cfd, 200, "OK", "application/json",
                     "{\"latitude\":19.4326,\"longitude\":-99.1332,\"accuracy\":10}");
  } else if (strstr(firstLine, "/hap/api/1.0/handsetProfile")) {
    // hapPlatformVersion="24.0.10" y oemAppVersion="1.5.0" coinciden exactamente con el APK oficial
    char profileJson[640];
    snprintf(profileJson, sizeof(profileJson),
             "{\"userInfo\":{\"authenticationToken\":\"mip-local-token\",\"mipId\":\"1234567890\"},"
             "\"handsetInfo\":{\"make\":\"Google\",\"model\":\"Nexus 5\",\"osName\":\"5.1.1\","
             "\"osVersion\":\"22\",\"hapPlatformVersion\":\"24.0.10\",\"hapPlatformName\":\"ANDROID\","
             "\"oemAppVersion\":\"1.5.0\",\"oemAppBrand\":1,\"oemAppCountry\":\"%s\"},"
             "\"appList\":[],"
             "\"backendInfo\":{\"clientGatewayUrl\":\"%s\",\"mimicTetheringUrl\":\"%s\"}}",
             s_country, s_gatewayUrl, s_tetherUrl);
    sendHttpResponse(cfd, 200, "OK", "application/json", profileJson);
  } else if (strstr(firstLine, "/hap/api/1.0/getEvent")) {
    sendHttpResponse(cfd, 200, "OK", "application/json", "{}");
  } else if (strstr(firstLine, "/hap/api/1.0/tts")) {
    sendHttpResponse(cfd, 200, "OK", "application/json", "{\"id\":1}");
  } else if (strstr(firstLine, "/hap/api/1.0/")) {
    sendHttpResponse(cfd, 200, "OK", "application/json", "{}");
  } else {
    // Si un WebView de la HU (ej. Vehicle Apps Manager) abre clientGatewayUrl / mimicTetheringUrl,
    // servimos una página HTML5 de alto contraste para verificar renderizado en la pantalla OEM.
    char html[768];
    uint32_t up = (uint32_t)(esp_timer_get_time() / 1000000ULL);
    snprintf(html, sizeof(html),
             "<!doctype html><html><head><meta charset=utf-8><title>ESP32 MIP</title>"
             "<style>body{background:#0b1020;color:#fff;font-family:sans-serif;text-align:center;padding:30px}"
             "h1{color:#34c759;font-size:32px}p{font-size:20px;color:#8ab4f8}</style></head>"
             "<body><h1>ESP32 MIP CONECTADO</h1>"
             "<p>Nissan Pathfinder DENSO_SD (192.168.0.2 &lt;-&gt; 192.168.0.3)</p>"
             "<p>Uptime ESP32: %lu s | Heap: %lu B</p>"
             "<p>Ruta: %s</p></body></html>",
             (unsigned long)up, (unsigned long)esp_get_free_heap_size(), firstLine);
    sendHttpResponse(cfd, 200, "OK", "text/html; charset=utf-8", html);
  }
}

// ---------------------------------------------------------------------------
// Proxy SOCKS5 / SOCKS4 real (:1080) -> Puente bidireccional hacia WiFi/Internet
// ---------------------------------------------------------------------------
static bool recvExact(int fd, uint8_t* buf, size_t n) {
  size_t got = 0;
  while (got < n) {
    int r = recv(fd, buf + got, n - got, 0);
    if (r <= 0) return false;
    got += (size_t)r;
  }
  return true;
}

static int connectRemoteTcp(const char* host, uint16_t port) {
  char portStr[8];
  snprintf(portStr, sizeof(portStr), "%u", (unsigned)port);

  struct addrinfo hints = {};
  hints.ai_family   = AF_INET; // ITG5 SOCKS HACK: forzar IPv4 como hace Airbiquity ProxyServer
  hints.ai_socktype = SOCK_STREAM;

  struct addrinfo* res = nullptr;
  int gai = getaddrinfo(host, portStr, &hints, &res);
  if (gai != 0 || !res) {
    ringLogf("[SOCKS] DNS falló para '%s' (err=%d)", host, gai);
    return -1;
  }

  int rfd = socket(res->ai_family, res->ai_socktype, res->ai_protocol);
  if (rfd >= 0) {
    struct timeval tv = {8, 0};
    setsockopt(rfd, SOL_SOCKET, SO_RCVTIMEO, &tv, sizeof(tv));
    setsockopt(rfd, SOL_SOCKET, SO_SNDTIMEO, &tv, sizeof(tv));
    if (connect(rfd, res->ai_addr, res->ai_addrlen) != 0) {
      ringLogf("[SOCKS] connect(%s:%u) falló (errno=%d)", host, (unsigned)port, errno);
      close(rfd);
      rfd = -1;
    }
  }
  freeaddrinfo(res);
  return rfd;
}

static void socksRelayTask(void* arg) {
  int cfd = (int)(intptr_t)arg;
  int rfd = -1;

  struct timeval tv = {10, 0};
  setsockopt(cfd, SOL_SOCKET, SO_RCVTIMEO, &tv, sizeof(tv));
  setsockopt(cfd, SOL_SOCKET, SO_SNDTIMEO, &tv, sizeof(tv));

  uint8_t ver = 0;
  char host[128] = {0};
  uint16_t port = 0;
  bool isSocks5 = false;

  if (!recvExact(cfd, &ver, 1)) {
    goto cleanup;
  }

  if (ver == 0x05) {
    isSocks5 = true;
    uint8_t nmethods = 0;
    if (!recvExact(cfd, &nmethods, 1) || nmethods == 0) goto cleanup;
    uint8_t methods[32];
    if (nmethods > sizeof(methods)) goto cleanup;
    if (!recvExact(cfd, methods, nmethods)) goto cleanup;

    // Sin autenticación (0x05 0x00)
    uint8_t authRep[2] = {0x05, 0x00};
    send(cfd, authRep, 2, 0);

    // Petición CONNECT: VER CMD RSV ATYP ...
    uint8_t hdr[4];
    if (!recvExact(cfd, hdr, 4) || hdr[0] != 0x05 || hdr[1] != 0x01) {
      ringLogf("[SOCKS5] Petición no soportada (ver=%u cmd=%u)", hdr[0], hdr[1]);
      goto cleanup;
    }

    if (hdr[3] == 0x01) {
      uint8_t ip4[4];
      if (!recvExact(cfd, ip4, 4)) goto cleanup;
      snprintf(host, sizeof(host), "%u.%u.%u.%u", ip4[0], ip4[1], ip4[2], ip4[3]);
    } else if (hdr[3] == 0x03) {
      uint8_t dlen = 0;
      if (!recvExact(cfd, &dlen, 1) || dlen == 0 || dlen >= sizeof(host)) goto cleanup;
      if (!recvExact(cfd, (uint8_t*)host, dlen)) goto cleanup;
      host[dlen] = '\0';
    } else {
      ringLogf("[SOCKS5] ATYP=%u no soportado", hdr[3]);
      goto cleanup;
    }

    uint8_t pbuf[2];
    if (!recvExact(cfd, pbuf, 2)) goto cleanup;
    port = (uint16_t)((pbuf[0] << 8) | pbuf[1]);
    ringLogf("[SOCKS5] HU -> CONNECT %s:%u", host, (unsigned)port);

    rfd = connectRemoteTcp(host, port);
    if (rfd < 0) {
      uint8_t failRep[10] = {0x05, 0x04, 0x00, 0x01, 0, 0, 0, 0, 0, 0};
      send(cfd, failRep, sizeof(failRep), 0);
      goto cleanup;
    }
    // ITG5 SOCKS HACK: siempre responder con dirección IPv4 válida (ATYP=1)
    uint8_t okRep[10] = {0x05, 0x00, 0x00, 0x01, 192, 168, 0, 3, (uint8_t)(port >> 8), (uint8_t)(port & 0xFF)};
    send(cfd, okRep, sizeof(okRep), 0);
  } else if (ver == 0x04) {
    // SOCKS4 / SOCKS4a
    uint8_t hdr[7];
    if (!recvExact(cfd, hdr, 7) || hdr[0] != 0x01) goto cleanup;
    port = (uint16_t)((hdr[1] << 8) | hdr[2]);
    // Leer USERID terminado en \0
    uint8_t ch = 0;
    do {
      if (!recvExact(cfd, &ch, 1)) goto cleanup;
    } while (ch != 0);

    if (hdr[3] == 0 && hdr[4] == 0 && hdr[5] == 0 && hdr[6] != 0) {
      // SOCKS4a: hostname terminado en \0
      size_t idx = 0;
      while (idx + 1 < sizeof(host)) {
        if (!recvExact(cfd, &ch, 1)) goto cleanup;
        host[idx++] = (char)ch;
        if (ch == 0) break;
      }
      host[sizeof(host) - 1] = '\0';
    } else {
      snprintf(host, sizeof(host), "%u.%u.%u.%u", hdr[3], hdr[4], hdr[5], hdr[6]);
    }
    ringLogf("[SOCKS4] HU -> CONNECT %s:%u", host, (unsigned)port);

    rfd = connectRemoteTcp(host, port);
    if (rfd < 0) {
      uint8_t failRep[8] = {0x00, 0x5B, 0, 0, 0, 0, 0, 0};
      send(cfd, failRep, sizeof(failRep), 0);
      goto cleanup;
    }
    uint8_t okRep[8] = {0x00, 0x5A, (uint8_t)(port >> 8), (uint8_t)(port & 0xFF), 192, 168, 0, 3};
    send(cfd, okRep, sizeof(okRep), 0);
  } else {
    ringLogf("[SOCKS] Byte inicial desconocido: 0x%02X", ver);
    goto cleanup;
  }

  ringLogf("[%s] Túnel ACTIVO <-> %s:%u", isSocks5 ? "SOCKS5" : "SOCKS4", host, (unsigned)port);

  // Relay bidireccional entre la HU (sl0) y el destino remoto (WiFi)
  {
    uint8_t buf[512];
    bool loggedFirstHttp = false;
    uint32_t totalUp = 0, totalDn = 0;

    for (;;) {
      fd_set rfds;
      FD_ZERO(&rfds);
      FD_SET(cfd, &rfds);
      FD_SET(rfd, &rfds);
      int maxfd = (cfd > rfd) ? cfd : rfd;
      struct timeval rtv = {20, 0};

      int sel = select(maxfd + 1, &rfds, nullptr, nullptr, &rtv);
      if (sel <= 0) break;

      if (FD_ISSET(cfd, &rfds)) {
        int r = recv(cfd, buf, sizeof(buf), 0);
        if (r <= 0) break;
        if (!loggedFirstHttp && r >= 4 &&
            (memcmp(buf, "GET ", 4) == 0 || memcmp(buf, "POST", 4) == 0 || memcmp(buf, "HEAD", 4) == 0)) {
          loggedFirstHttp = true;
          int fl = 0;
          while (fl < r && fl < 100 && buf[fl] != '\r' && buf[fl] != '\n') fl++;
          ringLogf("[SOCKS-HTTP] %.*s", fl, (const char*)buf);
        }
        if (send(rfd, buf, (size_t)r, 0) <= 0) break;
        totalUp += (uint32_t)r;
      }

      if (FD_ISSET(rfd, &rfds)) {
        int r = recv(rfd, buf, sizeof(buf), 0);
        if (r <= 0) break;
        if (send(cfd, buf, (size_t)r, 0) <= 0) break;
        totalDn += (uint32_t)r;
      }
    }
    ringLogf("[SOCKS] Cerrado %s:%u (tx=%lu B rx=%lu B)",
             host, (unsigned)port, (unsigned long)totalUp, (unsigned long)totalDn);
  }

cleanup:
  if (rfd >= 0) close(rfd);
  if (cfd >= 0) close(cfd);
  s_socksActive = s_socksActive - 1;
  vTaskDelete(nullptr);
}

static void hapServerTask(void*) {
  int fd8080 = createListener(8080);
  int fd8090 = createListener(8090);
  int fd1080 = createListener(1080);

  ringLogf("[HAP] Listeners en 192.168.0.3 -> :8080(%s) :8090(%s) :1080(%s)",
           fd8080 >= 0 ? "OK" : "ERR",
           fd8090 >= 0 ? "OK" : "ERR",
           fd1080 >= 0 ? "OK" : "ERR");

  for (;;) {
    fd_set rfds;
    FD_ZERO(&rfds);
    int maxfd = -1;
    if (fd8080 >= 0) { FD_SET(fd8080, &rfds); if (fd8080 > maxfd) maxfd = fd8080; }
    if (fd8090 >= 0) { FD_SET(fd8090, &rfds); if (fd8090 > maxfd) maxfd = fd8090; }
    if (fd1080 >= 0) { FD_SET(fd1080, &rfds); if (fd1080 > maxfd) maxfd = fd1080; }

    if (maxfd < 0) {
      vTaskDelay(pdMS_TO_TICKS(1000));
      continue;
    }

    struct timeval tv = {1, 0};
    int ready = select(maxfd + 1, &rfds, nullptr, nullptr, &tv);
    if (ready <= 0) continue;

    if (fd8080 >= 0 && FD_ISSET(fd8080, &rfds)) {
      struct sockaddr_in cli = {};
      socklen_t clen = sizeof(cli);
      int cfd = accept(fd8080, (struct sockaddr*)&cli, &clen);
      if (cfd >= 0) {
        handleHapHttpClient(cfd, 8080);
        close(cfd);
      }
    }

    if (fd8090 >= 0 && FD_ISSET(fd8090, &rfds)) {
      struct sockaddr_in cli = {};
      socklen_t clen = sizeof(cli);
      int cfd = accept(fd8090, (struct sockaddr*)&cli, &clen);
      if (cfd >= 0) {
        handleHapHttpClient(cfd, 8090);
        close(cfd);
      }
    }

    if (fd1080 >= 0 && FD_ISSET(fd1080, &rfds)) {
      struct sockaddr_in cli = {};
      socklen_t clen = sizeof(cli);
      int cfd = accept(fd1080, (struct sockaddr*)&cli, &clen);
      if (cfd >= 0) {
        if (s_socksActive < 2) {
          s_socksActive = s_socksActive + 1;
          if (xTaskCreate(socksRelayTask, "socks_rel", 4096, (void*)(intptr_t)cfd, 4, nullptr) != pdPASS) {
            s_socksActive = s_socksActive - 1;
            close(cfd);
          }
        } else {
          ringLogf("[SOCKS] Máximo de túneles simultáneos alcanzado (2)");
          close(cfd);
        }
      }
    }
  }
}

// ---------------------------------------------------------------------------
// Sondeo de puertos TCP en la IP de la HU (192.168.0.2) bajo demanda
// ---------------------------------------------------------------------------
static void huProbeTask(void*) {
  static const uint16_t PORTS[] = {22, 23, 80, 443, 5555, 6060, 8080, 8081, 8090, 9000};
  ringLogf("[PROBE] Escaneando puertos TCP en HU %u.%u.%u.%u sobre sl0...",
           s_huIp[0], s_huIp[1], s_huIp[2], s_huIp[3]);

  for (size_t i = 0; i < sizeof(PORTS) / sizeof(PORTS[0]); i++) {
    if (!btMipIsConnected()) {
      ringLogf("[PROBE] Cancelado: vínculo MIP cerrado");
      break;
    }
    int fd = socket(AF_INET, SOCK_STREAM, IPPROTO_TCP);
    if (fd < 0) continue;

    int flags = fcntl(fd, F_GETFL, 0);
    fcntl(fd, F_SETFL, flags | O_NONBLOCK);

    struct sockaddr_in addr = {};
    addr.sin_family = AF_INET;
    addr.sin_port   = htons(PORTS[i]);
    addr.sin_addr.s_addr = htonl(((uint32_t)s_huIp[0] << 24) | ((uint32_t)s_huIp[1] << 16) |
                                 ((uint32_t)s_huIp[2] << 8)  | (uint32_t)s_huIp[3]);

    int rc = connect(fd, (struct sockaddr*)&addr, sizeof(addr));
    if (rc == 0) {
      ringLogf("[PROBE] *** PUERTO %u ABIERTO en %u.%u.%u.%u ***",
               (unsigned)PORTS[i], s_huIp[0], s_huIp[1], s_huIp[2], s_huIp[3]);
    } else if (errno == EINPROGRESS) {
      fd_set wfds;
      FD_ZERO(&wfds);
      FD_SET(fd, &wfds);
      struct timeval tv = {0, 600000}; // 600 ms
      int sel = select(fd + 1, nullptr, &wfds, nullptr, &tv);
      if (sel > 0) {
        int soErr = 0;
        socklen_t slen = sizeof(soErr);
        getsockopt(fd, SOL_SOCKET, SO_ERROR, &soErr, &slen);
        if (soErr == 0) {
          ringLogf("[PROBE] *** PUERTO %u ABIERTO en %u.%u.%u.%u ***",
                   (unsigned)PORTS[i], s_huIp[0], s_huIp[1], s_huIp[2], s_huIp[3]);
        } else {
          ringLogf("[PROBE] Puerto %u cerrado (err=%d)", (unsigned)PORTS[i], soErr);
        }
      } else {
        ringLogf("[PROBE] Puerto %u timeout", (unsigned)PORTS[i]);
      }
    }
    close(fd);
    vTaskDelay(pdMS_TO_TICKS(50));
  }

  ringLogf("[PROBE] Escaneo finalizado.");
  s_probingHu = false;
  vTaskDelete(nullptr);
}

// ---------------------------------------------------------------------------
// Puente TCP bidireccional (Rendezvous Bridge) puerto 9009:
//   - Lado HU:   192.168.0.3:9009 (interfaz SLIP sl0)
//   - Lado PC:   <IP_WiFi>:9009   (interfaz WiFi STA — conexión saliente desde PC, sin firewall)
// Cuando ambos extremos conectan (en cualquier orden), el ESP32 puentea bytes
// en tiempo real para recibir reportes completos o abrir una consola /system/bin/sh.
// ---------------------------------------------------------------------------
static int createListenerOnIp(uint32_t ipHostOrder, uint16_t port) {
  int fd = socket(AF_INET, SOCK_STREAM, IPPROTO_TCP);
  if (fd < 0) return -1;

  int yes = 1;
  setsockopt(fd, SOL_SOCKET, SO_REUSEADDR, &yes, sizeof(yes));

  struct sockaddr_in addr = {};
  addr.sin_family      = AF_INET;
  addr.sin_port        = htons(port);
  addr.sin_addr.s_addr = htonl(ipHostOrder);

  if (bind(fd, (struct sockaddr*)&addr, sizeof(addr)) != 0) {
    ringLogf("[BRIDGE] bind puerto %u falló (errno=%d)", (unsigned)port, errno);
    close(fd);
    return -1;
  }
  if (listen(fd, 2) != 0) {
    close(fd);
    return -1;
  }
  return fd;
}

static void huBridgeTask(void*) {
  // Listener en SLIP (192.168.0.3:9009) y listener en todas las interfaces menos SLIP (INADDR_ANY:9010 -> WiFi)
  // Usamos 9009 en SLIP (para la HU) y 9010 en WiFi (para la PC) para evitar conflicto de bind en LwIP.
  int huListen = createListenerOnIp((192UL << 24) | (168UL << 16) | (0UL << 8) | 3UL, 9009);
  int pcListen = createListenerOnIp(INADDR_ANY, 9010);

  ringLogf("[BRIDGE] Puente HU<->PC listo: SLIP 192.168.0.3:9009(%s) <-> WiFi :9010(%s)",
           huListen >= 0 ? "OK" : "ERR",
           pcListen >= 0 ? "OK" : "ERR");

  int huFd = -1;
  int pcFd = -1;
  static uint8_t buf[512];

  for (;;) {
    fd_set rfds;
    FD_ZERO(&rfds);
    int maxfd = -1;

    if (huListen >= 0) { FD_SET(huListen, &rfds); if (huListen > maxfd) maxfd = huListen; }
    if (pcListen >= 0) { FD_SET(pcListen, &rfds); if (pcListen > maxfd) maxfd = pcListen; }
    if (huFd >= 0)     { FD_SET(huFd, &rfds);     if (huFd > maxfd)     maxfd = huFd; }
    if (pcFd >= 0)     { FD_SET(pcFd, &rfds);     if (pcFd > maxfd)     maxfd = pcFd; }

    if (maxfd < 0) {
      vTaskDelay(pdMS_TO_TICKS(1000));
      continue;
    }

    struct timeval tv = {1, 0};
    int ready = select(maxfd + 1, &rfds, nullptr, nullptr, &tv);
    if (ready <= 0) continue;

    // Aceptar conexión entrante de la Pathfinder (SLIP :9009)
    if (huListen >= 0 && FD_ISSET(huListen, &rfds)) {
      struct sockaddr_in cli = {};
      socklen_t clen = sizeof(cli);
      int nfd = accept(huListen, (struct sockaddr*)&cli, &clen);
      if (nfd >= 0) {
        if (huFd >= 0) close(huFd);
        huFd = nfd;
        ringLogf("[BRIDGE] Pathfinder conectada a 192.168.0.3:9009 (pc=%s)",
                 pcFd >= 0 ? "CONECTADA" : "esperando");
        if (pcFd >= 0) {
          const char* note = "[ESP32-BRIDGE] Pathfinder conectada al túnel.\n";
          send(pcFd, note, strlen(note), 0);
        }
      }
    }

    // Aceptar conexión entrante de la PC (WiFi :9010)
    if (pcListen >= 0 && FD_ISSET(pcListen, &rfds)) {
      struct sockaddr_in cli = {};
      socklen_t clen = sizeof(cli);
      int nfd = accept(pcListen, (struct sockaddr*)&cli, &clen);
      if (nfd >= 0) {
        if (pcFd >= 0) close(pcFd);
        pcFd = nfd;
        ringLogf("[BRIDGE] PC conectada a WiFi:9010 (hu=%s)",
                 huFd >= 0 ? "CONECTADA" : "esperando");
        const char* hello = (huFd >= 0)
            ? "[ESP32-BRIDGE] Conectado! Pathfinder ya está en línea.\n"
            : "[ESP32-BRIDGE] Conectado! Esperando a Pathfinder (pulsa ENVIAR A PC o CONSOLA PC)...\n";
        send(pcFd, hello, strlen(hello), 0);
      }
    }

    // Reenviar datos HU -> PC
    if (huFd >= 0 && FD_ISSET(huFd, &rfds)) {
      int r = recv(huFd, buf, sizeof(buf), 0);
      if (r <= 0) {
        ringLogf("[BRIDGE] Pathfinder cerró conexión :9009");
        close(huFd);
        huFd = -1;
        if (pcFd >= 0) {
          const char* bye = "\n[ESP32-BRIDGE] Pathfinder cerró la sesión.\n";
          send(pcFd, bye, strlen(bye), 0);
        }
      } else if (pcFd >= 0) {
        send(pcFd, buf, (size_t)r, 0);
      }
    }

    // Reenviar datos PC -> HU
    if (pcFd >= 0 && FD_ISSET(pcFd, &rfds)) {
      int r = recv(pcFd, buf, sizeof(buf), 0);
      if (r <= 0) {
        ringLogf("[BRIDGE] PC cerró conexión :9010");
        close(pcFd);
        pcFd = -1;
      } else if (huFd >= 0) {
        send(huFd, buf, (size_t)r, 0);
      }
    }
  }
}

// ---------------------------------------------------------------------------
// API pública
// ---------------------------------------------------------------------------
bool slipNetifStart() {
  if (!s_initSem) s_initSem = xSemaphoreCreateBinary();
  if (tcpip_callback(registerSlipNetifInTcpip, nullptr) != ERR_OK) {
    ringLogf("[SLIP] tcpip_callback falló");
    return false;
  }
  xSemaphoreTake(s_initSem, pdMS_TO_TICKS(2000));
  if (!s_netifReady) {
    ringLogf("[SLIP] No se pudo registrar interfaz sl0");
    return false;
  }

  ringLogf("[SLIP] Interfaz LwIP sl0 lista en 192.168.0.3/24");
  xTaskCreate(hapServerTask, "hap_srv", 5120, nullptr, 4, nullptr);
  xTaskCreate(huBridgeTask,  "hu_brg",  4096, nullptr, 4, nullptr);
  return true;
}

void slipNetifSetConfig(const char* gatewayUrl, const char* tetherUrl, const char* country) {
  if (gatewayUrl && gatewayUrl[0]) {
    snprintf(s_gatewayUrl, sizeof(s_gatewayUrl), "%s", gatewayUrl);
  }
  if (tetherUrl && tetherUrl[0]) {
    snprintf(s_tetherUrl, sizeof(s_tetherUrl), "%s", tetherUrl);
  }
  if (country && country[0]) {
    snprintf(s_country, sizeof(s_country), "%s", country);
  }
  ringLogf("[HAP] Config actualizada: gw='%s' tether='%s' country='%s'",
           s_gatewayUrl, s_tetherUrl, s_country);
}

bool slipNetifProbeHu() {
  if (!btMipIsConnected()) {
    ringLogf("[PROBE] Sin vínculo MIP activo");
    return false;
  }
  if (s_probingHu) return false;
  s_probingHu = true;
  if (xTaskCreate(huProbeTask, "hu_probe", 3072, nullptr, 3, nullptr) != pdPASS) {
    s_probingHu = false;
    return false;
  }
  return true;
}

uint32_t slipNetifRxPackets() { return s_rxPkts; }
uint32_t slipNetifTxPackets() { return s_txPkts; }

void slipNetifGetHuIp(char out[20]) {
  if (!s_huIpSeen) {
    snprintf(out, 20, "-");
  } else {
    snprintf(out, 20, "%u.%u.%u.%u", s_huIp[0], s_huIp[1], s_huIp[2], s_huIp[3]);
  }
}
