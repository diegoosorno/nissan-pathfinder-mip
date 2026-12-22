package com.a.a.f.b;

import com.a.a.h;

/* loaded from: classes.dex */
final class e {

    /* renamed from: a, reason: collision with root package name */
    private static final int[][] f204a = {new int[]{1, 1, 1, 1, 1, 1, 1}, new int[]{1, 0, 0, 0, 0, 0, 1}, new int[]{1, 0, 1, 1, 1, 0, 1}, new int[]{1, 0, 1, 1, 1, 0, 1}, new int[]{1, 0, 1, 1, 1, 0, 1}, new int[]{1, 0, 0, 0, 0, 0, 1}, new int[]{1, 1, 1, 1, 1, 1, 1}};

    /* renamed from: b, reason: collision with root package name */
    private static final int[][] f205b = {new int[]{1, 1, 1, 1, 1}, new int[]{1, 0, 0, 0, 1}, new int[]{1, 0, 1, 0, 1}, new int[]{1, 0, 0, 0, 1}, new int[]{1, 1, 1, 1, 1}};
    private static final int[][] c = {new int[]{-1, -1, -1, -1, -1, -1, -1}, new int[]{6, 18, -1, -1, -1, -1, -1}, new int[]{6, 22, -1, -1, -1, -1, -1}, new int[]{6, 26, -1, -1, -1, -1, -1}, new int[]{6, 30, -1, -1, -1, -1, -1}, new int[]{6, 34, -1, -1, -1, -1, -1}, new int[]{6, 22, 38, -1, -1, -1, -1}, new int[]{6, 24, 42, -1, -1, -1, -1}, new int[]{6, 26, 46, -1, -1, -1, -1}, new int[]{6, 28, 50, -1, -1, -1, -1}, new int[]{6, 30, 54, -1, -1, -1, -1}, new int[]{6, 32, 58, -1, -1, -1, -1}, new int[]{6, 34, 62, -1, -1, -1, -1}, new int[]{6, 26, 46, 66, -1, -1, -1}, new int[]{6, 26, 48, 70, -1, -1, -1}, new int[]{6, 26, 50, 74, -1, -1, -1}, new int[]{6, 30, 54, 78, -1, -1, -1}, new int[]{6, 30, 56, 82, -1, -1, -1}, new int[]{6, 30, 58, 86, -1, -1, -1}, new int[]{6, 34, 62, 90, -1, -1, -1}, new int[]{6, 28, 50, 72, 94, -1, -1}, new int[]{6, 26, 50, 74, 98, -1, -1}, new int[]{6, 30, 54, 78, 102, -1, -1}, new int[]{6, 28, 54, 80, 106, -1, -1}, new int[]{6, 32, 58, 84, 110, -1, -1}, new int[]{6, 30, 58, 86, 114, -1, -1}, new int[]{6, 34, 62, 90, 118, -1, -1}, new int[]{6, 26, 50, 74, 98, 122, -1}, new int[]{6, 30, 54, 78, 102, 126, -1}, new int[]{6, 26, 52, 78, 104, 130, -1}, new int[]{6, 30, 56, 82, 108, 134, -1}, new int[]{6, 34, 60, 86, 112, 138, -1}, new int[]{6, 30, 58, 86, 114, 142, -1}, new int[]{6, 34, 62, 90, 118, 146, -1}, new int[]{6, 30, 54, 78, 102, 126, 150}, new int[]{6, 24, 50, 76, 102, 128, 154}, new int[]{6, 28, 54, 80, 106, 132, 158}, new int[]{6, 32, 58, 84, 110, 136, 162}, new int[]{6, 26, 54, 82, 110, 138, 166}, new int[]{6, 30, 58, 86, 114, 142, 170}};
    private static final int[][] d = {new int[]{8, 0}, new int[]{8, 1}, new int[]{8, 2}, new int[]{8, 3}, new int[]{8, 4}, new int[]{8, 5}, new int[]{8, 7}, new int[]{8, 8}, new int[]{7, 8}, new int[]{5, 8}, new int[]{4, 8}, new int[]{3, 8}, new int[]{2, 8}, new int[]{1, 8}, new int[]{0, 8}};

    static void a(b bVar) {
        bVar.a((byte) -1);
    }

    static void a(com.a.a.b.a aVar, com.a.a.f.a.a aVar2, com.a.a.f.a.c cVar, int i, b bVar) {
        a(bVar);
        a(cVar, bVar);
        a(aVar2, i, bVar);
        b(cVar, bVar);
        a(aVar, i, bVar);
    }

    static void a(com.a.a.f.a.c cVar, b bVar) {
        d(bVar);
        c(bVar);
        c(cVar, bVar);
        b(bVar);
    }

    static void a(com.a.a.f.a.a aVar, int i, b bVar) {
        com.a.a.b.a aVar2 = new com.a.a.b.a();
        a(aVar, i, aVar2);
        for (int i2 = 0; i2 < aVar2.a(); i2++) {
            boolean a2 = aVar2.a((aVar2.a() - 1) - i2);
            bVar.a(d[i2][0], d[i2][1], a2);
            if (i2 < 8) {
                bVar.a((bVar.b() - i2) - 1, 8, a2);
            } else {
                bVar.a(8, (bVar.a() - 7) + (i2 - 8), a2);
            }
        }
    }

    static void b(com.a.a.f.a.c cVar, b bVar) {
        if (cVar.a() >= 7) {
            com.a.a.b.a aVar = new com.a.a.b.a();
            a(cVar, aVar);
            int i = 17;
            int i2 = 0;
            while (i2 < 6) {
                int i3 = i;
                for (int i4 = 0; i4 < 3; i4++) {
                    boolean a2 = aVar.a(i3);
                    i3--;
                    bVar.a(i2, (bVar.a() - 11) + i4, a2);
                    bVar.a((bVar.a() - 11) + i4, i2, a2);
                }
                i2++;
                i = i3;
            }
        }
    }

