package com.a.a.e;

import com.a.a.b.b;
import com.a.a.c;
import com.a.a.e.a.d;
import com.a.a.e.a.e;
import com.a.a.g;
import java.lang.reflect.Array;
import java.util.Map;

/* loaded from: classes.dex */
public final class a implements g {
    @Override // com.a.a.g
    public b a(String str, com.a.a.a aVar, int i, int i2, Map<c, ?> map) {
        if (aVar != com.a.a.a.PDF_417) {
            throw new IllegalArgumentException("Can only encode PDF_417, but got " + aVar);
        }
        e eVar = new e();
        if (map != null) {
            if (map.containsKey(c.PDF417_COMPACT)) {
                eVar.a(((Boolean) map.get(c.PDF417_COMPACT)).booleanValue());
            }
            if (map.containsKey(c.PDF417_COMPACTION)) {
                eVar.a((com.a.a.e.a.c) map.get(c.PDF417_COMPACTION));
            }
            if (map.containsKey(c.PDF417_DIMENSIONS)) {
                d dVar = (d) map.get(c.PDF417_DIMENSIONS);
                eVar.a(dVar.b(), dVar.a(), dVar.d(), dVar.c());
            }
        }
        return a(eVar, str, i, i2);
    }

    private static b a(e eVar, String str, int i, int i2) {
        boolean z;
        eVar.a(str, 2);
        byte[][] a2 = eVar.a().a(2, 8);
        if ((i2 > i) ^ (a2[0].length < a2.length)) {
            a2 = b(a2);
            z = true;
        } else {
            z = false;
        }
        int length = i / a2[0].length;
        int length2 = i2 / a2.length;
        if (length >= length2) {
            length = length2;
        }
        if (length > 1) {
            byte[][] a3 = eVar.a().a(length * 2, length * 4 * 2);
            return a(z ? b(a3) : a3);
        }
        return a(a2);
    }

    private static b a(byte[][] bArr) {
        b bVar = new b(bArr[0].length + 60, bArr.length + 60);
        bVar.a();
        int c = bVar.c() - 30;
        int i = 0;
        while (i < bArr.length) {
            for (int i2 = 0; i2 < bArr[0].length; i2++) {
                if (bArr[i][i2] == 1) {
                    bVar.b(i2 + 30, c);
                }
            }
            i++;
            c--;
        }
        return bVar;
    }

    private static byte[][] b(byte[][] bArr) {
        byte[][] bArr2 = (byte[][]) Array.newInstance((Class<?>) Byte.TYPE, bArr[0].length, bArr.length);
        for (int i = 0; i < bArr.length; i++) {
            int length = (bArr.length - i) - 1;
            for (int i2 = 0; i2 < bArr[0].length; i2++) {
                bArr2[i2][length] = bArr[i][i2];
            }
        }
        return bArr2;
    }
}
