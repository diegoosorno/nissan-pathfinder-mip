package com.airbiquity.e.i;

import com.airbiquity.e.b.e;

/* loaded from: classes.dex */
public class b {

    /* renamed from: a, reason: collision with root package name */
    private int f335a;

    /* renamed from: b, reason: collision with root package name */
    private int f336b;
    private int c;
    private int d;
    private byte[][] e;

    public b(int i) {
        this.f336b = 0;
        this.c = 0;
        this.d = 0;
        this.f335a = i;
        this.f336b = 0;
        this.c = 0;
        this.d = 0;
        this.e = new byte[this.f335a][];
    }

    public byte[] a() {
        if (!b()) {
            this.d--;
            this.f336b = (this.f336b + 1) % this.f335a;
            byte[] bArr = this.e[this.f336b];
            this.e[this.f336b] = null;
            return bArr;
        }
        throw new e("DataQueueArr - Queue underflow");
    }

    public void a(byte[] bArr) {
        if (!c()) {
            this.d++;
            this.c = (this.c + 1) % this.f335a;
            this.e[this.c] = bArr;
            return;
        }
        throw new e("DataQueueArr - Overflow");
    }

    public boolean b() {
        return this.d == 0;
    }

    public boolean c() {
        return this.d == this.f335a;
    }

    public int d() {
        return this.d;
    }
}
