package a;

import java.io.IOException;
import java.io.InterruptedIOException;
import java.io.PrintStream;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.Socket;
import java.net.UnknownHostException;

/* loaded from: classes.dex */
class o implements Runnable {
    static PrintStream k = null;
    static c l = null;
    static int m = 65535;
    static int n = 180000;

    /* renamed from: a, reason: collision with root package name */
    DatagramSocket f18a;

    /* renamed from: b, reason: collision with root package name */
    DatagramSocket f19b;
    Socket c;
    int d;
    InetAddress e;
    Thread f;
    Thread g;
    Thread h;
    a.a.a i;
    long j;

    public o(InetAddress inetAddress, int i, Thread thread, Socket socket, a.a.a aVar) {
        this.h = thread;
        this.c = socket;
        this.i = aVar;
        this.f18a = new h(true, aVar.c(), inetAddress, i);
        this.d = this.f18a.getLocalPort();
        this.e = this.f18a.getLocalAddress();
        if (this.e.getHostAddress().equals("0.0.0.0")) {
            this.e = InetAddress.getLocalHost();
        }
        if (l == null) {
            this.f19b = new DatagramSocket();
        } else {
            this.f19b = new h(l, 0, null);
        }
    }

    public void a() {
        this.f19b.setSoTimeout(n);
        this.f18a.setSoTimeout(n);
        a("Starting UDP relay server on " + this.e + ":" + this.d);
        a("Remote socket " + this.f19b.getLocalAddress() + ":" + this.f19b.getLocalPort());
        this.f = new Thread(this, "pipe1");
        this.g = new Thread(this, "pipe2");
        this.j = System.currentTimeMillis();
        this.f.start();
        this.g.start();
    }

    public synchronized void b() {
        this.h = null;
        this.c = null;
        c();
    }

    @Override // java.lang.Runnable
    public void run() {
        try {
            if (Thread.currentThread().getName().equals("pipe1")) {
                a(this.f19b, this.f18a, false);
            } else {
                a(this.f18a, this.f19b, true);
            }
        } catch (IOException e) {
        } finally {
            c();
            a("UDP Pipe thread " + Thread.currentThread().getName() + " stopped.");
        }
    }

    private synchronized void c() {
        if (this.f != null) {
            a("Aborting UDP Relay Server");
            this.f19b.close();
            this.f18a.close();
            if (this.c != null) {
                try {
                    this.c.close();
                } catch (IOException e) {
                }
            }
            if (this.h != null) {
                this.h.interrupt();
            }
            this.f.interrupt();
            this.g.interrupt();
            this.f = null;
        }
    }

    private static void a(String str) {
        if (k != null) {
            k.println(str);
            k.flush();
        }
    }

    private void a(DatagramSocket datagramSocket, DatagramSocket datagramSocket2, boolean z) {
        byte[] bArr = new byte[m];
        DatagramPacket datagramPacket = new DatagramPacket(bArr, bArr.length);
        while (true) {
            try {
                datagramSocket.receive(datagramPacket);
                this.j = System.currentTimeMillis();
                if (this.i.a(datagramPacket, z)) {
                    datagramSocket2.send(datagramPacket);
                }
            } catch (InterruptedIOException e) {
                if (n == 0 || System.currentTimeMillis() - this.j >= n - 100) {
                    return;
                }
            } catch (UnknownHostException e2) {
                a("Dropping datagram for unknown host");
            }
            datagramPacket.setLength(bArr.length);
        }
    }
}
