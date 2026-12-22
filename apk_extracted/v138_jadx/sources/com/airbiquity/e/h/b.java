package com.airbiquity.e.h;

/* loaded from: classes.dex */
public class b {

    /* renamed from: a, reason: collision with root package name */
    private int f321a;

    /* renamed from: b, reason: collision with root package name */
    private int f322b;
    private int c;
    private int d;
    private e[] e;

    public b(int i) {
        this.f322b = 0;
        this.c = 0;
        this.d = 0;
        this.f321a = i;
        this.f322b = 0;
        this.c = 0;
        this.d = 0;
        this.e = new e[this.f321a];
    }

    public e a() {
        if (!b()) {
            this.d--;
            this.f322b = (this.f322b + 1) % this.f321a;
            return this.e[this.f322b];
        }
        throw new com.airbiquity.e.b.e("DataQueueIPAddress - Queue underflow");
    }

    public void a(e eVar) {
        if (!c()) {
            this.d++;
            this.c = (this.c + 1) % this.f321a;
            this.e[this.c] = eVar;
            return;
        }
        throw new com.airbiquity.e.b.e("DataQueueIPAddress - Overflow");
    }

    public boolean b() {
        return this.d == 0;
    }

    public boolean c() {
        return this.d == this.f321a;
    }

    public int d() {
        return this.d;
    }
}
