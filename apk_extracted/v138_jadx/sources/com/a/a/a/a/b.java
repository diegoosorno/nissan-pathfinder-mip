package com.a.a.a.a;

import com.a.a.b.a.c;
import com.airbiquity.hap.P;
import java.lang.reflect.Array;
import java.util.Arrays;

/* loaded from: classes.dex */
public final class b {

    /* renamed from: a, reason: collision with root package name */
    private static final int[][] f131a = (int[][]) Array.newInstance((Class<?>) Integer.TYPE, 5, 256);

    /* renamed from: b, reason: collision with root package name */
    private static final int[][] f132b = (int[][]) Array.newInstance((Class<?>) Integer.TYPE, 6, 6);
    private static final int[][] c = (int[][]) Array.newInstance((Class<?>) Integer.TYPE, 6, 6);
    private static final int[] d;
    private static final int[] e;
    private static final int[] f;

    static {
        f131a[0][32] = 1;
        for (int i = 65; i <= 90; i++) {
            f131a[0][i] = (i - 65) + 2;
        }
        f131a[1][32] = 1;
        for (int i2 = 97; i2 <= 122; i2++) {
            f131a[1][i2] = (i2 - 97) + 2;
        }
        f131a[2][32] = 1;
        for (int i3 = 48; i3 <= 57; i3++) {
            f131a[2][i3] = (i3 - 48) + 2;
        }
        f131a[2][44] = 12;
        f131a[2][46] = 13;
        int[] iArr = {0, 32, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 27, 28, 29, 30, 31, 64, 92, 94, 95, 96, 124, 126, 127};
        for (int i4 = 0; i4 < iArr.length; i4++) {
            f131a[3][iArr[i4]] = i4;
        }
        int[] iArr2 = {0, 13, 0, 0, 0, 0, 33, 39, 35, 36, 37, 38, 39, 40, 41, 42, 43, 44, 45, 46, 47, 58, 59, 60, 61, 62, 63, 91, 93, 123, 125};
        for (int i5 = 0; i5 < iArr2.length; i5++) {
            if (iArr2[i5] > 0) {
                f131a[4][iArr2[i5]] = i5;
            }
        }
        for (int[] iArr3 : f132b) {
            Arrays.fill(iArr3, -1);
        }
        for (int[] iArr4 : c) {
            Arrays.fill(iArr4, -1);
        }
        f132b[0][4] = 0;
        c[0][1] = 28;
        c[0][3] = 29;
        c[0][2] = 30;
        f132b[0][5] = 31;
        f132b[1][4] = 0;
        f132b[1][0] = 28;
        c[1][3] = 29;
        c[1][2] = 30;
        f132b[1][5] = 31;
        f132b[3][4] = 0;
        c[3][1] = 28;
        c[3][0] = 29;
        c[3][4] = 30;
        f132b[3][5] = 31;
        c[4][0] = 31;
        f132b[2][4] = 0;
        c[2][0] = 30;
        f132b[2][0] = 31;
        e = new int[5];
        for (int i6 = 1; i6 < e.length; i6++) {
            e[i6] = ((i6 * 16) + 88) * i6;
        }
        d = new int[33];
        for (int i7 = 1; i7 < d.length; i7++) {
            d[i7] = ((i7 * 16) + 112) * i7;
        }
        f = new int[]{4, 6, 6, 8, 8, 8, 8, 8, 8, 10, 10, 10, 10, 10, 10, 10, 10, 10, 10, 10, 10, 10, 10, 12, 12, 12, 12, 12, 12, 12, 12, 12, 12};
    }

