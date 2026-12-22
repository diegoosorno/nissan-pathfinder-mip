package com.a.a.d;

import java.util.Map;

/* loaded from: classes.dex */
public final class k extends m {

    /* renamed from: a, reason: collision with root package name */
    private static final int[] f170a = {1, 1, 1, 1};

    /* renamed from: b, reason: collision with root package name */
    private static final int[] f171b = {3, 1, 1};

    @Override // com.a.a.d.m, com.a.a.g
    public com.a.a.b.b a(String str, com.a.a.a aVar, int i, int i2, Map<com.a.a.c, ?> map) {
        if (aVar != com.a.a.a.ITF) {
            throw new IllegalArgumentException("Can only encode ITF, but got " + aVar);
        }
        return super.a(str, aVar, i, i2, map);
    }

    @Override // com.a.a.d.m
    public boolean[] a(String str) {
        int length = str.length();
        if (length % 2 != 0) {
            throw new IllegalArgumentException("The lenght of the input should be even");
        }
        if (length > 80) {
            throw new IllegalArgumentException("Requested contents should be less than 80 digits long, but got " + length);
        }
        boolean[] zArr = new boolean[(length * 9) + 9];
        int a2 = a(zArr, 0, f170a, true);
        for (int i = 0; i < length; i += 2) {
            int digit = Character.digit(str.charAt(i), 10);
            int digit2 = Character.digit(str.charAt(i + 1), 10);
            int[] iArr = new int[18];
            for (int i2 = 0; i2 < 5; i2++) {
                iArr[i2 << 1] = j.f168a[digit][i2];
                iArr[(i2 << 1) + 1] = j.f168a[digit2][i2];
            }
            a2 += a(zArr, a2, iArr, true);
        }
        a(zArr, a2, f171b, true);
        return zArr;
    }
}
