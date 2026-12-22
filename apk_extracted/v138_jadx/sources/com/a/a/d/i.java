package com.a.a.d;

import java.util.Map;

/* loaded from: classes.dex */
public final class i extends p {
    @Override // com.a.a.d.m, com.a.a.g
    public com.a.a.b.b a(String str, com.a.a.a aVar, int i, int i2, Map<com.a.a.c, ?> map) {
        if (aVar != com.a.a.a.EAN_8) {
            throw new IllegalArgumentException("Can only encode EAN_8, but got " + aVar);
        }
        return super.a(str, aVar, i, i2, map);
    }

    @Override // com.a.a.d.m
    public boolean[] a(String str) {
        if (str.length() != 8) {
            throw new IllegalArgumentException("Requested contents should be 8 digits long, but got " + str.length());
        }
        boolean[] zArr = new boolean[67];
        int a2 = a(zArr, 0, o.f173b, true) + 0;
        for (int i = 0; i <= 3; i++) {
            a2 += a(zArr, a2, o.d[Integer.parseInt(str.substring(i, i + 1))], false);
        }
        int a3 = a2 + a(zArr, a2, o.c, false);
        for (int i2 = 4; i2 <= 7; i2++) {
            a3 += a(zArr, a3, o.d[Integer.parseInt(str.substring(i2, i2 + 1))], true);
        }
        int a4 = a(zArr, a3, o.f173b, true) + a3;
        return zArr;
    }
}
