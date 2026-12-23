package org.openit5.companion;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Pila RFC 1055 SLIP + IPv4 + ICMP + TCP HTTP en espacio de usuario (Java puro).
 *
 * Emula el extremo "teléfono" (192.168.0.3) frente al head unit Nissan/Infiniti IT Gen 5
 * (192.168.0.2) sobre un enlace Bluetooth Classic RFCOMM "MIP" sin requerir root ni ESP32.
 *
 * Puertos atendidos:
 *  - 8080 / 8090 : HAP (Handset Access Protocol) para mantener vivo el enlace MIP.
 *  - 8088        : API HTTP de OpenIT5 Store (/api/ping, /api/catalog, /api/download/<id>).
 */
public final class SlipTcpStack {

    // RFC 1055 SLIP
    private static final int SLIP_END     = 0xC0;
    private static final int SLIP_ESC     = 0xDB;
    private static final int SLIP_ESC_END = 0xDC;
    private static final int SLIP_ESC_ESC = 0xDD;

    // Direcciones IPv4 fijas del protocolo MIP/SLIP Nissan/Infiniti
    public static final int LOCAL_IP = (192 << 24) | (168 << 16) | 3; // 192.168.0.3

    // Flags TCP
    private static final int TCP_FIN = 0x01;
    private static final int TCP_SYN = 0x02;
    private static final int TCP_RST = 0x04;
    private static final int TCP_PSH = 0x08;
    private static final int TCP_ACK = 0x10;

    private static final int MSS = 1024;
    private static final int MAX_INFLIGHT = 4096;

    public interface LogSink {
        void onLog(String msg);
        void onHeadUnitInfo(String jsonBody);
    }

    public interface HttpHandler {
        HttpResponse handle(int dstPort, String method, String path, String body);
    }

    public static final class HttpResponse {
        public final int status;
        public final String statusText;
        public final String contentType;
        public final byte[] bodyBytes;
        public final File bodyFile;
        public final Map<String, String> extraHeaders = new HashMap<String, String>();

        public HttpResponse(int status, String statusText, String contentType, byte[] bodyBytes) {
            this.status = status;
            this.statusText = statusText;
            this.contentType = contentType;
            this.bodyBytes = bodyBytes != null ? bodyBytes : new byte[0];
            this.bodyFile = null;
        }

        public HttpResponse(int status, String statusText, String contentType, File bodyFile) {
            this.status = status;
            this.statusText = statusText;
            this.contentType = contentType;
            this.bodyBytes = null;
            this.bodyFile = bodyFile;
        }

        public static HttpResponse json(int status, String json) {
            return new HttpResponse(status, status == 200 ? "OK" : "Error",
                    "application/json; charset=utf-8", json.getBytes(StandardCharsets.UTF_8));
        }

        public static HttpResponse notFound(String msg) {
            return new HttpResponse(404, "Not Found", "text/plain; charset=utf-8",
                    msg.getBytes(StandardCharsets.UTF_8));
        }
    }

    private static final class TcpConn {
        final int peerIp;
        final int peerPort;
        final int localPort;
        long sndUna;
        long sndNxt;
        long rcvNxt;
        int peerWin = 8192;
        boolean synAckSent = false;
        boolean established = false;
        boolean reqHandled = false;
        boolean finSent = false;
        boolean closed = false;
        long lastActivityMs = System.currentTimeMillis();
        long lastTxMs = 0L;
        int retries = 0;

        final ByteArrayOutputStream reqBuf = new ByteArrayOutputStream();
        // Cola de respuesta: prefijo en memoria (headers + cuerpo pequeño) + stream opcional de archivo
        byte[] txHead = null;
        int txHeadOff = 0;
        InputStream txFileStream = null;
        // Buffer de datos en vuelo [sndUna .. sndNxt) para retransmisión confiable
        final ByteArrayOutputStream inFlight = new ByteArrayOutputStream();
        boolean finQueued = false;