    public static a a(byte[] bArr, int i) {
        int i2;
        int i3;
        com.a.a.b.a aVar;
        boolean z;
        int i4;
        com.a.a.b.a a2 = a(bArr);
        int a3 = ((a2.a() * i) / 100) + 11;
        int a4 = a2.a() + a3;
        int i5 = 0;
        int i6 = 0;
        com.a.a.b.a aVar2 = null;
        int i7 = 1;
        while (i7 < e.length) {
            if (e[i7] >= a4) {
                if (i5 != f[i7]) {
                    i5 = f[i7];
                    aVar2 = a(a2, i5);
                }
                i6 = e[i7];
                if (aVar2.a() + a3 <= e[i7]) {
                    break;
                }
            }
            i7++;
            i5 = i5;
            i6 = i6;
        }
        boolean z2 = true;
        if (i7 == e.length) {
            z2 = false;
            i7 = 1;
            while (i7 < d.length) {
                if (d[i7] >= a4) {
                    if (i5 != f[i7]) {
                        i5 = f[i7];
                        aVar2 = a(a2, i5);
                    }
                    i6 = d[i7];
                    if (aVar2.a() + a3 <= d[i7]) {
                        i2 = i7;
                        i3 = i5;
                        aVar = aVar2;
                        z = false;
                        break;
                    }
                }
                i7++;
            }
        }
        boolean z3 = z2;
        i2 = i7;
        i3 = i5;
        aVar = aVar2;
        z = z3;
        if (i2 == d.length) {
            throw new IllegalArgumentException("Data too large for an Aztec code");
        }
        int a5 = ((aVar.a() + i3) - 1) / i3;
        c cVar = new c(a(i3));
        int i8 = i6 / i3;
        int[] b2 = b(aVar, i3, i8);
        cVar.a(b2, i8 - a5);
        com.a.a.b.a aVar3 = new com.a.a.b.a();
        aVar3.a(0, i6 % i3);
        for (int i9 : b2) {
            aVar3.a(i9, i3);
        }
        com.a.a.b.a a6 = a(z, i2, a5);
        int i10 = z ? (i2 * 4) + 11 : (i2 * 4) + 14;
        int[] iArr = new int[i10];
        if (z) {
            for (int i11 = 0; i11 < iArr.length; i11++) {
                iArr[i11] = i11;
            }
            i4 = i10;
        } else {
            i4 = i10 + 1 + ((((i10 / 2) - 1) / 15) * 2);
            int i12 = i10 / 2;
            int i13 = i4 / 2;
            for (int i14 = 0; i14 < i12; i14++) {
                iArr[(i12 - i14) - 1] = (i13 - r9) - 1;
                iArr[i12 + i14] = (i14 / 15) + i14 + i13 + 1;
            }
        }
        com.a.a.b.b bVar = new com.a.a.b.b(i4);
        int i15 = 0;
        for (int i16 = 0; i16 < i2; i16++) {
            int i17 = z ? ((i2 - i16) * 4) + 9 : ((i2 - i16) * 4) + 12;
            for (int i18 = 0; i18 < i17; i18++) {
                int i19 = i18 * 2;
                for (int i20 = 0; i20 < 2; i20++) {
                    if (aVar3.a(i15 + i19 + i20)) {
                        bVar.b(iArr[(i16 * 2) + i20], iArr[(i16 * 2) + i18]);
                    }
                    if (aVar3.a((i17 * 2) + i15 + i19 + i20)) {
                        bVar.b(iArr[(i16 * 2) + i18], iArr[((i10 - 1) - (i16 * 2)) - i20]);
                    }
                    if (aVar3.a((i17 * 4) + i15 + i19 + i20)) {
                        bVar.b(iArr[((i10 - 1) - (i16 * 2)) - i20], iArr[((i10 - 1) - (i16 * 2)) - i18]);
                    }
                    if (aVar3.a((i17 * 6) + i15 + i19 + i20)) {
                        bVar.b(iArr[((i10 - 1) - (i16 * 2)) - i18], iArr[(i16 * 2) + i20]);
                    }
                }
            }
            i15 = (i17 * 8) + i15;
        }
        a(bVar, z, i4, a6);
        if (z) {
            a(bVar, i4 / 2, 5);
        } else {
            a(bVar, i4 / 2, 7);
            int i21 = 0;
            int i22 = 0;
            while (i21 < (i10 / 2) - 1) {
                for (int i23 = (i4 / 2) & 1; i23 < i4; i23 += 2) {
                    bVar.b((i4 / 2) - i22, i23);
                    bVar.b((i4 / 2) + i22, i23);
                    bVar.b(i23, (i4 / 2) - i22);
                    bVar.b(i23, (i4 / 2) + i22);
                }
                i21 += 15;
                i22 += 16;
            }
        }
        a aVar4 = new a();
        aVar4.a(z);
        aVar4.a(i4);
        aVar4.b(i2);
        aVar4.c(a5);
        aVar4.a(bVar);
        return aVar4;
    }

    static void a(com.a.a.b.b bVar, int i, int i2) {
        for (int i3 = 0; i3 < i2; i3 += 2) {
            for (int i4 = i - i3; i4 <= i + i3; i4++) {
                bVar.b(i4, i - i3);
                bVar.b(i4, i + i3);
                bVar.b(i - i3, i4);
                bVar.b(i + i3, i4);
            }
        }
        bVar.b(i - i2, i - i2);
        bVar.b((i - i2) + 1, i - i2);
        bVar.b(i - i2, (i - i2) + 1);
        bVar.b(i + i2, i - i2);
        bVar.b(i + i2, (i - i2) + 1);
        bVar.b(i + i2, (i + i2) - 1);
    }

