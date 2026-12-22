package com.airbiquity.e.h;

import android.util.Log;

/* loaded from: classes.dex */
public class g extends com.airbiquity.e.b.f implements com.airbiquity.e.b.h, Runnable {
    private a[] c = new a[1024];
    private com.airbiquity.e.i.b f = new com.airbiquity.e.i.b(32768);
    private com.airbiquity.e.e.c h = null;
    private final byte[] d = new byte[16384];
    private final int e = this.d.length;
    private Thread g = new Thread(this);

    public g() {
        this.g.setName("TCPIPLayer");
        this.g.start();
    }

    @Override // com.airbiquity.e.b.h
    public void onConnectionClosed() {
        synchronized (this) {
            this.f278b = null;
            for (int i = 0; i < 1024; i++) {
                if (this.c[i] != null) {
                    a aVar = this.c[i];
                    this.c[i] = null;
                    a(aVar, aVar.a(), aVar.e());
                    aVar.close();
                }
            }
        }
    }

    @Override // com.airbiquity.e.b.h
    public void onDataReceived() {
    }

    private e a(byte[] bArr, int i, byte b2) {
        e a2 = f.a();
        a2.a(true);
        a2.b(true);
        a2.a(b2);
        a2.b(i);
        a2.b(bArr);
        return a2;
    }

    public void b(com.airbiquity.e.b.g gVar) {
        if (!(gVar instanceof a)) {
            throw new com.airbiquity.e.b.e("Invalid connection point in closeConnection()");
        }
        a aVar = (a) gVar;
        synchronized (this) {
            for (int i = 0; i < 1024; i++) {
                if (this.c[i] == aVar) {
                    a aVar2 = this.c[i];
                    this.c[i] = null;
                    a(aVar2, aVar2.a(), aVar2.e());
                    aVar2.close();
                }
            }
            throw new com.airbiquity.e.b.e("Invalid connection point in closeConnection() - may be already closed");
        }
    }

    @Override // com.airbiquity.e.b.c
    public com.airbiquity.e.b.g a(com.airbiquity.e.b.b bVar, com.airbiquity.e.b.b bVar2) {
        a aVar;
        synchronized (this) {
            int i = 1024;
            for (int i2 = 0; i2 < 1024; i2++) {
                if (this.c[i2] != null) {
                    if (this.c[i2].a(bVar, bVar2)) {
                        throw new com.airbiquity.e.b.e("Connection in use");
                    }
                } else if (i2 < i) {
                    i = i2;
                }
            }
            if (i < 1024) {
                aVar = new a(this, bVar, bVar2);
                this.c[i] = aVar;
            } else {
                throw new com.airbiquity.e.b.e("Too many connection points");
            }
        }
        return aVar;
    }

    public void a(h hVar) {
        if (this.h != null && hVar != null) {
            this.h.a(hVar);
        }
        if (hVar.o() == 0) {
            c(hVar);
            return;
        }
        byte[] l = hVar.l();
        int m = hVar.m();
        byte[] bArr = new byte[m];
        System.arraycopy(l, 0, bArr, 0, m);
        synchronized (this.f) {
            this.f.a(bArr);
        }
    }

    @Override // java.lang.Runnable
    public void run() {
        while (true) {
            try {
                Thread.sleep(10L);
            } catch (InterruptedException e) {
            }
            if (this.f278b != null) {
                byte[] bArr = null;
                synchronized (this.f) {
                    if (this.f.d() > 0) {
                        try {
                            bArr = this.f.a();
                        } catch (com.airbiquity.e.b.e e2) {
                        }
                    }
                }
                if (bArr != null) {
                    a(bArr, bArr.length, " SIZE: " + bArr.length);
                }
                if (this.f278b == null) {
                    return;
                } else {
                    a();
                }
            } else {
                return;
            }
        }
    }

    private void a() {
        int i = 0;
        if (this.f278b != null) {
            synchronized (this.f278b) {
                i = this.f278b.readData(this.d, this.e);
            }
        }
        if (i > 0) {
            try {
                h hVar = new h();
                hVar.a(this.d, i);
                if (hVar.a()) {
                    if (this.h != null) {
                        this.h.b(hVar);
                    }
                    if (b(hVar)) {
                        hVar.a(null, 0);
                        return;
                    }
                    if ((hVar.b() & 2) == 2) {
                        int o = hVar.o();
                        byte[] bArr = new byte[o];
                        if (o > 0) {
                            System.arraycopy(hVar.l(), hVar.p(), bArr, 0, o);
                        }
                        e a2 = a(hVar.d(), hVar.f(), hVar.g());
                        e a3 = a(hVar.c(), hVar.e(), hVar.g());
                        a(a2, a3, bArr);
                        f.a(a2);
                        f.a(a3);
                    }
                    if (b(hVar)) {
                        hVar.a(null, 0);
                        return;
                    }
                } else if (hVar.g() == 1) {
                    Log.e("WRN IP PACKET", hVar.toString());
                }
                hVar.a(null, 0);
            } catch (com.airbiquity.e.b.e e) {
                Log.e("TCPIPLayer", "", e);
            }
        }
    }

    /* JADX WARN: Code restructure failed: missing block: B:12:0x0017, code lost:
    
        r2.b(r5);
     */
    /* JADX WARN: Code restructure failed: missing block: B:13:0x001a, code lost:
    
        r0 = true;
     */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct add '--show-bad-code' argument
    */
    private synchronized boolean b(com.airbiquity.e.h.h r5) {
        /*
            r4 = this;
            r0 = 0
            monitor-enter(r4)
            r1 = r0
        L3:
            r2 = 1024(0x400, float:1.435E-42)
            if (r1 >= r2) goto L1b
            com.airbiquity.e.h.a[] r2 = r4.c     // Catch: java.lang.Throwable -> L20
            r2 = r2[r1]     // Catch: java.lang.Throwable -> L20
            if (r2 == 0) goto L1d
            com.airbiquity.e.h.a[] r2 = r4.c     // Catch: java.lang.Throwable -> L20
            r2 = r2[r1]     // Catch: java.lang.Throwable -> L20
            boolean r3 = r2.a(r5)     // Catch: java.lang.Throwable -> L20
            if (r3 == 0) goto L1d
            r2.b(r5)     // Catch: java.lang.Throwable -> L20
            r0 = 1
        L1b:
            monitor-exit(r4)
            return r0
        L1d:
            int r1 = r1 + 1
            goto L3
        L20:
            r0 = move-exception
            monitor-exit(r4)
            throw r0
        */
        throw new UnsupportedOperationException("Method not decompiled: com.airbiquity.e.h.g.b(com.airbiquity.e.h.h):boolean");
    }

    private void c(h hVar) {
        a(hVar.l(), hVar.m(), hVar.toString());
        hVar.f332a = false;
    }

    private void a(byte[] bArr, int i, String str) {
        synchronized (this) {
            if (this.f278b != null) {
                this.f278b.writeData(bArr, i);
            }
        }
    }

    public String toString() {
        return "TCPIPLayer Qsize=" + this.f.d();
    }
}