        TcpConn(int peerIp, int peerPort, int localPort, long initSeq, long peerSeq) {
            this.peerIp = peerIp;
            this.peerPort = peerPort;
            this.localPort = localPort;
            this.sndUna = initSeq;
            this.sndNxt = initSeq;
            this.rcvNxt = (peerSeq + 1L) & 0xFFFFFFFFL;
        }

        void closeStream() {
            if (txFileStream != null) {
                try { txFileStream.close(); } catch (Exception ignored) {}
                txFileStream = null;
            }
        }
    }

    private final OutputStream slipOut;
    private final HttpHandler httpHandler;
    private final LogSink logSink;
    private final Object txLock = new Object();
    private final Map<String, TcpConn> conns = new HashMap<String, TcpConn>();

    private final ByteArrayOutputStream rxFrame = new ByteArrayOutputStream(2048);
    private boolean rxEscaped = false;
    private int ipIdCounter = 1;
    private long seqSeed = 0x10203040L;

    public long rxFramesCount = 0;
    public long txFramesCount = 0;

    public SlipTcpStack(OutputStream slipOut, HttpHandler httpHandler, LogSink logSink) {
        this.slipOut = slipOut;
        this.httpHandler = httpHandler;
        this.logSink = logSink;
    }

    /** Alimenta bytes crudos leídos del socket RFCOMM Bluetooth. */
    public void feedBytes(byte[] buf, int len) throws IOException {
        for (int i = 0; i < len; i++) {
            int b = buf[i] & 0xFF;
            if (b == SLIP_END) {
                if (rxFrame.size() > 0) {
                    byte[] pkt = rxFrame.toByteArray();
                    rxFrame.reset();
                    rxEscaped = false;
                    rxFramesCount++;
                    handleIpv4Packet(pkt);
                }
            } else if (rxEscaped) {
                rxEscaped = false;
                if (b == SLIP_ESC_END) rxFrame.write(SLIP_END);
                else if (b == SLIP_ESC_ESC) rxFrame.write(SLIP_ESC);
                else rxFrame.write(b);
            } else if (b == SLIP_ESC) {
                rxEscaped = true;
            } else {
                if (rxFrame.size() < 4096) {
                    rxFrame.write(b);
                }
            }
        }
    }

    /** Llamar cada ~250 ms para retransmisión TCP y limpieza de conexiones inactivas. */
    public synchronized void onTick() {
        long now = System.currentTimeMillis();
        List<String> toRemove = new ArrayList<String>();
        for (Map.Entry<String, TcpConn> entry : conns.entrySet()) {
            TcpConn c = entry.getValue();
            if (c.closed || (now - c.lastActivityMs > 45000L)) {
                c.closeStream();
                toRemove.add(entry.getKey());
                continue;
            }
            // Retransmisión si hay bytes en vuelo sin ACK tras 600 ms
            if (c.inFlight.size() > 0 && (now - c.lastTxMs > 600L)) {
                if (c.retries >= 8) {
                    c.closeStream();
                    toRemove.add(entry.getKey());
                    continue;
                }
                c.retries++;
                c.lastTxMs = now;
                byte[] inflightBytes = c.inFlight.toByteArray();
                int chunk = Math.min(MSS, inflightBytes.length);
                try {
                    sendTcpSegment(c.peerIp, c.localPort, c.peerPort,
                            c.sndUna, c.rcvNxt, TCP_ACK | TCP_PSH, inflightBytes, 0, chunk, false);
                } catch (IOException ignored) {}
            } else if (c.finSent && !c.closed && (now - c.lastTxMs > 1200L) && c.retries < 4) {
                c.retries++;
                c.lastTxMs = now;
                try {
                    sendTcpSegment(c.peerIp, c.localPort, c.peerPort,
                            (c.sndNxt - 1L) & 0xFFFFFFFFL, c.rcvNxt, TCP_FIN | TCP_ACK, null, 0, 0, false);
                } catch (IOException ignored) {}
            }
        }
        for (int i = 0; i < toRemove.size(); i++) {
            conns.remove(toRemove.get(i));
        }
    }

