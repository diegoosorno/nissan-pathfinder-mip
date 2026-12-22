package com.a.a.f.b;

import java.lang.reflect.Array;

/* loaded from: classes.dex */
public final class b {

    /* renamed from: a, reason: collision with root package name */
    private final byte[][] f200a;

    /* renamed from: b, reason: collision with root package name */
    private final int f201b;
    private final int c;

    public b(int i, int i2) {
        this.f200a = (byte[][]) Array.newInstance((Class<?>) Byte.TYPE, i2, i);
        this.f201b = i;
        this.c = i2;
    }

    public int a() {
        return this.c;
    }

    public int b() {
        return this.f201b;
    }

    public byte a(int i, int i2) {
        return this.f200a[i2][i];
    }

    public byte[][] c() {
        return this.f200a;
    }

    public void a(int i, int i2, int i3) {
        this.f200a[i2][i] = (byte) i3;
    }

    public void a(int i, int i2, boolean z) {
        this.f200a[i2][i] = (byte) (z ? 1 : 0);
    }

    public void a(byte b2) {
        for (int i = 0; i < this.c; i++) {
            for (int i2 = 0; i2 < this.f201b; i2++) {
                this.f200a[i][i2] = b2;
            }
        }
    }

    public String toString() {
        StringBuilder sb = new StringBuilder((this.f201b * 2 * this.c) + 2);
        for (int i = 0; i < this.c; i++) {
            for (int i2 = 0; i2 < this.f201b; i2++) {
                switch (this.f200a[i][i2]) {
                    case 0:
                        sb.append(" 0");
                        break;
                    case 1:
                        sb.append(" 1");
                        break;
                    default:
                        sb.append("  ");
                        break;
                }
            }
            sb.append('\n');
        }
        return sb.toString();
    }
}
