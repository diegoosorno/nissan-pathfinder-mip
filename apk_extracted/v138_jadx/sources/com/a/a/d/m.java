package com.a.a.d;

import java.util.Map;

/* loaded from: classes.dex */
public abstract class m implements com.a.a.g {
    public abstract boolean[] a(String str);

    @Override // com.a.a.g
    public com.a.a.b.b a(String str, com.a.a.a aVar, int i, int i2, Map<com.a.a.c, ?> map) {
        Integer num;
        if (str.length() == 0) {
            throw new IllegalArgumentException("Found empty contents");
        }
        if (i < 0 || i2 < 0) {
            throw new IllegalArgumentException("Negative size is not allowed. Input: " + i + 'x' + i2);
        }
        return a(a(str), i, i2, (map == null || (num = (Integer) map.get(com.a.a.c.MARGIN)) == null) ? a() : num.intValue());
    }

    private static com.a.a.b.b a(boolean[] zArr, int i, int i2, int i3) {
        int length = zArr.length;
        int i4 = length + i3;
        int max = Math.max(i, i4);
        int max2 = Math.max(1, i2);
        int i5 = max / i4;
        int i6 = (max - (length * i5)) / 2;
        com.a.a.b.b bVar = new com.a.a.b.b(max, max2);
        int i7 = 0;
        while (i7 < length) {
            if (zArr[i7]) {
                bVar.a(i6, 0, i5, max2);
            }
            i7++;
            i6 += i5;
        }
        return bVar;
    }

    protected static int a(boolean[] zArr, int i, int[] iArr, boolean z) {
        int length = iArr.length;
        int i2 = 0;
        int i3 = 0;
        int i4 = i;
        while (i2 < length) {
            int i5 = iArr[i2];
            int i6 = i4;
            int i7 = 0;
            while (i7 < i5) {
                zArr[i6] = z;
                i7++;
                i6++;
            }
            i3 += i5;
            i2++;
            z = !z;
            i4 = i6;
        }
        return i3;
    }

    public int a() {
        return 10;
    }
}