    public synchronized void closeAll() {
        for (TcpConn c : conns.values()) {
            c.closeStream();
        }
        conns.clear();
    }

    private void handleIpv4Packet(byte[] pkt) throws IOException {
        if (pkt.length < 20) return;
        int ver = (pkt[0] >> 4) & 0x0F;
        int ihl = (pkt[0] & 0x0F) * 4;
        if (ver != 4 || ihl < 20 || pkt.length < ihl) return;

        int totalLen = ((pkt[2] & 0xFF) << 8) | (pkt[3] & 0xFF);
        if (totalLen < ihl || totalLen > pkt.length) {
            totalLen = pkt.length;
        }
        int proto = pkt[9] & 0xFF;
        int srcIp = readInt32(pkt, 12);
        int dstIp = readInt32(pkt, 16);

        if (proto == 1) {
            handleIcmp(pkt, ihl, totalLen - ihl, srcIp, dstIp);
        } else if (proto == 6) {
            handleTcp(pkt, ihl, totalLen - ihl, srcIp, dstIp);
        }
    }

    private void handleIcmp(byte[] pkt, int off, int len, int srcIp, int dstIp) throws IOException {
        if (len < 8) return;
        int type = pkt[off] & 0xFF;
        if (type != 8) return; // Solo Echo Request
        byte[] reply = new byte[len];
        System.arraycopy(pkt, off, reply, 0, len);
        reply[0] = 0; // Echo Reply
        reply[2] = 0;
        reply[3] = 0;
        int csum = onesComplementChecksum(reply, 0, len, 0);
        reply[2] = (byte) ((csum >> 8) & 0xFF);
        reply[3] = (byte) (csum & 0xFF);
        sendIpv4(dstIp, srcIp, 1, reply, 0, len);
    }

