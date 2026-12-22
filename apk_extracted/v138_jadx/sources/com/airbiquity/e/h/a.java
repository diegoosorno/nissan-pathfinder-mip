package com.airbiquity.e.h;

import android.util.Log;

/* loaded from: classes.dex */
public class a extends com.airbiquity.e.b.a implements Runnable {

    /* renamed from: a, reason: collision with root package name */
    private g f319a;

    /* renamed from: b, reason: collision with root package name */
    private e f320b;
    private e c;
    private int d;
    private int e;
    private int f;
    private int g;
    private int i;
    private i l;
    private Thread o;
    private int p;
    private int h = 1;
    private c<byte[]> j = new c<>(16);
    private c<Integer> k = new c<>(16);
    private boolean m = false;
    private boolean n = false;

    public a(g gVar, com.airbiquity.e.b.b bVar, com.airbiquity.e.b.b bVar2) {
        this.f319a = gVar;
        if (!(bVar instanceof e) || !(bVar2 instanceof e)) {
            throw new com.airbiquity.e.b.e("Non-TCPIP connection addresses");
        }
        this.f320b = f.b((e) bVar);
        this.c = f.b((e) bVar2);
        if (!this.f320b.d || !this.c.d) {
            throw new com.airbiquity.e.b.e("Unspecified addresses are not supported yet!");
        }
        if (!this.f320b.e || !this.c.e) {
            throw new com.airbiquity.e.b.e("Unspecified ports are not supported yet!");
        }
        this.o = new Thread(this);
        this.o.start();
    }

    public boolean a(h hVar) {
        return !this.m && a(this.f320b, hVar.d(), hVar.f(), hVar.g()) && a(this.c, hVar.c(), hVar.e(), hVar.g());
    }

    private boolean a(e eVar, byte[] bArr, int i, byte b2) {
        return eVar.a(bArr) && eVar.a(i, b2);
    }

    @Override // com.airbiquity.e.b.g
    public void writeData(byte[] bArr, int i) {
        int i2 = 0;
        while (i2 < i) {
            try {
                h a2 = a(bArr, i, i2);
                a2.a();
                if (this.l == null) {
                    this.l = new i(this.f319a, a2.q(), this.f + 1, this);
                }
                this.l.a(a2);
                i2 += a2.o();
            } catch (com.airbiquity.e.b.e e) {
                Log.e("ConnectionPointTCPIP", "", e);
                return;
            }
        }
    }

    private h a(byte[] bArr, int i, int i2) {
        int i3 = i - i2;
        if (i3 > this.p) {
            i3 = this.p;
        }
        h hVar = new h();
        hVar.a(null, 0);
        hVar.a(bArr, i3, i2, 6, this.c.f327a, this.f320b.f327a, this.c.f328b, this.f320b.f328b);
        hVar.b(this.g);
        hVar.c(this.e);
        hVar.d(4096);
        hVar.a(24);
        hVar.j();
        this.g += i3;
        return hVar;
    }

    @Override // com.airbiquity.e.b.g
    public int readData(byte[] bArr, int i) {
        synchronized (this) {
            if (this.j.c()) {
                return 0;
            }
            try {
                byte[] b2 = this.j.b();
                int intValue = this.k.b().intValue();
                if (i < intValue) {
                    throw new com.airbiquity.e.b.e("Buffer size too small");
                }
                System.arraycopy(b2, 0, bArr, 0, intValue);
                this.j.a();
                this.k.a();
                return intValue;
            } catch (com.airbiquity.e.b.e e) {
                Log.e("ConnectionPointTCPIP", "", e);
                return 0;
            }
        }
    }

    public boolean a(com.airbiquity.e.b.b bVar, com.airbiquity.e.b.b bVar2) {
        if (this.f320b == null || this.c == null || bVar == null || bVar2 == null || !(bVar instanceof e) || !(bVar2 instanceof e)) {
            return false;
        }
        return ((e) bVar).b(this.f320b) && ((e) bVar2).b(this.c);
    }

    public com.airbiquity.e.b.b a() {
        return this.f320b;
    }

    public com.airbiquity.e.b.b e() {
        return this.c;
    }

    public void b(h hVar) {
        this.i = hVar.b();
        try {
            switch (this.h) {
                case 1:
                    d(hVar);
                    break;
                case 2:
                    g(hVar);
                    break;
                case 3:
                    h(hVar);
                    break;
                case 4:
                    c(hVar);
                    break;
            }
        } catch (com.airbiquity.e.b.e e) {
            Log.e("ConnectionPointTCPIP", "", e);
        }
    }