    static void a(com.a.a.b.a aVar, int i, b bVar) {
        int i2;
        int i3;
        int i4;
        int i5;
        boolean z;
        int b2 = bVar.b() - 1;
        int a2 = bVar.a() - 1;
        int i6 = -1;
        int i7 = 0;
        while (b2 > 0) {
            if (b2 == 6) {
                i2 = a2;
                i3 = b2 - 1;
                i4 = i7;
            } else {
                i2 = a2;
                i3 = b2;
                i4 = i7;
            }
            while (i2 >= 0 && i2 < bVar.a()) {
                for (int i8 = 0; i8 < 2; i8++) {
                    int i9 = i3 - i8;
                    if (b(bVar.a(i9, i2))) {
                        if (i4 < aVar.a()) {
                            i5 = i4 + 1;
                            z = aVar.a(i4);
                        } else {
                            i5 = i4;
                            z = false;
                        }
                        if (i != -1 && d.a(i, i9, i2)) {
                            z = !z;
                        }
                        bVar.a(i9, i2, z);
                        i4 = i5;
                    }
                }
                i2 += i6;
            }
            i6 = -i6;
            b2 = i3 - 2;
            i7 = i4;
            a2 = i2 + i6;
        }
        if (i7 != aVar.a()) {
            throw new h("Not all bits consumed: " + i7 + '/' + aVar.a());
        }
    }

    static int a(int i) {
        int i2 = 0;
        while (i != 0) {
            i >>>= 1;
            i2++;
        }
        return i2;
    }

    static int a(int i, int i2) {
        int a2 = a(i2);
        int i3 = i << (a2 - 1);
        while (a(i3) >= a2) {
            i3 ^= i2 << (a(i3) - a2);
        }
        return i3;
    }

    static void a(com.a.a.f.a.a aVar, int i, com.a.a.b.a aVar2) {
        if (!f.b(i)) {
            throw new h("Invalid mask pattern");
        }
        int a2 = (aVar.a() << 3) | i;
        aVar2.a(a2, 5);
        aVar2.a(a(a2, 1335), 10);
        com.a.a.b.a aVar3 = new com.a.a.b.a();
        aVar3.a(21522, 15);
        aVar2.b(aVar3);
        if (aVar2.a() != 15) {
            throw new h("should not happen but we got: " + aVar2.a());
        }
    }

    static void a(com.a.a.f.a.c cVar, com.a.a.b.a aVar) {
        aVar.a(cVar.a(), 6);
        aVar.a(a(cVar.a(), 7973), 12);
        if (aVar.a() != 18) {
            throw new h("should not happen but we got: " + aVar.a());
        }
    }

    private static boolean b(int i) {
        return i == -1;
    }

    private static void b(b bVar) {
        for (int i = 8; i < bVar.b() - 8; i++) {
            int i2 = (i + 1) % 2;
            if (b(bVar.a(i, 6))) {
                bVar.a(i, 6, i2);
            }
            if (b(bVar.a(6, i))) {
                bVar.a(6, i, i2);
            }
        }
    }

    private static void c(b bVar) {
        if (bVar.a(8, bVar.a() - 8) == 0) {
            throw new h();
        }
        bVar.a(8, bVar.a() - 8, 1);
    }

    private static void a(int i, int i2, b bVar) {
        for (int i3 = 0; i3 < 8; i3++) {
            if (!b(bVar.a(i + i3, i2))) {
                throw new h();
            }
            bVar.a(i + i3, i2, 0);
        }
    }

    private static void b(int i, int i2, b bVar) {
        for (int i3 = 0; i3 < 7; i3++) {
            if (!b(bVar.a(i, i2 + i3))) {
                throw new h();
            }
            bVar.a(i, i2 + i3, 0);
        }
    }

    private static void c(int i, int i2, b bVar) {
        for (int i3 = 0; i3 < 5; i3++) {
            for (int i4 = 0; i4 < 5; i4++) {
                bVar.a(i + i4, i2 + i3, f205b[i3][i4]);
            }
        }
    }

    private static void d(int i, int i2, b bVar) {
        for (int i3 = 0; i3 < 7; i3++) {
            for (int i4 = 0; i4 < 7; i4++) {
                bVar.a(i + i4, i2 + i3, f204a[i3][i4]);
            }
        }
    }

    private static void d(b bVar) {
        int length = f204a[0].length;
        d(0, 0, bVar);
        d(bVar.b() - length, 0, bVar);
        d(0, bVar.b() - length, bVar);
        a(0, 7, bVar);
        a(bVar.b() - 8, 7, bVar);
        a(0, bVar.b() - 8, bVar);
        b(7, 0, bVar);
        b((bVar.a() - 7) - 1, 0, bVar);
        b(7, bVar.a() - 7, bVar);
    }

    private static void c(com.a.a.f.a.c cVar, b bVar) {
        if (cVar.a() >= 2) {
            int a2 = cVar.a() - 1;
            int[] iArr = c[a2];
            int length = c[a2].length;
            for (int i = 0; i < length; i++) {
                for (int i2 = 0; i2 < length; i2++) {
                    int i3 = iArr[i];
                    int i4 = iArr[i2];
                    if (i4 != -1 && i3 != -1 && b(bVar.a(i4, i3))) {
                        c(i4 - 2, i3 - 2, bVar);
                    }
                }
            }
        }
    }
}