    private synchronized void handleTcp(byte[] pkt, int off, int len, int srcIp, int dstIp) throws IOException {
        if (len < 20) return;
        int srcPort = readUint16(pkt, off);
        int dstPort = readUint16(pkt, off + 2);
        long seq    = readUint32(pkt, off + 4);
        long ack    = readUint32(pkt, off + 8);
        int dataOff = ((pkt[off + 12] >> 4) & 0x0F) * 4;
        int flags   = pkt[off + 13] & 0xFF;
        int win     = readUint16(pkt, off + 14);
        if (dataOff < 20 || dataOff > len) return;

        int payloadOff = off + dataOff;
        int payloadLen = len - dataOff;
        String key = srcIp + ":" + srcPort + "->" + dstPort;

        if ((flags & TCP_RST) != 0) {
            TcpConn c = conns.remove(key);
            if (c != null) c.closeStream();
            return;
        }

        if ((flags & TCP_SYN) != 0 && (flags & TCP_ACK) == 0) {
            // Solo aceptamos puertos HAP (8080/8090) y OpenIT5 Store (8088)
            if (dstPort != 8080 && dstPort != 8090 && dstPort != 8088) {
                sendTcpSegment(srcIp, dstPort, srcPort, 0, (seq + 1L) & 0xFFFFFFFFL, TCP_RST | TCP_ACK, null, 0, 0, false);
                return;
            }
            TcpConn old = conns.remove(key);
            if (old != null) old.closeStream();

            seqSeed = (seqSeed + 65537L) & 0xFFFFFFFFL;
            TcpConn c = new TcpConn(srcIp, srcPort, dstPort, seqSeed, seq);
            c.peerWin = Math.max(1024, win);
            c.synAckSent = true;
            c.sndNxt = (c.sndUna + 1L) & 0xFFFFFFFFL;
            c.lastTxMs = System.currentTimeMillis();
            conns.put(key, c);

            sendTcpSegment(srcIp, dstPort, srcPort, c.sndUna, c.rcvNxt, TCP_SYN | TCP_ACK, null, 0, 0, true);
            return;
        }

        TcpConn c = conns.get(key);
        if (c == null) {
            if ((flags & TCP_FIN) != 0) {
                sendTcpSegment(srcIp, dstPort, srcPort, ack, (seq + 1L) & 0xFFFFFFFFL, TCP_ACK, null, 0, 0, false);
            }
            return;
        }

        c.lastActivityMs = System.currentTimeMillis();
        c.peerWin = Math.max(512, win);

        // Procesa ACK recibido
        if ((flags & TCP_ACK) != 0) {
            if (!c.established && c.synAckSent && ack == c.sndNxt) {
                c.established = true;
                c.sndUna = ack;
            } else {
                long acked = (ack - c.sndUna) & 0xFFFFFFFFL;
                int curInFlight = c.inFlight.size();
                if (acked > 0 && acked <= curInFlight) {
                    byte[] rem = c.inFlight.toByteArray();
                    c.inFlight.reset();
                    if (acked < rem.length) {
                        c.inFlight.write(rem, (int) acked, rem.length - (int) acked);
                    }
                    c.sndUna = ack;
                    c.retries = 0;
                } else if (c.finSent && ack == c.sndNxt) {
                    c.sndUna = ack;
                    if ((flags & TCP_FIN) == 0) {
                        c.closed = true;
                        c.closeStream();
                        conns.remove(key);
                        return;
                    }
                }
            }
        }

        // Procesa payload entrante
        if (payloadLen > 0) {
            if (seq == c.rcvNxt) {
                c.reqBuf.write(pkt, payloadOff, payloadLen);
                c.rcvNxt = (c.rcvNxt + payloadLen) & 0xFFFFFFFFL;
            }
            // ACK inmediato de datos recibidos
            sendTcpSegment(c.peerIp, c.localPort, c.peerPort, c.sndNxt, c.rcvNxt, TCP_ACK, null, 0, 0, false);

            if (!c.reqHandled) {
                tryDispatchHttpRequest(c);
            }
        }

        // Bombea ventana de salida si hay respuesta pendiente
        if (c.reqHandled && !c.finSent) {
            pumpSend(c);
        }

        // Procesa FIN del cliente
        if ((flags & TCP_FIN) != 0) {
            if (((seq + payloadLen) & 0xFFFFFFFFL) == c.rcvNxt) {
                c.rcvNxt = (c.rcvNxt + 1L) & 0xFFFFFFFFL;
            }
            if (!c.finSent) {
                c.finSent = true;
                long finSeq = c.sndNxt;
                c.sndNxt = (c.sndNxt + 1L) & 0xFFFFFFFFL;
                c.lastTxMs = System.currentTimeMillis();
                sendTcpSegment(c.peerIp, c.localPort, c.peerPort, finSeq, c.rcvNxt, TCP_FIN | TCP_ACK, null, 0, 0, false);
            } else {
                sendTcpSegment(c.peerIp, c.localPort, c.peerPort, c.sndNxt, c.rcvNxt, TCP_ACK, null, 0, 0, false);
                c.closed = true;
                c.closeStream();
                conns.remove(key);
            }
        }
    }

