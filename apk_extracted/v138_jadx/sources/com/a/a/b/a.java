package com.a.a.b;

/* loaded from: classes.dex */
public final class a {

    /* renamed from: b, reason: collision with root package name */
    private int f136b = 0;

    /* renamed from: a, reason: collision with root package name */
    private int[] f135a = new int[1];

    public int a() {
        return this.f136b;
    }

    public int b() {
        return (this.f136b + 7) >> 3;
    }

    private void b(int i) {
        if (i > (this.f135a.length << 5)) {
            int[] c = c(i);
            System.arraycopy(this.f135a, 0, c, 0, this.f135a.length);
            this.f135a = c;
        }
    }

    public boolean a(int i) {
        return (this.f135a[i >> 5] & (1 << (i & 31))) != 0;
    }

    public void a(boolean z) {
        b(this.f136b + 1);
        if (z) {
            int[] iArr = this.f135a;
            int i = this.f136b >> 5;
            iArr[i] = iArr[i] | (1 << (this.f136b & 31));
        }
        this.f136b++;
    }

    public void a(int i, int i2) {
        if (i2 < 0 || i2 > 32) {
            throw new IllegalArgumentException("Num bits must be between 0 and 32");
        }
        b(this.f136b + i2);
        while (i2 > 0) {
            a(((i >> (i2 + (-1))) & 1) == 1);
            i2--;
        }
    }

    public void a(a aVar) {
        int i = aVar.f136b;
        b(this.f136b + i);
        for (int i2 = 0; i2 < i; i2++) {
            a(aVar.a(i2));
        }
    }

    public void b(a aVar) {
        if (this.f135a.length != aVar.f135a.length) {
            throw new IllegalArgumentException("Sizes don't match");
        }
        for (int i = 0; i < this.f135a.length; i++) {
            int[] iArr = this.f135a;
            iArr[i] = iArr[i] ^ aVar.f135a[i];
        }
    }

    public void a(int i, byte[] bArr, int i2, int i3) {
        int i4 = 0;
        int i5 = i;
        while (i4 < i3) {
            int i6 = i5;
            int i7 = 0;
            for (int i8 = 0; i8 < 8; i8++) {
                if (a(i6)) {
                    i7 |= 1 << (7 - i8);
                }
                i6++;
            }
            bArr[i2 + i4] = (byte) i7;
            i4++;
            i5 = i6;
        }
    }

    private static int[] c(int i) {
        return new int[(i + 31) >> 5];
    }

    public String toString() {
        StringBuilder sb = new StringBuilder(this.f136b);
        for (int i = 0; i < this.f136b; i++) {
            if ((i & 7) == 0) {
                sb.append(' ');
            }
            sb.append(a(i) ? 'X' : '.');
        }
        return sb.toString();
    }
}
