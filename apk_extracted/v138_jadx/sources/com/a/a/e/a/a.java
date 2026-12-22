package com.a.a.e.a;

import java.lang.reflect.Array;

/* loaded from: classes.dex */
public final class a {

    /* renamed from: a, reason: collision with root package name */
    private final b[] f175a;

    /* renamed from: b, reason: collision with root package name */
    private int f176b;
    private final int c;
    private final int d;

    a(int i, int i2) {
        this.f175a = new b[i + 2];
        int length = this.f175a.length;
        for (int i3 = 0; i3 < length; i3++) {
            this.f175a[i3] = new b(((i2 + 4) * 17) + 1);
        }
        this.d = i2 * 17;
        this.c = i + 2;
        this.f176b = 0;
    }

    void a() {
        this.f176b++;
    }

    b b() {
        return this.f175a[this.f176b];
    }

    public byte[][] a(int i, int i2) {
        byte[][] bArr = (byte[][]) Array.newInstance((Class<?>) Byte.TYPE, this.c * i2, this.d * i);
        int i3 = this.c * i2;
        for (int i4 = 0; i4 < i3; i4++) {
            bArr[(i3 - i4) - 1] = this.f175a[i4 / i2].a(i);
        }
        return bArr;
    }
}
