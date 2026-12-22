package com.a.a.f;

import com.a.a.b.b;
import com.a.a.c;
import com.a.a.f.b.f;
import com.a.a.g;
import java.util.Map;

/* loaded from: classes.dex */
public final class a implements g {
    @Override // com.a.a.g
    public b a(String str, com.a.a.a aVar, int i, int i2, Map<c, ?> map) {
        int i3;
        if (str.length() == 0) {
            throw new IllegalArgumentException("Found empty contents");
        }
        if (aVar != com.a.a.a.QR_CODE) {
            throw new IllegalArgumentException("Can only encode QR_CODE, but got " + aVar);
        }
        if (i < 0 || i2 < 0) {
            throw new IllegalArgumentException("Requested dimensions are too small: " + i + 'x' + i2);
        }
        com.a.a.f.a.a aVar2 = com.a.a.f.a.a.L;
        if (map != null) {
            com.a.a.f.a.a aVar3 = (com.a.a.f.a.a) map.get(c.ERROR_CORRECTION);
            if (aVar3 != null) {
                aVar2 = aVar3;
            }
            Integer num = (Integer) map.get(c.MARGIN);
            if (num != null) {
                i3 = num.intValue();
                return a(com.a.a.f.b.c.a(str, aVar2, map), i, i2, i3);
            }
        }
        i3 = 4;
        return a(com.a.a.f.b.c.a(str, aVar2, map), i, i2, i3);
    }

    private static b a(f fVar, int i, int i2, int i3) {
        com.a.a.f.b.b a2 = fVar.a();
        if (a2 == null) {
            throw new IllegalStateException();
        }
        int b2 = a2.b();
        int a3 = a2.a();
        int i4 = (i3 << 1) + b2;
        int i5 = (i3 << 1) + a3;
        int max = Math.max(i, i4);
        int max2 = Math.max(i2, i5);
        int min = Math.min(max / i4, max2 / i5);
        int i6 = (max - (b2 * min)) / 2;
        b bVar = new b(max, max2);
        int i7 = (max2 - (a3 * min)) / 2;
        for (int i8 = 0; i8 < a3; i8++) {
            int i9 = 0;
            int i10 = i6;
            while (i9 < b2) {
                if (a2.a(i9, i8) == 1) {
                    bVar.a(i10, i7, min, min);
                }
                i9++;
                i10 += min;
            }
            i7 += min;
        }
        return bVar;
    }
}
