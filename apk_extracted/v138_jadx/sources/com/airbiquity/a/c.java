package com.airbiquity.a;

/* loaded from: classes.dex */
public class c {

    static class a {

        /* renamed from: a, reason: collision with root package name */
        public static int f213a;

        /* renamed from: b, reason: collision with root package name */
        public static int f214b;
        public static int c;
    }

    public c() {
        a.f213a = 0;
        a.f214b = 0;
        a.c = -320;
    }

    public boolean a(short[] sArr, int i) {
        short b2 = b(sArr, i);
        a.f213a = ((a.f213a * a.f214b) + b2) / (a.f214b + 1);
        int i2 = (a.f213a * 36045) >> 15;
        if (a.f214b < 32768) {
            a.f214b++;
        }
        boolean z = b2 > i2;
        if (a.c <= 0) {
            if (z) {
                a.c += 320;
                if (a.c > 0) {
                    a.c = 6000;
                }
            } else {
                a.c = -320;
            }
        } else if (!z) {
            a.c -= 320;
            if (a.c < 0) {
                a.c = -320;
            }
        } else {
            a.c = 6000;
        }
        return a.c > 0;
    }

    private short b(short[] sArr, int i) {
        short s = 0;
        for (int i2 = 0; i2 < i; i2++) {
            if (a(sArr[i2]) > s) {
                s = a(sArr[i2]);
            }
        }
        return s;
    }

    private short a(short s) {
        int i = s >> 31;
        return (short) (((short) (s ^ i)) - i);
    }
}