    private void c(h hVar) {
        if ((this.i & 18) == 18) {
            this.d = hVar.h();
            this.e = this.d + 1;
            this.l = new i(this.f319a, hVar.q(), this.f + 1, this);
            this.p = hVar.r();
            hVar.i();
            hVar.a(16);
            hVar.b(this.f);
            hVar.c(this.d + 1);
            hVar.d(4096);
            hVar.e(4056);
            byte[] l = hVar.l();
            hVar.a(null, 0);
            hVar.j();
            this.f319a.a(hVar);
            hVar.k();
            hVar.a(l, 0);
            this.h = 3;
            synchronized (this) {
                this.n = true;
            }
        }
    }

    private void d(h hVar) {
        if ((this.i & 2) == 2) {
            this.d = hVar.h();
            this.e = this.d + 1;
            this.f = 0;
            this.g = this.f + 1;
            this.p = hVar.r();
            this.l = new i(this.f319a, hVar.q(), this.f + 1, this, this.p);
            hVar.i();
            hVar.a(18);
            hVar.b(this.f);
            hVar.c(this.d + 1);
            hVar.d(4096);
            hVar.e(4056);
            byte[] l = hVar.l();
            hVar.a(null, 0);
            hVar.j();
            this.f319a.a(hVar);
            hVar.k();
            hVar.a(l, 0);
            this.h = 2;
            return;
        }
        if ((this.i & 1) == 1) {
            e(hVar);
        } else {
            f(hVar);
        }
    }

    private void e(h hVar) {
        hVar.i();
        hVar.a(17);
        hVar.b(this.g);
        hVar.c(this.e + 1);
        hVar.d(4096);
        try {
            hVar.j();
            this.f319a.a(hVar);
        } catch (com.airbiquity.e.b.e e) {
            Log.e("ConnectionPointTCPIP", "", e);
        }
    }

    private void f(h hVar) {
        hVar.i();
        hVar.a(4);
        hVar.b(0);
        hVar.c(0);
        hVar.d(0);
        try {
            hVar.j();
            this.f319a.a(hVar);
        } catch (com.airbiquity.e.b.e e) {
            Log.e("ConnectionPointTCPIP", "", e);
        }
        this.h = 1;
    }

    private void g(h hVar) {
        if ((this.i & 16) == 16 && hVar.n() == this.f + 1) {
            this.h = 3;
            synchronized (this) {
                this.n = true;
            }
        } else if (this.i != 2) {
            f(hVar);
        } else {
            d(hVar);
        }
    }

    private void h(h hVar) {
        if ((this.i & 4) == 4) {
            k(hVar);
            return;
        }
        if ((this.i & 2) != 2) {
            if ((this.i & 16) == 16) {
                this.l.a(hVar.n(), hVar.q(), hVar.b());
            }
            if (hVar.o() > 0) {
                i(hVar);
            }
            if ((this.i & 1) == 1) {
                k(hVar);
            }
        }
    }

    private void i(h hVar) {
        if (hVar.h() == this.e) {
            byte[] l = hVar.l();
            int p = hVar.p();
            int o = hVar.o();
            try {
                byte[] bArr = new byte[o];
                System.arraycopy(l, p, bArr, 0, o);
                this.j.a((c<byte[]>) bArr);
                this.k.a((c<Integer>) Integer.valueOf(o));
                this.e += o;
                j(hVar);
                c();
            } catch (com.airbiquity.e.b.e e) {
                Log.e("ConnectionPointTCPIP", "", e);
            }
        }
    }

    private void j(h hVar) {
        hVar.i();
        hVar.b(this.g);
        hVar.c(this.e);
        hVar.d(4096);
        hVar.a(16);
        byte[] l = hVar.l();
        hVar.a(null, 0);
        hVar.j();
        this.f319a.a(hVar);
        hVar.k();
        hVar.a(l, 0);
    }

    private void k(h hVar) {
        this.h = 1;
        e(hVar);
        try {
            this.f319a.b(this);
        } catch (com.airbiquity.e.b.e e) {
            Log.e("ConnectionPointTCPIP", "", e);
        }
    }

    @Override // java.lang.Runnable
    public void run() {
        while (true) {
            try {
                Thread.sleep(10L);
                synchronized (this) {
                    if (!this.m) {
                        if (this.n) {
                            try {
                                this.l.a();
                            } catch (com.airbiquity.e.b.e e) {
                                Log.e("ConnectionPointTCPIP", "", e);
                                close();
                            }
                        }
                    } else {
                        return;
                    }
                }
            } catch (InterruptedException e2) {
                return;
            }
        }
    }

    @Override // com.airbiquity.e.b.g
    public void close() {
        synchronized (this) {
            if (!this.m) {
                this.m = true;
                d();
                b();
                while (!this.j.c()) {
                    try {
                        this.j.a();
                    } catch (com.airbiquity.e.b.e e) {
                        Log.e("ConnectionPointTCPIP", "", e);
                        return;
                    }
                }
                if (this.l != null) {
                    this.l.c();
                }
                f.a(this.f320b);
                f.a(this.c);
                this.f320b = null;
                this.c = null;
            }
        }
    }
}
