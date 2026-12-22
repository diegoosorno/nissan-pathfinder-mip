package com.a.a.f.b;

import com.airbiquity.hap.P;

/* loaded from: classes.dex */
final class d {
    static int a(b bVar) {
        return a(bVar, true) + a(bVar, false);
    }

    static int b(b bVar) {
        byte[][] c = bVar.c();
        int b2 = bVar.b();
        int a2 = bVar.a();
        int i = 0;
        for (int i2 = 0; i2 < a2 - 1; i2++) {
            for (int i3 = 0; i3 < b2 - 1; i3++) {
                byte b3 = c[i2][i3];
                if (b3 == c[i2][i3 + 1] && b3 == c[i2 + 1][i3] && b3 == c[i2 + 1][i3 + 1]) {
                    i++;
                }
            }
        }
        return i * 3;
    }

    static int c(b bVar) {
        byte[][] c = bVar.c();
        int b2 = bVar.b();
        int a2 = bVar.a();
        int i = 0;
        for (int i2 = 0; i2 < a2; i2++) {
            for (int i3 = 0; i3 < b2; i3++) {
                if (i3 + 6 < b2 && c[i2][i3] == 1 && c[i2][i3 + 1] == 0 && c[i2][i3 + 2] == 1 && c[i2][i3 + 3] == 1 && c[i2][i3 + 4] == 1 && c[i2][i3 + 5] == 0 && c[i2][i3 + 6] == 1 && ((i3 + 10 < b2 && c[i2][i3 + 7] == 0 && c[i2][i3 + 8] == 0 && c[i2][i3 + 9] == 0 && c[i2][i3 + 10] == 0) || (i3 - 4 >= 0 && c[i2][i3 - 1] == 0 && c[i2][i3 - 2] == 0 && c[i2][i3 - 3] == 0 && c[i2][i3 - 4] == 0))) {
                    i += 40;
                }
                if (i2 + 6 < a2 && c[i2][i3] == 1 && c[i2 + 1][i3] == 0 && c[i2 + 2][i3] == 1 && c[i2 + 3][i3] == 1 && c[i2 + 4][i3] == 1 && c[i2 + 5][i3] == 0 && c[i2 + 6][i3] == 1 && ((i2 + 10 < a2 && c[i2 + 7][i3] == 0 && c[i2 + 8][i3] == 0 && c[i2 + 9][i3] == 0 && c[i2 + 10][i3] == 0) || (i2 - 4 >= 0 && c[i2 - 1][i3] == 0 && c[i2 - 2][i3] == 0 && c[i2 - 3][i3] == 0 && c[i2 - 4][i3] == 0))) {
                    i += 40;
                }
            }
        }
        return i;
    }

    static int d(b bVar) {
        byte[][] c = bVar.c();
        int b2 = bVar.b();
        int a2 = bVar.a();
        int i = 0;
        for (int i2 = 0; i2 < a2; i2++) {
            byte[] bArr = c[i2];
            for (int i3 = 0; i3 < b2; i3++) {
                if (bArr[i3] == 1) {
                    i++;
                }
            }
        }
        return ((int) (Math.abs((i / (bVar.a() * bVar.b())) - 0.5d) * 20.0d)) * 10;
    }

    static boolean a(int i, int i2, int i3) {
        int i4;
        switch (i) {
            case 0:
                i4 = (i3 + i2) & 1;
                break;
            case 1:
                i4 = i3 & 1;
                break;
            case 2:
                i4 = i2 % 3;
                break;
            case 3:
                i4 = (i3 + i2) % 3;
                break;
            case 4:
                i4 = ((i3 >>> 1) + (i2 / 3)) & 1;
                break;
            case 5:
                int i5 = i3 * i2;
                i4 = (i5 % 3) + (i5 & 1);
                break;
            case P.PREF_FILE_MIP_VERSION /* 6 */:
                int i6 = i3 * i2;
                i4 = ((i6 % 3) + (i6 & 1)) & 1;
                break;
            case 7:
                i4 = (((i3 * i2) % 3) + ((i3 + i2) & 1)) & 1;
                break;
            default:
                throw new IllegalArgumentException("Invalid mask pattern: " + i);
        }
        return i4 == 0;
    }

    private static int a(b bVar, boolean z) {
        int i;
        byte b2;
        int a2 = z ? bVar.a() : bVar.b();
        int b3 = z ? bVar.b() : bVar.a();
        byte[][] c = bVar.c();
        int i2 = 0;
        for (int i3 = 0; i3 < a2; i3++) {
            byte b4 = -1;
            int i4 = 0;
            int i5 = 0;
            while (i4 < b3) {
                byte b5 = z ? c[i3][i4] : c[i4][i3];
                if (b5 == b4) {
                    b2 = b4;
                    i = i5 + 1;
                } else {
                    if (i5 >= 5) {
                        i2 += (i5 - 5) + 3;
                    }
                    i = 1;
                    b2 = b5;
                }
                i4++;
                i5 = i;
                b4 = b2;
                i2 = i2;
            }
            if (i5 >= 5) {
                i2 += (i5 - 5) + 3;
            }
        }
        return i2;
    }
}