    private void tryDispatchHttpRequest(TcpConn c) throws IOException {
        byte[] raw = c.reqBuf.toByteArray();
        int hdrEnd = indexOfHeaderEnd(raw);
        if (hdrEnd < 0) return;

        String headerStr = new String(raw, 0, hdrEnd, StandardCharsets.ISO_8859_1);
        String[] lines = headerStr.split("\r\n");
        if (lines.length == 0) return;

        String[] reqLine = lines[0].split(" ");
        if (reqLine.length < 2) return;
        String method = reqLine[0].trim().toUpperCase(Locale.US);
        String path = reqLine[1].trim();

        int contentLen = 0;
        for (int i = 1; i < lines.length; i++) {
            int colon = lines[i].indexOf(':');
            if (colon > 0) {
                String k = lines[i].substring(0, colon).trim().toLowerCase(Locale.US);
                if ("content-length".equals(k)) {
                    try { contentLen = Integer.parseInt(lines[i].substring(colon + 1).trim()); } catch (Exception ignored) {}
                }
            }
        }

        int bodyStart = hdrEnd + 4;
        if (raw.length - bodyStart < contentLen) {
            return; // Espera el resto del cuerpo POST
        }
        String body = contentLen > 0
                ? new String(raw, bodyStart, contentLen, StandardCharsets.UTF_8) : "";

        c.reqHandled = true;
        c.reqBuf.reset();

        HttpResponse resp = dispatchBuiltInOrCustom(c.localPort, method, path, body);
        queueHttpResponse(c, resp);
    }

    private HttpResponse dispatchBuiltInOrCustom(int port, String method, String path, String body) {
        // Puertos HAP (8080/8090): handshake OEM Nissan/Infiniti para mantener vivo MIP/SLIP
        if (port == 8080 || port == 8090) {
            if (logSink != null) logSink.onLog("HAP :" + port + " " + method + " " + path);
            if (path.contains("headUnitInformation")) {
                if (logSink != null && body.length() > 0) {
                    logSink.onHeadUnitInfo(body);
                }
                return HttpResponse.json(200, "{\"status\":\"ok\",\"result\":\"0\"}");
            }
            if (path.contains("handsetProfile")) {
                return HttpResponse.json(200,
                        "{\"handsetProfile\":{\"brand\":\"Android\",\"model\":\"OpenIT5\",\"os\":\"Android\",\"version\":\"14\"}}");
            }
            return HttpResponse.json(200, "{\"status\":\"ok\"}");
        }

        if (httpHandler != null) {
            return httpHandler.handle(port, method, path, body);
        }
        return HttpResponse.notFound("No handler");
    }

    private void queueHttpResponse(TcpConn c, HttpResponse resp) throws IOException {
        long bodyLen = (resp.bodyFile != null) ? resp.bodyFile.length() : resp.bodyBytes.length;
        StringBuilder hdr = new StringBuilder(256);
        hdr.append("HTTP/1.1 ").append(resp.status).append(' ').append(resp.statusText).append("\r\n");
        hdr.append("Content-Type: ").append(resp.contentType).append("\r\n");
        hdr.append("Content-Length: ").append(bodyLen).append("\r\n");
        hdr.append("Connection: close\r\n");
        for (Map.Entry<String, String> h : resp.extraHeaders.entrySet()) {
            hdr.append(h.getKey()).append(": ").append(h.getValue()).append("\r\n");
        }
        hdr.append("\r\n");

        byte[] hdrBytes = hdr.toString().getBytes(StandardCharsets.ISO_8859_1);
        if (resp.bodyFile != null) {
            c.txHead = hdrBytes;
            c.txHeadOff = 0;
            c.txFileStream = new FileInputStream(resp.bodyFile);
        } else {
            byte[] combined = new byte[hdrBytes.length + resp.bodyBytes.length];
            System.arraycopy(hdrBytes, 0, combined, 0, hdrBytes.length);
            System.arraycopy(resp.bodyBytes, 0, combined, hdrBytes.length, resp.bodyBytes.length);
            c.txHead = combined;
            c.txHeadOff = 0;
            c.txFileStream = null;
        }
        c.finQueued = true;
        pumpSend(c);
    }

