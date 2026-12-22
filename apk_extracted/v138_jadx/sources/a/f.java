package a;

import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.io.InterruptedIOException;
import java.io.OutputStream;
import java.io.PrintStream;
import java.io.PushbackInputStream;
import java.net.ConnectException;
import java.net.InetAddress;
import java.net.NoRouteToHostException;
import java.net.ServerSocket;
import java.net.Socket;

/* loaded from: classes.dex */
public class f implements Runnable {
    static c r;

    /* renamed from: a, reason: collision with root package name */
    a.a.a f8a;

    /* renamed from: b, reason: collision with root package name */
    e f9b;
    Socket c;
    Socket d;
    ServerSocket e;
    o f;
    InputStream g;
    InputStream h;
    OutputStream i;
    OutputStream j;
    int k;
    Thread l;
    Thread m;
    long n;
    static int o = 180000;
    static int p = 180000;
    static PrintStream q = null;
    static final String[] s = {"CONNECT", "BIND", "UDP_ASSOCIATE"};

    public f(a.a.a aVar) {
        this.f9b = null;
        this.c = null;
        this.d = null;
        this.e = null;
        this.f = null;
        this.f8a = aVar;
    }

    f(a.a.a aVar, Socket socket) {
        this.f9b = null;
        this.c = null;
        this.d = null;
        this.e = null;
        this.f = null;
        this.f8a = aVar;
        this.c = socket;
        this.k = 0;
    }

    public void a(int i) {
        a(i, 5, null);
    }

