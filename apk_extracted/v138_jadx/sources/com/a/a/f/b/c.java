package com.a.a.f.b;

import com.a.a.f.a.c;
import com.a.a.h;
import java.io.UnsupportedEncodingException;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.Map;

/* loaded from: classes.dex */
public final class c {

    /* renamed from: a, reason: collision with root package name */
    private static final int[] f202a = {-1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, -1, 36, -1, -1, -1, 37, 38, -1, -1, -1, -1, 39, 40, -1, 41, 42, 43, 0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 44, -1, -1, -1, -1, -1, -1, 10, 11, 12, 13, 14, 15, 16, 17, 18, 19, 20, 21, 22, 23, 24, 25, 26, 27, 28, 29, 30, 31, 32, 33, 34, 35, -1, -1, -1, -1, -1};

    private static int a(b bVar) {
        return d.a(bVar) + d.b(bVar) + d.c(bVar) + d.d(bVar);
    }

    public static f a(String str, com.a.a.f.a.a aVar, Map<com.a.a.c, ?> map) {
        com.a.a.b.c a2;
        String str2 = map == null ? null : (String) map.get(com.a.a.c.CHARACTER_SET);
        if (str2 == null) {
            str2 = "ISO-8859-1";
        }
        com.a.a.f.a.b a3 = a(str, str2);
        com.a.a.b.a aVar2 = new com.a.a.b.a();
        if (a3 == com.a.a.f.a.b.BYTE && !"ISO-8859-1".equals(str2) && (a2 = com.a.a.b.c.a(str2)) != null) {
            a(a2, aVar2);
        }
        a(a3, aVar2);
        com.a.a.b.a aVar3 = new com.a.a.b.a();
        a(str, a3, aVar3, str2);
        com.a.a.f.a.c a4 = a(a3.a(a(aVar2.a() + a3.a(com.a.a.f.a.c.a(1)) + aVar3.a(), aVar)) + aVar2.a() + aVar3.a(), aVar);
        com.a.a.b.a aVar4 = new com.a.a.b.a();
        aVar4.a(aVar2);
        a(a3 == com.a.a.f.a.b.BYTE ? aVar3.b() : str.length(), a4, a3, aVar4);
        aVar4.a(aVar3);
        c.b a5 = a4.a(aVar);
        int b2 = a4.b() - a5.c();
        a(b2, aVar4);
        com.a.a.b.a a6 = a(aVar4, a4.b(), b2, a5.b());
        f fVar = new f();
        fVar.a(aVar);
        fVar.a(a3);
        fVar.a(a4);
        int c = a4.c();
        b bVar = new b(c, c);
        int a7 = a(a6, aVar, a4, bVar);
        fVar.a(a7);
        e.a(a6, aVar, a4, a7, bVar);
        fVar.a(bVar);
        return fVar;
    }

    static int a(int i) {
        if (i < f202a.length) {
            return f202a[i];
        }
        return -1;
    }

    private static com.a.a.f.a.b a(String str, String str2) {
        if ("Shift_JIS".equals(str2)) {
            return a(str) ? com.a.a.f.a.b.KANJI : com.a.a.f.a.b.BYTE;
        }
        boolean z = false;
        boolean z2 = false;
        for (int i = 0; i < str.length(); i++) {
            char charAt = str.charAt(i);
            if (charAt >= '0' && charAt <= '9') {
                z2 = true;
            } else {
                if (a(charAt) == -1) {
                    return com.a.a.f.a.b.BYTE;
                }
                z = true;
            }
        }
        if (z) {
            return com.a.a.f.a.b.ALPHANUMERIC;
        }
        if (z2) {
            return com.a.a.f.a.b.NUMERIC;
        }
        return com.a.a.f.a.b.BYTE;
    }

    private static boolean a(String str) {
        try {
            byte[] bytes = str.getBytes("Shift_JIS");
            int length = bytes.length;
            if (length % 2 != 0) {
                return false;
            }
            for (int i = 0; i < length; i += 2) {
                int i2 = bytes[i] & 255;
                if ((i2 < 129 || i2 > 159) && (i2 < 224 || i2 > 235)) {
                    return false;
                }
            }
            return true;
        } catch (UnsupportedEncodingException e) {
            return false;
        }
    }

