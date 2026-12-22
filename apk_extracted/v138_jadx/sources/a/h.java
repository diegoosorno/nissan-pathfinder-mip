package a;

import java.io.ByteArrayInputStream;
import java.io.InterruptedIOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;

/* loaded from: classes.dex */
public class h extends DatagramSocket {

    /* renamed from: a, reason: collision with root package name */
    InetAddress f10a;

    /* renamed from: b, reason: collision with root package name */
    int f11b;
    j c;
    n d;
    private boolean e;

    public h() {
        this(c.j, 0, null);
    }

    public h(c cVar, int i, InetAddress inetAddress) {
        super(i, inetAddress);
        this.e = false;
        if (cVar == null) {
            throw new k(65536);
        }
        if (!(cVar instanceof j)) {
            throw new k(-1, "Datagram Socket needs Proxy version 5");
        }
        if (cVar.i != null) {
            throw new k(393216, "Datagram Sockets do not support proxy chaining.");
        }
        this.c = (j) cVar.b();
        e c = this.c.c(super.getLocalAddress(), super.getLocalPort());
        this.f10a = c.f6a;
        if (this.f10a.getHostAddress().equals("0.0.0.0")) {
            this.f10a = this.c.f3b;
        }
        this.f11b = c.c;
        this.d = this.c.l;
    }

    h(boolean z, n nVar, InetAddress inetAddress, int i) {
        this.e = false;
        this.e = z;
        this.f10a = inetAddress;
        this.f11b = i;
        this.d = nVar;
        this.c = null;
    }

    @Override // java.net.DatagramSocket
    public void send(DatagramPacket datagramPacket) {
        if (!this.e && this.c.a(datagramPacket.getAddress())) {
            super.send(datagramPacket);
            return;
        }
        byte[] a2 = a(datagramPacket.getAddress(), datagramPacket.getPort());
        byte[] bArr = new byte[a2.length + datagramPacket.getLength()];
        byte[] data = datagramPacket.getData();
        System.arraycopy(a2, 0, bArr, 0, a2.length);
        System.arraycopy(data, 0, bArr, a2.length, datagramPacket.getLength());
        if (this.d != null) {
            bArr = this.d.a(bArr, true);
        }
        super.send(new DatagramPacket(bArr, bArr.length, this.f10a, this.f11b));
    }

    @Override // java.net.DatagramSocket
    public void receive(DatagramPacket datagramPacket) {
        super.receive(datagramPacket);
        if (this.e) {
            int length = datagramPacket.getLength();
            int soTimeout = getSoTimeout();
            long currentTimeMillis = System.currentTimeMillis();
            while (true) {
                if (!this.f10a.equals(datagramPacket.getAddress()) || this.f11b != datagramPacket.getPort()) {
                    datagramPacket.setLength(length);
                    if (soTimeout != 0) {
                        int currentTimeMillis2 = soTimeout - ((int) (System.currentTimeMillis() - currentTimeMillis));
                        if (currentTimeMillis2 <= 0) {
                            throw new InterruptedIOException("In Socks5DatagramSocket->receive()");
                        }
                        setSoTimeout(currentTimeMillis2);
                    }
                    super.receive(datagramPacket);
                } else if (soTimeout != 0) {
                    setSoTimeout(soTimeout);
                }
            }
        } else if (!this.f10a.equals(datagramPacket.getAddress()) || this.f11b != datagramPacket.getPort()) {
            return;
        }
        byte[] data = datagramPacket.getData();
        if (this.d != null) {
            data = this.d.a(data, false);
        }
        ByteArrayInputStream byteArrayInputStream = new ByteArrayInputStream(data, 0, datagramPacket.getLength());
        i iVar = new i(byteArrayInputStream);
        datagramPacket.setPort(iVar.c);
        datagramPacket.setAddress(iVar.a());
        int available = byteArrayInputStream.available();
        System.arraycopy(data, (datagramPacket.getLength() + 0) - available, data, 0, available);
        datagramPacket.setLength(available);
    }

    @Override // java.net.DatagramSocket
    public int getLocalPort() {
        return this.e ? super.getLocalPort() : this.f11b;
    }

    @Override // java.net.DatagramSocket
    public InetAddress getLocalAddress() {
        return this.e ? super.getLocalAddress() : this.f10a;
    }

    @Override // java.net.DatagramSocket, java.io.Closeable, java.lang.AutoCloseable
    public void close() {
        if (!this.e) {
            this.c.d();
        }
        super.close();
    }

    private byte[] a(InetAddress inetAddress, int i) {
        i iVar = new i(0, inetAddress, i);
        iVar.h[0] = 0;
        return iVar.h;
    }
}