    private void pumpSend(TcpConn c) throws IOException {
        int maxWin = Math.min(c.peerWin, MAX_INFLIGHT);
        while (c.inFlight.size() < maxWin) {
            int avail = Math.min(MSS, maxWin - c.inFlight.size());
            byte[] chunk = readNextTxChunk(c, avail);
            if (chunk == null || chunk.length == 0) {
                break;
            }
            long segSeq = c.sndNxt;
            c.inFlight.write(chunk, 0, chunk.length);
            c.sndNxt = (c.sndNxt + chunk.length) & 0xFFFFFFFFL;
            c.lastTxMs = System.currentTimeMillis();
            sendTcpSegment(c.peerIp, c.localPort, c.peerPort, segSeq, c.rcvNxt,
                    TCP_ACK | TCP_PSH, chunk, 0, chunk.length, false);
        }

        // Si ya no queda nada por leer ni en vuelo, envía FIN+ACK
        if (c.finQueued && !c.finSent && !hasMoreTx(c) && c.inFlight.size() == 0) {
            c.finSent = true;
            long finSeq = c.sndNxt;
            c.sndNxt = (c.sndNxt + 1L) & 0xFFFFFFFFL;
            c.lastTxMs = System.currentTimeMillis();
            sendTcpSegment(c.peerIp, c.localPort, c.peerPort, finSeq, c.rcvNxt,
                    TCP_FIN | TCP_ACK, null, 0, 0, false);
        }
    }

    private boolean hasMoreTx(TcpConn c) {
        return (c.txHead != null && c.txHeadOff < c.txHead.length) || (c.txFileStream != null);
    }

    private byte[] readNextTxChunk(TcpConn c, int maxLen) throws IOException {
        if (maxLen <= 0) return null;
        if (c.txHead != null && c.txHeadOff < c.txHead.length) {
            int take = Math.min(maxLen, c.txHead.length - c.txHeadOff);
            byte[] out = new byte[take];
            System.arraycopy(c.txHead, c.txHeadOff, out, 0, take);
            c.txHeadOff += take;
            if (c.txHeadOff >= c.txHead.length) {
                c.txHead = null;
                c.txHeadOff = 0;
            }
            return out;
        }
        if (c.txFileStream != null) {
            byte[] buf = new byte[maxLen];
            int n = c.txFileStream.read(buf, 0, maxLen);
            if (n <= 0) {
                c.closeStream();
                return null;
            }
            if (n == maxLen) return buf;
            byte[] trimmed = new byte[n];
            System.arraycopy(buf, 0, trimmed, 0, n);
            return trimmed;
        }
        return null;
    }

    private void sendTcpSegment(int dstIp, int srcPort, int dstPort, long seq, long ack,
                                int flags, byte[] payload, int payOff, int payLen,
                                boolean includeMssOption) throws IOException {
        int tcpHdrLen = includeMssOption ? 24 : 20;
        byte[] seg = new byte[tcpHdrLen + payLen];

        writeUint16(seg, 0, srcPort);
        writeUint16(seg, 2, dstPort);
        writeUint32(seg, 4, seq);
        writeUint32(seg, 8, ack);
        seg[12] = (byte) ((tcpHdrLen / 4) << 4);
        seg[13] = (byte) (flags & 0xFF);
        writeUint16(seg, 14, 8192); // Ventana local
        writeUint16(seg, 16, 0);    // Checksum placeholder
        writeUint16(seg, 18, 0);    // Urgent ptr
        if (includeMssOption) {
            seg[20] = 0x02; // MSS option kind
            seg[21] = 0x04; // Length 4
            seg[22] = (byte) ((MSS >> 8) & 0xFF);
            seg[23] = (byte) (MSS & 0xFF);
        }
        if (payload != null && payLen > 0) {
            System.arraycopy(payload, payOff, seg, tcpHdrLen, payLen);
        }

        // Pseudo-header IPv4 + checksum TCP
        int pseudoSum = 0;
        pseudoSum += (LOCAL_IP >>> 16) & 0xFFFF;
        pseudoSum += LOCAL_IP & 0xFFFF;
        pseudoSum += (dstIp >>> 16) & 0xFFFF;
        pseudoSum += dstIp & 0xFFFF;
        pseudoSum += 6; // TCP proto
        pseudoSum += seg.length;

        int csum = onesComplementChecksum(seg, 0, seg.length, pseudoSum);
        writeUint16(seg, 16, csum);

        sendIpv4(LOCAL_IP, dstIp, 6, seg, 0, seg.length);
    }