    static com.a.a.b.a a(boolean z, int i, int i2) {
        com.a.a.b.a aVar = new com.a.a.b.a();
        if (z) {
            aVar.a(i - 1, 2);
            aVar.a(i2 - 1, 6);
            return a(aVar, 28, 4);
        }
        aVar.a(i - 1, 5);
        aVar.a(i2 - 1, 11);
        return a(aVar, 40, 4);
    }

    static void a(com.a.a.b.b bVar, boolean z, int i, com.a.a.b.a aVar) {
        int i2 = 0;
        if (z) {
            while (i2 < 7) {
                if (aVar.a(i2)) {
                    bVar.b(((i / 2) - 3) + i2, (i / 2) - 5);
                }
                if (aVar.a(i2 + 7)) {
                    bVar.b((i / 2) + 5, ((i / 2) - 3) + i2);
                }
                if (aVar.a(20 - i2)) {
                    bVar.b(((i / 2) - 3) + i2, (i / 2) + 5);
                }
                if (aVar.a(27 - i2)) {
                    bVar.b((i / 2) - 5, ((i / 2) - 3) + i2);
                }
                i2++;
            }
            return;
        }
        while (i2 < 10) {
            if (aVar.a(i2)) {
                bVar.b(((i / 2) - 5) + i2 + (i2 / 5), (i / 2) - 7);
            }
            if (aVar.a(i2 + 10)) {
                bVar.b((i / 2) + 7, ((i / 2) - 5) + i2 + (i2 / 5));
            }
            if (aVar.a(29 - i2)) {
                bVar.b(((i / 2) - 5) + i2 + (i2 / 5), (i / 2) + 7);
            }
            if (aVar.a(39 - i2)) {
                bVar.b((i / 2) - 7, ((i / 2) - 5) + i2 + (i2 / 5));
            }
            i2++;
        }
    }

    static com.a.a.b.a a(com.a.a.b.a aVar, int i, int i2) {
        int a2 = ((aVar.a() + i2) - 1) / i2;
        for (int a3 = (a2 * i2) - aVar.a(); a3 > 0; a3--) {
            aVar.a(true);
        }
        c cVar = new c(a(i2));
        int i3 = i / i2;
        int[] b2 = b(aVar, i2, i3);
        cVar.a(b2, i3 - a2);
        com.a.a.b.a aVar2 = new com.a.a.b.a();
        aVar2.a(0, i % i2);
        for (int i4 : b2) {
            aVar2.a(i4, i2);
        }
        return aVar2;
    }

    static int[] b(com.a.a.b.a aVar, int i, int i2) {
        int[] iArr = new int[i2];
        int a2 = aVar.a() / i;
        for (int i3 = 0; i3 < a2; i3++) {
            int i4 = 0;
            for (int i5 = 0; i5 < i; i5++) {
                i4 |= aVar.a((i3 * i) + i5) ? 1 << ((i - i5) - 1) : 0;
            }
            iArr[i3] = i4;
        }
        return iArr;
    }

    static com.a.a.b.a.a a(int i) {
        switch (i) {
            case 4:
                return com.a.a.b.a.a.d;
            case 5:
            case 7:
            case 9:
            case 11:
            default:
                return null;
            case P.PREF_FILE_MIP_VERSION /* 6 */:
                return com.a.a.b.a.a.c;
            case 8:
                return com.a.a.b.a.a.g;
            case 10:
                return com.a.a.b.a.a.f138b;
            case 12:
                return com.a.a.b.a.a.f137a;
        }
    }

    static com.a.a.b.a a(com.a.a.b.a aVar, int i) {
        int i2;
        com.a.a.b.a aVar2 = new com.a.a.b.a();
        int a2 = aVar.a();
        int i3 = (1 << i) - 2;
        int i4 = 0;
        while (i4 < a2) {
            int i5 = 0;
            for (int i6 = 0; i6 < i; i6++) {
                if (i4 + i6 >= a2 || aVar.a(i4 + i6)) {
                    i5 |= 1 << ((i - 1) - i6);
                }
            }
            if ((i5 & i3) == i3) {
                aVar2.a(i5 & i3, i);
                i2 = i4 - 1;
            } else if ((i5 & i3) == 0) {
                aVar2.a(i5 | 1, i);
                i2 = i4 - 1;
            } else {
                aVar2.a(i5, i);
                i2 = i4;
            }
            i4 = i2 + i;
        }
        return aVar2;
    }

