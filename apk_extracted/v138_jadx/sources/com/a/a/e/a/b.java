package com.a.a.e.a;

/* loaded from: classes.dex */
final class b {

    /* renamed from: a, reason: collision with root package name */
    private final byte[] f177a;

    /* renamed from: b, reason: collision with root package name */
    private int f178b = 0;

    b(int i) {
        this.f177a = new byte[i];
    }

    void a(int i, boolean z) {
        this.f177a[i] = (byte) (z ? 1 : 0);
    }

    void a(boolean z, int i) {
        for (int i2 = 0; i2 < i; i2++) {
            int i3 = this.f178b;
            this.f178b = i3 + 1;
            a(i3, z);
        }
    }

    byte[] a(int i) {
        byte[] bArr = new byte[this.f177a.length * i];
        for (int i2 = 0; i2 < bArr.length; i2++) {
            bArr[i2] = this.f177a[i2 / i];
        }
        return bArr;
    }
}