    public void a(int i, int i2, InetAddress inetAddress) {
        try {
            this.e = new ServerSocket(i, i2, inetAddress);
            a("Starting SOCKS Proxy on:" + this.e.getInetAddress().getHostAddress() + ":" + this.e.getLocalPort());
            while (true) {
                Socket accept = this.e.accept();
                a("Accepted from:" + accept.getInetAddress().getHostName() + ":" + accept.getPort());
                new Thread(new f(this.f8a, accept)).start();
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public void a() {
        try {
            if (this.e != null) {
                this.e.close();
            }
        } catch (IOException e) {
        }
    }

    @Override // java.lang.Runnable
    public void run() {
        switch (this.k) {
            case 0:
                try {
                    try {
                        b();
                        d();
                        if (this.f8a != null) {
                            this.f8a.d();
                        }
                        a("Main thread(client->remote)stopped.");
                        return;
                    } catch (IOException e) {
                        a(e);
                        d();
                        if (this.f8a != null) {
                            this.f8a.d();
                        }
                        a("Main thread(client->remote)stopped.");
                        return;
                    }
                } catch (Throwable th) {
                    d();
                    if (this.f8a != null) {
                        this.f8a.d();
                    }
                    a("Main thread(client->remote)stopped.");
                    throw th;
                }
            case 1:
                try {
                    c();
                    this.k = 2;
                    this.l.interrupt();
                    a(this.h, this.i);
                    return;
                } catch (IOException e2) {
                    a(e2);
                    return;
                } finally {
                    d();
                    a("Accept thread(remote->client) stopped");
                }
            case 2:
                try {
                    a(this.h, this.i);
                    return;
                } catch (IOException e3) {
                    return;
                } finally {
                    d();
                    a("Support thread(remote->client) stopped");
                }
            case 3:
                return;
            default:
                a("Unexpected MODE " + this.k);
                return;
        }
    }

    private void b() {
        this.c.setSoTimeout(o);
        try {
            this.f8a = this.f8a.a(this.c);
            if (this.f8a == null) {
                a("Authentication failed");
                return;
            }
            this.g = this.f8a.a();
            this.i = this.f8a.b();
            this.f9b = a(this.g);
            b(this.f9b);
        } catch (IOException e) {
            a("Auth throwed exception:" + e);
            this.f8a = null;
        }
    }

    private void b(e eVar) {
        if (!this.f8a.a(eVar)) {
            throw new k(1);
        }
        if (eVar.f6a == null) {
            if (eVar instanceof i) {
                eVar.f6a = InetAddress.getByName(eVar.e);
            } else {
                throw new k(1);
            }
        }
        a(eVar);
        switch (eVar.d) {
            case 1:
                c(eVar);
                return;
            case 2:
                d(eVar);
                return;
            case 3:
                e(eVar);
                return;
            default:
                throw new k(7);
        }
    }

    private void a(IOException iOException) {
        int i;
        if (this.f9b != null && this.k != 3 && this.k != 2) {
            if (iOException instanceof k) {
                i = ((k) iOException).d;
            } else if (iOException instanceof NoRouteToHostException) {
                i = 4;
            } else if (iOException instanceof ConnectException) {
                i = 5;
            } else {
                i = iOException instanceof InterruptedIOException ? 6 : 1;
            }
            if (i > 8 || i < 0) {
                i = 1;
            }
            c(i);
        }
    }

    /* JADX WARN: Removed duplicated region for block: B:25:0x00aa  */
    /* JADX WARN: Removed duplicated region for block: B:28:0x00b7  */
    /* JADX WARN: Removed duplicated region for block: B:31:0x00f1  */
    /* JADX WARN: Removed duplicated region for block: B:33:0x00ea  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct add '--show-bad-code' argument
    */
    private void c(a.e r10) {
        /*
            Method dump skipped, instructions count: 298
            To view this dump add '--comments-level debug' option
        */
        throw new UnsupportedOperationException("Method not decompiled: a.f.c(a.e):void");
    }

    /* JADX WARN: Code restructure failed: missing block: B:15:0x0084, code lost:
    
        if (r7.k == 2) goto L18;
     */
    /* JADX WARN: Code restructure failed: missing block: B:16:0x0086, code lost:
    
        return;
     */
    /* JADX WARN: Code restructure failed: missing block: B:18:0x00aa, code lost:
    
        r7.j.write(r0);
     */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct add '--show-bad-code' argument
    */
    private void d(a.e r8) {
        /*
            r7 = this;
            r6 = 2
            r5 = 1
            r1 = 0
            a.c r0 = a.f.r
            if (r0 != 0) goto L87
            java.net.ServerSocket r0 = new java.net.ServerSocket
            r0.<init>(r1)
            r7.e = r0
        Le:
            java.net.ServerSocket r0 = r7.e
            int r2 = a.f.p
            r0.setSoTimeout(r2)
            java.lang.StringBuilder r0 = new java.lang.StringBuilder
            r0.<init>()
            java.lang.String r2 = "Trying accept on "
            java.lang.StringBuilder r0 = r0.append(r2)
            java.net.ServerSocket r2 = r7.e
            java.net.InetAddress r2 = r2.getInetAddress()
            java.lang.StringBuilder r0 = r0.append(r2)
            java.lang.String r2 = ":"
            java.lang.StringBuilder r0 = r0.append(r2)
            java.net.ServerSocket r2 = r7.e
            int r2 = r2.getLocalPort()
            java.lang.StringBuilder r0 = r0.append(r2)
            java.lang.String r0 = r0.toString()
            a(r0)
            int r0 = r8.f7b
            r2 = 5
            if (r0 != r2) goto L96
            a.i r0 = new a.i
            java.net.ServerSocket r2 = r7.e
            java.net.InetAddress r2 = r2.getInetAddress()
            java.net.ServerSocket r3 = r7.e
            int r3 = r3.getLocalPort()
            r0.<init>(r1, r2, r3)
        L57:
            java.io.OutputStream r2 = r7.i
            r0.a(r2)
            r7.k = r5
            java.lang.Thread r0 = java.lang.Thread.currentThread()
            r7.l = r0
            java.lang.Thread r0 = new java.lang.Thread
            r0.<init>(r7)
            r7.m = r0
            java.lang.Thread r0 = r7.m
            r0.start()
            java.net.Socket r0 = r7.c
            r0.setSoTimeout(r1)
            r0 = r1
        L76:
            java.io.InputStream r1 = r7.g     // Catch: java.io.InterruptedIOException -> Lb9 java.lang.Throwable -> Lbf java.io.EOFException -> Lc1
            int r0 = r1.read()     // Catch: java.io.InterruptedIOException -> Lb9 java.lang.Throwable -> Lbf java.io.EOFException -> Lc1
            if (r0 < 0) goto Laf
            int r1 = r7.k     // Catch: java.io.InterruptedIOException -> Lb9 java.lang.Throwable -> Lbf java.io.EOFException -> Lc1
            if (r1 == r5) goto L76
            int r1 = r7.k     // Catch: java.io.InterruptedIOException -> Lb9 java.lang.Throwable -> Lbf java.io.EOFException -> Lc1
            if (r1 == r6) goto Laa
        L86:
            return
        L87:
            a.l r0 = new a.l
            a.c r2 = a.f.r
            java.net.InetAddress r3 = r8.f6a
            int r4 = r8.c
            r0.<init>(r2, r3, r4)
            r7.e = r0
            goto Le
        L96:
            a.g r0 = new a.g
            r2 = 90
            java.net.ServerSocket r3 = r7.e
            java.net.InetAddress r3 = r3.getInetAddress()
            java.net.ServerSocket r4 = r7.e
            int r4 = r4.getLocalPort()
            r0.<init>(r2, r3, r4)
            goto L57
        Laa:
            java.io.OutputStream r1 = r7.j     // Catch: java.io.InterruptedIOException -> Lb9 java.lang.Throwable -> Lbf java.io.EOFException -> Lc1
            r1.write(r0)     // Catch: java.io.InterruptedIOException -> Lb9 java.lang.Throwable -> Lbf java.io.EOFException -> Lc1
        Laf:
            if (r0 < 0) goto L86
            java.io.InputStream r0 = r7.g
            java.io.OutputStream r1 = r7.j
            r7.a(r0, r1)
            goto L86
        Lb9:
            r1 = move-exception
            int r1 = r7.k     // Catch: java.lang.Throwable -> Lbf
            if (r1 == r6) goto Laf
            goto L86
        Lbf:
            r0 = move-exception
            throw r0
        Lc1:
            r0 = move-exception
            goto L86
        */
        throw new UnsupportedOperationException("Method not decompiled: a.f.d(a.e):void");
    }

    private void e(e eVar) {
        if (eVar.f6a.getHostAddress().equals("0.0.0.0")) {
            eVar.f6a = this.c.getInetAddress();
        }
        a("Creating UDP relay server for " + eVar.f6a + ":" + eVar.c);
        this.f = new o(eVar.f6a, eVar.c, Thread.currentThread(), this.c, this.f8a);
        new i(0, this.f.e, this.f.d).a(this.i);
        this.f.a();
        this.c.setSoTimeout(0);
        do {
            try {
            } catch (EOFException e) {
                return;
            }
        } while (this.g.read() >= 0);
    }

    private void c() {
        e gVar;
        long currentTimeMillis = System.currentTimeMillis();
        while (true) {
            Socket accept = this.e.accept();
            if (accept.getInetAddress().equals(this.f9b.f6a)) {
                this.e.close();
                this.d = accept;
                this.h = accept.getInputStream();
                this.j = accept.getOutputStream();
                this.d.setSoTimeout(o);
                a("Accepted from " + accept.getInetAddress() + ":" + accept.getPort());
                if (this.f9b.f7b == 5) {
                    gVar = new i(0, accept.getInetAddress(), accept.getPort());
                } else {
                    gVar = new g(90, accept.getInetAddress(), accept.getPort());
                }
                gVar.a(this.i);
                return;
            }
            if (this.e instanceof l) {
                accept.close();
                this.e.close();
                throw new k(1);
            }
            if (p != 0) {
                int currentTimeMillis2 = p - ((int) (System.currentTimeMillis() - currentTimeMillis));
                if (currentTimeMillis2 <= 0) {
                    throw new InterruptedIOException("In doAccept()");
                }
                this.e.setSoTimeout(currentTimeMillis2);
            }
            accept.close();
        }
    }

    private e a(InputStream inputStream) {
        PushbackInputStream pushbackInputStream;
        if (inputStream instanceof PushbackInputStream) {
            pushbackInputStream = (PushbackInputStream) inputStream;
        } else {
            pushbackInputStream = new PushbackInputStream(inputStream);
        }
        int read = pushbackInputStream.read();
        pushbackInputStream.unread(read);
        if (read == 5) {
            return new i(pushbackInputStream, false);
        }
        if (read == 4) {
            return new g(pushbackInputStream, false);
        }
        throw new k(1);
    }

    private void a(Socket socket) {
        this.k = 2;
        this.d = socket;
        try {
            this.h = socket.getInputStream();
            this.j = socket.getOutputStream();
            this.l = Thread.currentThread();
            this.m = new Thread(this);
            this.m.start();
            a(this.g, this.j);
        } catch (IOException e) {
        }
    }

    private void c(int i) {
        e iVar;
        if (this.f9b instanceof g) {
            iVar = new g(91);
        } else {
            iVar = new i(i);
        }
        try {
            iVar.a(this.i);
        } catch (IOException e) {
        }
    }

    private synchronized void d() {
        if (this.k != 3) {
            this.k = 3;
            try {
                a("Aborting operation");
                if (this.d != null) {
                    this.d.close();
                }
                if (this.c != null) {
                    this.c.close();
                }
                if (this.f != null) {
                    this.f.b();
                }
                if (this.e != null) {
                    this.e.close();
                }
                if (this.l != null) {
                    this.l.interrupt();
                }
                if (this.m != null) {
                    this.m.interrupt();
                }
            } catch (IOException e) {
            }
        }
    }

    static final void a(String str) {
        if (q != null) {
            q.println(str);
            q.flush();
        }
    }

    static final void a(e eVar) {
        a("Request version:" + eVar.f7b + " Command: " + b(eVar.d));
        a("IP:" + eVar.f6a + " Port:" + eVar.c + (eVar.f7b == 4 ? " User:" + eVar.f : ""));
    }

    private void a(InputStream inputStream, OutputStream outputStream) {
        this.n = System.currentTimeMillis();
        byte[] bArr = new byte[8192];
        int i = 0;
        while (i >= 0) {
            if (i != 0) {
                try {
                    outputStream.write(bArr, 0, i);
                    outputStream.flush();
                } catch (InterruptedIOException e) {
                    if (o == 0 || System.currentTimeMillis() - this.n >= o - 1000) {
                        return;
                    } else {
                        i = 0;
                    }
                }
            }
            i = inputStream.read(bArr);
            this.n = System.currentTimeMillis();
        }
    }

    static final String b(int i) {
        return (i <= 0 || i >= 4) ? "Unknown Command " + i : s[i - 1];
    }
}
