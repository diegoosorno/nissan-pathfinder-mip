package com.a.a.c.a;

import java.util.Arrays;

/* loaded from: classes.dex */
public final class j {
    private static char a(char c, int i) {
        int i2 = ((i * 149) % 253) + 1 + c;
        return i2 <= 254 ? (char) i2 : (char) (i2 - 254);
    }

    public static String a(String str, l lVar, com.a.a.b bVar, com.a.a.b bVar2) {
        int i = 0;
        g[] gVarArr = {new a(), new c(), new m(), new n(), new f(), new b()};
        h hVar = new h(str);
        hVar.a(lVar);
        hVar.a(bVar, bVar2);
        if (str.startsWith("[)>\u001e05\u001d") && str.endsWith("\u001e\u0004")) {
            hVar.a((char) 236);
            hVar.a(2);
            hVar.c += "[)>\u001e05\u001d".length();
        } else if (str.startsWith("[)>\u001e06\u001d") && str.endsWith("\u001e\u0004")) {
            hVar.a((char) 237);
            hVar.a(2);
            hVar.c += "[)>\u001e06\u001d".length();
        }
        while (hVar.d()) {
            gVarArr[i].a(hVar);
            if (hVar.d >= 0) {
                i = hVar.d;
                hVar.c();
            }
        }
        int length = hVar.f152b.length();
        hVar.f();
        int i2 = hVar.e.f156b;
        if (length < i2 && i != 0 && i != 5) {
            hVar.a((char) 254);
        }
        StringBuilder sb = hVar.f152b;
        if (sb.length() < i2) {
            sb.append((char) 129);
        }
        while (sb.length() < i2) {
            sb.append(a((char) 129, sb.length() + 1));
        }
        return hVar.f152b.toString();
    }

    static int a(CharSequence charSequence, int i, int i2) {
        float[] fArr;
        char charAt;
        if (i >= charSequence.length()) {
            return i2;
        }
        if (i2 == 0) {
            fArr = new float[]{0.0f, 1.0f, 1.0f, 1.0f, 1.0f, 1.25f};
        } else {
            fArr = new float[]{1.0f, 2.0f, 2.0f, 2.0f, 2.0f, 2.25f};
            fArr[i2] = 0.0f;
        }
        int i3 = 0;
        while (i + i3 != charSequence.length()) {
            char charAt2 = charSequence.charAt(i + i3);
            i3++;
            if (a(charAt2)) {
                fArr[0] = (float) (fArr[0] + 0.5d);
            } else if (b(charAt2)) {
                fArr[0] = (int) Math.ceil(fArr[0]);
                fArr[0] = fArr[0] + 2.0f;
            } else {
                fArr[0] = (int) Math.ceil(fArr[0]);
                fArr[0] = fArr[0] + 1.0f;
            }
            if (d(charAt2)) {
                fArr[1] = fArr[1] + 0.6666667f;
            } else if (b(charAt2)) {
                fArr[1] = fArr[1] + 2.6666667f;
            } else {
                fArr[1] = fArr[1] + 1.3333334f;
            }
            if (e(charAt2)) {
                fArr[2] = fArr[2] + 0.6666667f;
            } else if (b(charAt2)) {
                fArr[2] = fArr[2] + 2.6666667f;
            } else {
                fArr[2] = fArr[2] + 1.3333334f;
            }
            if (f(charAt2)) {
                fArr[3] = fArr[3] + 0.6666667f;
            } else if (b(charAt2)) {
                fArr[3] = fArr[3] + 4.3333335f;
            } else {
                fArr[3] = fArr[3] + 3.3333333f;
            }
            if (h(charAt2)) {
                fArr[4] = fArr[4] + 0.75f;
            } else if (b(charAt2)) {
                fArr[4] = fArr[4] + 4.25f;
            } else {
                fArr[4] = fArr[4] + 3.25f;
            }
            if (i(charAt2)) {
                fArr[5] = fArr[5] + 4.0f;
            } else {
                fArr[5] = fArr[5] + 1.0f;
            }
            if (i3 >= 4) {
                int[] iArr = new int[6];
                byte[] bArr = new byte[6];
                a(fArr, iArr, Integer.MAX_VALUE, bArr);
                int a2 = a(bArr);
                if (iArr[0] < iArr[5] && iArr[0] < iArr[1] && iArr[0] < iArr[2] && iArr[0] < iArr[3] && iArr[0] < iArr[4]) {
                    return 0;
                }
                if (iArr[5] < iArr[0] || bArr[1] + bArr[2] + bArr[3] + bArr[4] == 0) {
                    return 5;
                }
                if (a2 == 1 && bArr[4] > 0) {
                    return 4;
                }
                if (a2 == 1 && bArr[2] > 0) {
                    return 2;
                }
                if (a2 == 1 && bArr[3] > 0) {
                    return 3;
                }
                if (iArr[1] + 1 < iArr[0] && iArr[1] + 1 < iArr[5] && iArr[1] + 1 < iArr[4] && iArr[1] + 1 < iArr[2]) {
                    if (iArr[1] < iArr[3]) {
                        return 1;
                    }
                    if (iArr[1] == iArr[3]) {
                        int i4 = i + i3;
                        do {
                            i4++;
                            if (i4 >= charSequence.length()) {
                                break;
                            }
                            charAt = charSequence.charAt(i4);
                            if (g(charAt)) {
                                return 3;
                            }
                        } while (f(charAt));
                        return 1;
                    }
                }
            }
        }
        byte[] bArr2 = new byte[6];
        int[] iArr2 = new int[6];
        int a3 = a(fArr, iArr2, Integer.MAX_VALUE, bArr2);
        int a4 = a(bArr2);
        if (iArr2[0] == a3) {
            return 0;
        }
        if (a4 == 1 && bArr2[5] > 0) {
            return 5;
        }
        if (a4 == 1 && bArr2[4] > 0) {
            return 4;
        }
        if (a4 != 1 || bArr2[2] <= 0) {
            return (a4 != 1 || bArr2[3] <= 0) ? 1 : 3;
        }
        return 2;
    }