    private static int a(com.a.a.b.a aVar, com.a.a.f.a.a aVar2, com.a.a.f.a.c cVar, b bVar) {
        int i = Integer.MAX_VALUE;
        int i2 = -1;
        int i3 = 0;
        while (i3 < 8) {
            e.a(aVar, aVar2, cVar, i3, bVar);
            int a2 = a(bVar);
            if (a2 < i) {
                i2 = i3;
            } else {
                a2 = i;
            }
            i3++;
            i = a2;
        }
        return i2;
    }

    private static com.a.a.f.a.c a(int i, com.a.a.f.a.a aVar) {
        for (int i2 = 1; i2 <= 40; i2++) {
            com.a.a.f.a.c a2 = com.a.a.f.a.c.a(i2);
            if (a2.b() - a2.a(aVar).c() >= (i + 7) / 8) {
                return a2;
            }
        }
        throw new h("Data too big");
    }

    static void a(int i, com.a.a.b.a aVar) {
        int i2 = i << 3;
        if (aVar.a() > i2) {
            throw new h("data bits cannot fit in the QR Code" + aVar.a() + " > " + i2);
        }
        for (int i3 = 0; i3 < 4 && aVar.a() < i2; i3++) {
            aVar.a(false);
        }
        int a2 = aVar.a() & 7;
        if (a2 > 0) {
            while (a2 < 8) {
                aVar.a(false);
                a2++;
            }
        }
        int b2 = i - aVar.b();
        for (int i4 = 0; i4 < b2; i4++) {
            aVar.a((i4 & 1) == 0 ? 236 : 17, 8);
        }
        if (aVar.a() != i2) {
            throw new h("Bits size does not equal capacity");
        }
    }

    static void a(int i, int i2, int i3, int i4, int[] iArr, int[] iArr2) {
        if (i4 >= i3) {
            throw new h("Block ID too large");
        }
        int i5 = i % i3;
        int i6 = i3 - i5;
        int i7 = i / i3;
        int i8 = i7 + 1;
        int i9 = i2 / i3;
        int i10 = i9 + 1;
        int i11 = i7 - i9;
        int i12 = i8 - i10;
        if (i11 != i12) {
            throw new h("EC bytes mismatch");
        }
        if (i3 != i6 + i5) {
            throw new h("RS blocks mismatch");
        }
        if (i != (i5 * (i10 + i12)) + ((i9 + i11) * i6)) {
            throw new h("Total bytes mismatch");
        }
        if (i4 < i6) {
            iArr[0] = i9;
            iArr2[0] = i11;
        } else {
            iArr[0] = i10;
            iArr2[0] = i12;
        }
    }

    static com.a.a.b.a a(com.a.a.b.a aVar, int i, int i2, int i3) {
        if (aVar.b() != i2) {
            throw new h("Number of bits and data bytes does not match");
        }
        ArrayList arrayList = new ArrayList(i3);
        int i4 = 0;
        int i5 = 0;
        int i6 = 0;
        int i7 = 0;
        while (i4 < i3) {
            int[] iArr = new int[1];
            int[] iArr2 = new int[1];
            a(i, i2, i3, i4, iArr, iArr2);
            int i8 = iArr[0];
            byte[] bArr = new byte[i8];
            aVar.a(i7 * 8, bArr, 0, i8);
            byte[] a2 = a(bArr, iArr2[0]);
            arrayList.add(new a(bArr, a2));
            int max = Math.max(i6, i8);
            i4++;
            i5 = Math.max(i5, a2.length);
            i6 = max;
            i7 = iArr[0] + i7;
        }
        if (i2 != i7) {
            throw new h("Data bytes does not match offset");
        }
        com.a.a.b.a aVar2 = new com.a.a.b.a();
        for (int i9 = 0; i9 < i6; i9++) {
            Iterator it = arrayList.iterator();
            while (it.hasNext()) {
                byte[] a3 = ((a) it.next()).a();
                if (i9 < a3.length) {
                    aVar2.a(a3[i9], 8);
                }
            }
        }
        for (int i10 = 0; i10 < i5; i10++) {
            Iterator it2 = arrayList.iterator();
            while (it2.hasNext()) {
                byte[] b2 = ((a) it2.next()).b();
                if (i10 < b2.length) {
                    aVar2.a(b2[i10], 8);
                }
            }
        }
        if (i != aVar2.b()) {
            throw new h("Interleaving error: " + i + " and " + aVar2.b() + " differ.");
        }
        return aVar2;
    }