    /* JADX WARN: Multi-variable type inference failed */
    static com.a.a.b.a a(byte[] bArr) {
        char c2;
        int i;
        int i2;
        com.a.a.b.a aVar = new com.a.a.b.a();
        int i3 = 0;
        int[] iArr = new int[5];
        int[] iArr2 = new int[5];
        int i4 = 0;
        while (i4 < bArr.length) {
            int i5 = bArr[i4] & 255;
            if (i4 < bArr.length - 1) {
                c2 = bArr[i4 + 1] & 255 ? 1 : 0;
            } else {
                c2 = 0;
            }
            int i6 = 0;
            if (i5 == 13 && c2 == '\n') {
                i6 = 2;
            } else if (i5 == 46 && c2 == ' ') {
                i6 = 3;
            } else if (i5 == 44 && c2 == ' ') {
                i6 = 4;
            } else if (i5 == 58 && c2 == ' ') {
                i6 = 5;
            }
            if (i6 > 0) {
                if (i3 == 4) {
                    c(aVar, 4, i6);
                    i4++;
                } else if (f132b[i3][4] >= 0) {
                    c(aVar, i3, f132b[i3][4]);
                    c(aVar, 4, i6);
                    i4++;
                } else if (c[i3][4] >= 0) {
                    c(aVar, i3, c[i3][4]);
                    c(aVar, 4, i6);
                    i3 = 4;
                    i4++;
                }
                i4++;
            }
            int i7 = -1;
            int i8 = -1;
            int i9 = -1;
            for (int i10 = 0; i10 < 5; i10++) {
                iArr[i10] = f131a[i10][i5];
                if (iArr[i10] > 0 && i7 < 0) {
                    i7 = i10;
                }
                if (i8 < 0 && iArr[i10] > 0 && f132b[i3][i10] >= 0) {
                    i8 = i10;
                }
                iArr2[i10] = f131a[i10][c2];
                if (i9 < 0 && iArr[i10] > 0 && ((c2 == 0 || iArr2[i10] > 0) && c[i3][i10] >= 0)) {
                    i9 = i10;
                }
            }
            if (i8 < 0 && i9 < 0) {
                int i11 = 0;
                while (true) {
                    if (i11 < 5) {
                        if (iArr[i11] <= 0 || c[i3][i11] < 0) {
                            i11++;
                        } else {
                            i9 = i11;
                        }
                    }
                }
            }
            if (iArr[i3] > 0) {
                c(aVar, i3, iArr[i3]);
            } else if (i9 >= 0) {
                c(aVar, i3, c[i3][i9]);
                c(aVar, i9, iArr[i9]);
                i3 = i9;
            } else if (i8 >= 0) {
                c(aVar, i3, f132b[i3][i8]);
                c(aVar, i8, iArr[i8]);
            } else {
                if (i7 >= 0) {
                    if (i3 == 4) {
                        c(aVar, 4, c[4][0]);
                        i3 = 0;
                        i4--;
                    } else if (i3 == 2) {
                        c(aVar, 2, c[2][0]);
                        i3 = 0;
                        i4--;
                    }
                }
                int i12 = i4 + 1;
                int i13 = 0;
                while (true) {
                    if (i12 < bArr.length) {
                        int i14 = bArr[i12] & 255;
                        boolean z = true;
                        int i15 = 0;
                        while (true) {
                            if (i15 < 5) {
                                if (f131a[i15][i14] <= 0) {
                                    i15++;
                                } else {
                                    z = false;
                                }
                            }
                        }
                        if (z) {
                            i13 = 0;
                        } else if (i13 >= 1) {
                            i12 -= i13;
                        } else {
                            i13++;
                        }
                        i12++;
                    }
                }
                int i16 = i12 - i4;
                switch (i3) {
                    case 0:
                    case 1:
                    case 3:
                        c(aVar, i3, f132b[i3][5]);
                        break;
                    case 2:
                        c(aVar, i3, c[i3][0]);
                        i3 = 0;
                        c(aVar, 0, f132b[0][5]);
                        break;
                    case 4:
                        c(aVar, i3, c[i3][0]);
                        i3 = 0;
                        c(aVar, 0, f132b[0][5]);
                        break;
                }
                if (i16 >= 32 && i16 < 63) {
                    i16 = 31;
                }
                if (i16 > 542) {
                    i16 = 542;
                }
                if (i16 < 32) {
                    aVar.a(i16, 5);
                    int i17 = i16;
                    i = i4;
                    i2 = i17;
                } else {
                    aVar.a(i16 - 31, 16);
                    int i18 = i16;
                    i = i4;
                    i2 = i18;
                }
                while (i2 > 0) {
                    aVar.a(bArr[i], 8);
                    i2--;
                    i++;
                }
                i4 = i - 1;
            }
            i4++;
        }
        return aVar;
    }

    static void c(com.a.a.b.a aVar, int i, int i2) {
        if (i == 2) {
            aVar.a(i2, 4);
        } else if (i < 5) {
            aVar.a(i2, 5);
        } else {
            aVar.a(i2, 8);
        }
    }
}
