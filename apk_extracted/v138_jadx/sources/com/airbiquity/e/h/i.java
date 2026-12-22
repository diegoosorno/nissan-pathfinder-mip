package com.airbiquity.e.h;

import android.util.Log;
import java.util.Date;

/* loaded from: classes.dex */
public class i {

    /* renamed from: b, reason: collision with root package name */
    private static final String f333b = i.class.getSimpleName();

    /* renamed from: a, reason: collision with root package name */
    com.airbiquity.e.b.g f334a;
    private volatile int c;
    private volatile int d;
    private volatile int e;
    private volatile int f;
    private final c<h> g;
    private final c<d> h;
    private g i;
    private int j;

    public i(g gVar, int i, int i2, com.airbiquity.e.b.g gVar2) {
        this.g = new c<>(8192);
        this.h = new c<>(20);
        this.j = 0;
        this.i = gVar;
        this.c = i;
        this.d = i2;
        this.e = this.d;
        this.f334a = gVar2;
    }

    public i(g gVar, int i, int i2, com.airbiquity.e.b.g gVar2, int i3) {
        this(gVar, i, i2, gVar2);
        this.f = i3;
    }

    private boolean d() {
        int d = this.h.d();
        if (d <= 0) {
            return false;
        }
        d b2 = this.h.b();
        long time = new Date().getTime();
        if (b2.d > time) {
            return false;
        }
        if (d >= 1) {
            d = 1;
        }
        for (int i = 0; i < d; i++) {
            d a2 = this.h.a(i);
            a2.d = 3000 + time;
            a2.e++;
            this.i.a(a2.f325a);
            if (i == 0 && a2.e >= 4) {
                if (a2.e % 4 == 0) {
                    try {
                        Thread.sleep(100L);
                    } catch (InterruptedException e) {
                    }
                }
                if (a2.e > 20) {
                    this.f334a.close();
                    this.f334a = null;
                    return true;
                }
            }
        }
        return true;
    }

    public synchronized void a() {
        d();
        if (this.f334a != null) {
            int b2 = b();
            int d = this.g.d();
            int d2 = this.h.d();
            while (b2 > 0 && d2 < 10 && d > 0) {
                h b3 = this.g.b();
                if (b3.o() > b2) {
                    break;
                }
                d dVar = new d(b3, 3000);
                this.h.a((c<d>) dVar);
                d2++;
                this.g.a();
                d--;
                this.e = dVar.c + 1;
                b2 = b();
                this.i.a(b3);
            }
        }
    }

    public synchronized void a(int i, int i2, int i3) {
        if (this.f334a != null && ((i >= this.d && i <= this.e) || this.j == i)) {
            if (i + i2 < (this.d + this.c) - 1) {
                Log.e(f333b, "TCP sliding window goes beyond MaxInt and becomes negative");
            }
            this.j = i;
            if (!this.h.c()) {
                d a2 = a(false);
                while (a2.c <= i) {
                    try {
                        this.h.a();
                        a2.f325a.k();
                        this.d = a2.c + 1;
                        if (this.h.c()) {
                            break;
                        } else {
                            a2 = a(false);
                        }
                    } catch (com.airbiquity.e.b.e e) {
                    }
                }
            }
            this.c = i2;
        }
    }

    private d a(boolean z) {
        try {
            return z ? this.h.a() : this.h.b();
        } catch (com.airbiquity.e.b.e e) {
            Log.e(f333b, "", e);
            return null;
        }
    }

    public synchronized void a(h hVar) {
        if (this.f334a == null) {
            hVar.k();
        } else if (hVar.l() != null) {
            this.g.a((c<h>) hVar);
        }
    }

    public int b() {
        return (this.c - this.e) + this.d;
    }

    public synchronized void c() {
        this.f334a = null;
        this.h.e();
        this.g.e();
    }
}