    static byte[] a(byte[] bArr, int i) {
        int length = bArr.length;
        int[] iArr = new int[length + i];
        for (int i2 = 0; i2 < length; i2++) {
            iArr[i2] = bArr[i2] & 255;
        }
        new com.a.a.b.a.c(com.a.a.b.a.a.e).a(iArr, i);
        byte[] bArr2 = new byte[i];
        for (int i3 = 0; i3 < i; i3++) {
            bArr2[i3] = (byte) iArr[length + i3];
        }
        return bArr2;
    }

    static void a(com.a.a.f.a.b bVar, com.a.a.b.a aVar) {
        aVar.a(bVar.a(), 4);
    }

    static void a(int i, com.a.a.f.a.c cVar, com.a.a.f.a.b bVar, com.a.a.b.a aVar) {
        int a2 = bVar.a(cVar);
        if (i >= (1 << a2)) {
            throw new h(i + " is bigger than " + ((1 << a2) - 1));
        }
        aVar.a(i, a2);
    }

    static void a(String str, com.a.a.f.a.b bVar, com.a.a.b.a aVar, String str2) {
        switch (bVar) {
            case NUMERIC:
                a((CharSequence) str, aVar);
                return;
            case ALPHANUMERIC:
                b(str, aVar);
                return;
            case BYTE:
                a(str, aVar, str2);
                return;
            case KANJI:
                a(str, aVar);
                return;
            default:
                throw new h("Invalid mode: " + bVar);
        }
    }

    static void a(CharSequence charSequence, com.a.a.b.a aVar) {
        int length = charSequence.length();
        int i = 0;
        while (i < length) {
            int charAt = charSequence.charAt(i) - '0';
            if (i + 2 < length) {
                aVar.a((charAt * 100) + ((charSequence.charAt(i + 1) - '0') * 10) + (charSequence.charAt(i + 2) - '0'), 10);
                i += 3;
            } else if (i + 1 < length) {
                aVar.a((charAt * 10) + (charSequence.charAt(i + 1) - '0'), 7);
                i += 2;
            } else {
                aVar.a(charAt, 4);
                i++;
            }
        }
    }

    static void b(CharSequence charSequence, com.a.a.b.a aVar) {
        int length = charSequence.length();
        int i = 0;
        while (i < length) {
            int a2 = a(charSequence.charAt(i));
            if (a2 == -1) {
                throw new h();
            }
            if (i + 1 < length) {
                int a3 = a(charSequence.charAt(i + 1));
                if (a3 == -1) {
                    throw new h();
                }
                aVar.a((a2 * 45) + a3, 11);
                i += 2;
            } else {
                aVar.a(a2, 6);
                i++;
            }
        }
    }

    static void a(String str, com.a.a.b.a aVar, String str2) {
        try {
            for (byte b2 : str.getBytes(str2)) {
                aVar.a(b2, 8);
            }
        } catch (UnsupportedEncodingException e) {
            throw new h(e);
        }
    }

    static void a(String str, com.a.a.b.a aVar) {
        int i;
        try {
            byte[] bytes = str.getBytes("Shift_JIS");
            int length = bytes.length;
            for (int i2 = 0; i2 < length; i2 += 2) {
                int i3 = ((bytes[i2] & 255) << 8) | (bytes[i2 + 1] & 255);
                if (i3 >= 33088 && i3 <= 40956) {
                    i = i3 - 33088;
                } else {
                    i = (i3 < 57408 || i3 > 60351) ? -1 : i3 - 49472;
                }
                if (i == -1) {
                    throw new h("Invalid byte sequence");
                }
                aVar.a((i & 255) + ((i >> 8) * 192), 13);
            }
        } catch (UnsupportedEncodingException e) {
            throw new h(e);
        }
    }

    private static void a(com.a.a.b.c cVar, com.a.a.b.a aVar) {
        aVar.a(com.a.a.f.a.b.ECI.a(), 4);
        aVar.a(cVar.a(), 8);
    }
}
