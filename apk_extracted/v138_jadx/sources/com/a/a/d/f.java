package com.a.a.d;

import java.util.Map;

/* loaded from: classes.dex */
public final class f extends m {
    @Override // com.a.a.d.m, com.a.a.g
    public com.a.a.b.b a(String str, com.a.a.a aVar, int i, int i2, Map<com.a.a.c, ?> map) {
        if (aVar != com.a.a.a.CODE_39) {
            throw new IllegalArgumentException("Can only encode CODE_39, but got " + aVar);
        }
        return super.a(str, aVar, i, i2, map);
    }

    @Override // com.a.a.d.m
    public boolean[] a(String str) {
        int length = str.length();
        if (length > 80) {
            throw new IllegalArgumentException("Requested contents should be less than 80 digits long, but got " + length);
        }
        int[] iArr = new int[9];
        int i = length + 25;
        int i2 = 0;
        while (i2 < length) {
            a(e.f165a["0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ-. *$/+%".indexOf(str.charAt(i2))], iArr);
            int i3 = i;
            for (int i4 : iArr) {
                i3 += i4;
            }
            i2++;
            i = i3;
        }
        boolean[] zArr = new boolean[i];
        a(e.f165a[39], iArr);
        int a2 = a(zArr, 0, iArr, true);
        int[] iArr2 = {1};
        int a3 = a(zArr, a2, iArr2, false) + a2;
        for (int i5 = length - 1; i5 >= 0; i5--) {
            a(e.f165a["0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ-. *$/+%".indexOf(str.charAt(i5))], iArr);
            int a4 = a3 + a(zArr, a3, iArr, true);
            a3 = a4 + a(zArr, a4, iArr2, false);
        }
        a(e.f165a[39], iArr);
        int a5 = a(zArr, a3, iArr, true) + a3;
        return zArr;
    }

    private static void a(int i, int[] iArr) {
        int i2 = 0;
        while (true) {
            int i3 = i2;
            if (i3 < 9) {
                iArr[i3] = ((1 << i3) & i) == 0 ? 1 : 2;
                i2 = i3 + 1;
            } else {
                return;
            }
        }
    }
}