    private static int a(float[] fArr, int[] iArr, int i, byte[] bArr) {
        Arrays.fill(bArr, (byte) 0);
        int i2 = i;
        for (int i3 = 0; i3 < 6; i3++) {
            iArr[i3] = (int) Math.ceil(fArr[i3]);
            int i4 = iArr[i3];
            if (i2 > i4) {
                Arrays.fill(bArr, (byte) 0);
                i2 = i4;
            }
            if (i2 == i4) {
                bArr[i3] = (byte) (bArr[i3] + 1);
            }
        }
        return i2;
    }

    private static int a(byte[] bArr) {
        int i = 0;
        for (int i2 = 0; i2 < 6; i2++) {
            i += bArr[i2];
        }
        return i;
    }

    static boolean a(char c) {
        return c >= '0' && c <= '9';
    }

    static boolean b(char c) {
        return c >= 128 && c <= 255;
    }

    private static boolean d(char c) {
        return c == ' ' || (c >= '0' && c <= '9') || (c >= 'A' && c <= 'Z');
    }

    private static boolean e(char c) {
        return c == ' ' || (c >= '0' && c <= '9') || (c >= 'a' && c <= 'z');
    }

    private static boolean f(char c) {
        return g(c) || c == ' ' || (c >= '0' && c <= '9') || (c >= 'A' && c <= 'Z');
    }

    private static boolean g(char c) {
        return c == '\r' || c == '*' || c == '>';
    }

    private static boolean h(char c) {
        return c >= ' ' && c <= '^';
    }

    private static boolean i(char c) {
        return false;
    }

    public static int a(CharSequence charSequence, int i) {
        int i2 = 0;
        int length = charSequence.length();
        if (i < length) {
            char charAt = charSequence.charAt(i);
            while (a(charAt) && i < length) {
                i2++;
                i++;
                if (i < length) {
                    charAt = charSequence.charAt(i);
                }
            }
        }
        return i2;
    }

    static void c(char c) {
        String hexString = Integer.toHexString(c);
        throw new IllegalArgumentException("Illegal character: " + c + " (0x" + ("0000".substring(0, 4 - hexString.length()) + hexString) + ')');
    }
}
