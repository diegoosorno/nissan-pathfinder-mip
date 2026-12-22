package com.a.a.c;

import com.a.a.b.b;
import com.a.a.c;
import com.a.a.c.a.e;
import com.a.a.c.a.i;
import com.a.a.c.a.j;
import com.a.a.c.a.k;
import com.a.a.c.a.l;
import com.a.a.g;
import java.util.Map;

/* loaded from: classes.dex */
public final class a implements g {
    @Override // com.a.a.g
    public b a(String str, com.a.a.a aVar, int i, int i2, Map<c, ?> map) {
        com.a.a.b bVar;
        com.a.a.b bVar2 = null;
        if (str.length() == 0) {
            throw new IllegalArgumentException("Found empty contents");
        }
        if (aVar != com.a.a.a.DATA_MATRIX) {
            throw new IllegalArgumentException("Can only encode DATA_MATRIX, but got " + aVar);
        }
        if (i < 0 || i2 < 0) {
            throw new IllegalArgumentException("Requested dimensions are too small: " + i + 'x' + i2);
        }
        l lVar = l.FORCE_NONE;
        if (map != null) {
            l lVar2 = (l) map.get(c.DATA_MATRIX_SHAPE);
            if (lVar2 != null) {
                lVar = lVar2;
            }
            com.a.a.b bVar3 = (com.a.a.b) map.get(c.MIN_SIZE);
            bVar = bVar3 != null ? bVar3 : null;
            com.a.a.b bVar4 = (com.a.a.b) map.get(c.MAX_SIZE);
            if (bVar4 != null) {
                bVar2 = bVar4;
            }
        } else {
            bVar = null;
        }
        String a2 = j.a(str, lVar, bVar, bVar2);
        k a3 = k.a(a2.length(), lVar, bVar, bVar2, true);
        e eVar = new e(i.a(a2, a3), a3.d(), a3.e());
        eVar.a();
        return a(eVar, a3);
    }

    private static b a(e eVar, k kVar) {
        int i;
        int i2;
        int d = kVar.d();
        int e = kVar.e();
        com.a.a.f.b.b bVar = new com.a.a.f.b.b(kVar.f(), kVar.g());
        int i3 = 0;
        int i4 = 0;
        while (i3 < e) {
            if (i3 % kVar.e == 0) {
                int i5 = 0;
                for (int i6 = 0; i6 < kVar.f(); i6++) {
                    bVar.a(i5, i4, i6 % 2 == 0);
                    i5++;
                }
                i = i4 + 1;
            } else {
                i = i4;
            }
            int i7 = 0;
            for (int i8 = 0; i8 < d; i8++) {
                if (i8 % kVar.d == 0) {
                    bVar.a(i7, i, true);
                    i7++;
                }
                bVar.a(i7, i, eVar.a(i8, i3));
                int i9 = i7 + 1;
                if (i8 % kVar.d == kVar.d - 1) {
                    bVar.a(i9, i, i3 % 2 == 0);
                    i7 = i9 + 1;
                } else {
                    i7 = i9;
                }
            }
            int i10 = i + 1;
            if (i3 % kVar.e == kVar.e - 1) {
                int i11 = 0;
                for (int i12 = 0; i12 < kVar.f(); i12++) {
                    bVar.a(i11, i10, true);
                    i11++;
                }
                i2 = i10 + 1;
            } else {
                i2 = i10;
            }
            i3++;
            i4 = i2;
        }
        return a(bVar);
    }

    private static b a(com.a.a.f.b.b bVar) {
        int b2 = bVar.b();
        int a2 = bVar.a();
        b bVar2 = new b(b2, a2);
        bVar2.a();
        for (int i = 0; i < b2; i++) {
            for (int i2 = 0; i2 < a2; i2++) {
                if (bVar.a(i, i2) == 1) {
                    bVar2.b(i, i2);
                }
            }
        }
        return bVar2;
    }
}