    private void sendIpv4(int srcIp, int dstIp, int proto, byte[] payload, int off, int len) throws IOException {
        int totalLen = 20 + len;
        byte[] ip = new byte[totalLen];
        ip[0] = 0x45; // IPv4, IHL=5 (20 bytes)
        ip[1] = 0x00;
        writeUint16(ip, 2, totalLen);
        writeUint16(ip, 4, (ipIdCounter++) & 0xFFFF);
        writeUint16(ip, 6, 0x4000); // Don't Fragment
        ip[8] = 64; // TTL
        ip[9] = (byte) (proto & 0xFF);
        writeUint16(ip, 10, 0);
        writeUint32(ip, 12, srcIp & 0xFFFFFFFFL);
        writeUint32(ip, 16, dstIp & 0xFFFFFFFFL);
        int ipCsum = onesComplementChecksum(ip, 0, 20, 0);
        writeUint16(ip, 10, ipCsum);
        System.arraycopy(payload, off, ip, 20, len);

        sendSlipFrame(ip);
    }

    private void sendSlipFrame(byte[] pkt) throws IOException {
        ByteArrayOutputStream encoded = new ByteArrayOutputStream(pkt.length + 16);
        encoded.write(SLIP_END);
        for (int i = 0; i < pkt.length; i++) {
            int b = pkt[i] & 0xFF;
            if (b == SLIP_END) {
                encoded.write(SLIP_ESC);
                encoded.write(SLIP_ESC_END);
            } else if (b == SLIP_ESC) {
                encoded.write(SLIP_ESC);
                encoded.write(SLIP_ESC_ESC);
            } else {
                encoded.write(b);
            }
        }
        encoded.write(SLIP_END);
        byte[] outBytes = encoded.toByteArray();
        synchronized (txLock) {
            slipOut.write(outBytes);
            slipOut.flush();
            txFramesCount++;
        }
    }

    private static int indexOfHeaderEnd(byte[] data) {
        for (int i = 0; i <= data.length - 4; i++) {
            if (data[i] == '\r' && data[i + 1] == '\n' && data[i + 2] == '\r' && data[i + 3] == '\n') {
                return i;
            }
        }
        return -1;
    }

    private static int onesComplementChecksum(byte[] data, int off, int len, int initSum) {
        int sum = initSum;
        int i = off;
        int end = off + len;
        while (i + 1 < end) {
            sum += ((data[i] & 0xFF) << 8) | (data[i + 1] & 0xFF);
            i += 2;
        }
        if (i < end) {
            sum += (data[i] & 0xFF) << 8;
        }
        while ((sum >>> 16) != 0) {
            sum = (sum & 0xFFFF) + (sum >>> 16);
        }
        return (~sum) & 0xFFFF;
    }

    private static int readUint16(byte[] b, int o) {
        return ((b[o] & 0xFF) << 8) | (b[o + 1] & 0xFF);
    }

    private static int readInt32(byte[] b, int o) {
        return ((b[o] & 0xFF) << 24) | ((b[o + 1] & 0xFF) << 16)
                | ((b[o + 2] & 0xFF) << 8) | (b[o + 3] & 0xFF);
    }

    private static long readUint32(byte[] b, int o) {
        return readInt32(b, o) & 0xFFFFFFFFL;
    }

    private static void writeUint16(byte[] b, int o, int v) {
        b[o] = (byte) ((v >> 8) & 0xFF);
        b[o + 1] = (byte) (v & 0xFF);
    }

    private static void writeUint32(byte[] b, int o, long v) {
        b[o]     = (byte) ((v >> 24) & 0xFF);
        b[o + 1] = (byte) ((v >> 16) & 0xFF);
        b[o + 2] = (byte) ((v >> 8) & 0xFF);
        b[o + 3] = (byte) (v & 0xFF);
    }
}
