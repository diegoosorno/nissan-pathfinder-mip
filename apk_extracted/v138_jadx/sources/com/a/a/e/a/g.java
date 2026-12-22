package com.a.a.e.a;

import com.a.a.h;
import java.math.BigInteger;
import java.util.Arrays;

/* loaded from: classes.dex */
final class g {

    /* renamed from: a, reason: collision with root package name */
    private static final byte[] f186a = {48, 49, 50, 51, 52, 53, 54, 55, 56, 57, 38, 13, 9, 44, 58, 35, 45, 46, 36, 47, 43, 37, 42, 61, 94, 0, 32, 0, 0, 0};

    /* renamed from: b, reason: collision with root package name */
    private static final byte[] f187b = {59, 60, 62, 64, 91, 92, 93, 95, 96, 126, 33, 13, 9, 44, 58, 10, 45, 46, 36, 47, 34, 124, 42, 40, 41, 63, 123, 125, 39, 0};
    private static final byte[] c = new byte[128];
    private static final byte[] d = new byte[128];

    static {
        Arrays.fill(c, (byte) -1);
        for (byte b2 = 0; b2 < f186a.length; b2 = (byte) (b2 + 1)) {
            byte b3 = f186a[b2];
            if (b3 > 0) {
                c[b3] = b2;
            }
        }
        Arrays.fill(d, (byte) -1);
        for (byte b4 = 0; b4 < f187b.length; b4 = (byte) (b4 + 1)) {
            byte b5 = f187b[b4];
            if (b5 > 0) {
                d[b5] = b4;
            }
        }
    }

    private static byte[] a(String str) {
        return str.getBytes();
    }

    static String a(String str, c cVar) {
        byte[] bArr;
        int i;
        byte[] bArr2 = null;
        StringBuilder sb = new StringBuilder(str.length());
        int length = str.length();
        if (cVar == c.TEXT) {
            a(str, 0, length, sb, 0);
        } else if (cVar == c.BYTE) {
            byte[] a2 = a(str);
            a(a2, 0, a2.length, 1, sb);
        } else if (cVar == c.NUMERIC) {
            sb.append((char) 902);
            a(str, 0, length, sb);
        } else {
            int i2 = 0;
            int i3 = 0;
            int i4 = 0;
            while (i4 < length) {
                int a3 = a(str, i4);
                if (a3 >= 13) {
                    sb.append((char) 902);
                    i2 = 2;
                    a(str, i4, a3, sb);
                    int i5 = i4 + a3;
                    bArr = bArr2;
                    i = i5;
                    i3 = 0;
                } else {
                    int b2 = b(str, i4);
                    if (b2 >= 5 || a3 == length) {
                        if (i2 != 0) {
                            sb.append((char) 900);
                            i2 = 0;
                            i3 = 0;
                        }
                        i3 = a(str, i4, b2, sb, i3);
                        int i6 = i4 + b2;
                        bArr = bArr2;
                        i = i6;
                    } else {
                        if (bArr2 == null) {
                            bArr2 = a(str);
                        }
                        int a4 = a(str, bArr2, i4);
                        if (a4 == 0) {
                            a4 = 1;
                        }
                        if (a4 == 1 && i2 == 0) {
                            a(bArr2, i4, 1, 0, sb);
                        } else {
                            a(bArr2, i4, a4, i2, sb);
                            i2 = 1;
                            i3 = 0;
                        }
                        int i7 = i4 + a4;
                        bArr = bArr2;
                        i = i7;
                    }
                }
                int i8 = i;
                bArr2 = bArr;
                i4 = i8;
            }
        }
        return sb.toString();
    }

    private static int a(CharSequence charSequence, int i, int i2, StringBuilder sb, int i3) {
        char charAt;
        StringBuilder sb2 = new StringBuilder(i2);
        int i4 = 0;
        while (true) {
            char charAt2 = charSequence.charAt(i + i4);
            switch (i3) {
                case 0:
                    if (b(charAt2)) {
                        if (charAt2 == ' ') {
                            sb2.append((char) 26);
                            break;
                        } else {
                            sb2.append((char) (charAt2 - 'A'));
                            break;
                        }
                    } else if (c(charAt2)) {
                        sb2.append((char) 27);
                        i3 = 1;
                    } else if (d(charAt2)) {
                        i3 = 2;
                        sb2.append((char) 28);
                    } else {
                        sb2.append((char) 29);
                        sb2.append((char) d[charAt2]);
                        break;
                    }
                case 1:
                    if (c(charAt2)) {
                        if (charAt2 == ' ') {
                            sb2.append((char) 26);
                            break;
                        } else {
                            sb2.append((char) (charAt2 - 'a'));
                            break;
                        }
                    } else if (b(charAt2)) {
                        sb2.append((char) 27);
                        sb2.append((char) (charAt2 - 'A'));
                        break;
                    } else if (d(charAt2)) {
                        i3 = 2;
                        sb2.append((char) 28);
                    } else {
                        sb2.append((char) 29);
                        sb2.append((char) d[charAt2]);
                        break;
                    }
                case 2:
                    if (d(charAt2)) {
                        sb2.append((char) c[charAt2]);
                        break;
                    } else if (b(charAt2)) {
                        sb2.append((char) 28);
                        i3 = 0;
                    } else if (c(charAt2)) {
                        sb2.append((char) 27);
                        i3 = 1;
                    } else if (i + i4 + 1 < i2 && e(charSequence.charAt(i + i4 + 1))) {
                        i3 = 3;
                        sb2.append((char) 25);
                    } else {
                        sb2.append((char) 29);
                        sb2.append((char) d[charAt2]);
                        break;
                    }
                    break;
                default:
                    if (e(charAt2)) {
                        sb2.append((char) d[charAt2]);
                        break;
                    } else {
                        sb2.append((char) 29);
                        i3 = 0;
                    }
            }
            i4++;
            if (i4 >= i2) {
                int length = sb2.length();
                int i5 = 0;
                char c2 = 0;
                while (i5 < length) {
                    if (i5 % 2 != 0) {
                        charAt = (char) ((c2 * 30) + sb2.charAt(i5));
                        sb.append(charAt);
                    } else {
                        charAt = sb2.charAt(i5);
                    }
                    i5++;
                    c2 = charAt;
                }
                if (length % 2 != 0) {
                    sb.append((char) ((c2 * 30) + 29));
                }
                return i3;
            }
        }
    }

    private static void a(byte[] bArr, int i, int i2, int i3, StringBuilder sb) {
        int i4;
        if (i2 == 1 && i3 == 0) {
            sb.append((char) 913);
        }
        if (i2 >= 6) {
            sb.append((char) 924);
            char[] cArr = new char[5];
            i4 = i;
            while ((i + i2) - i4 >= 6) {
                long j = 0;
                for (int i5 = 0; i5 < 6; i5++) {
                    j = (j << 8) + (bArr[i4 + i5] & 255);
                }
                for (int i6 = 0; i6 < 5; i6++) {
                    cArr[i6] = (char) (j % 900);
                    j /= 900;
                }
                for (int length = cArr.length - 1; length >= 0; length--) {
                    sb.append(cArr[length]);
                }
                i4 += 6;
            }
        } else {
            i4 = i;
        }
        if (i4 < i + i2) {
            sb.append((char) 901);
        }
        while (i4 < i + i2) {
            sb.append((char) (bArr[i4] & 255));
            i4++;
        }
    }

    private static void a(String str, int i, int i2, StringBuilder sb) {
        StringBuilder sb2 = new StringBuilder((i2 / 3) + 1);
        BigInteger valueOf = BigInteger.valueOf(900L);
        BigInteger valueOf2 = BigInteger.valueOf(0L);
        int i3 = 0;
        while (i3 < i2 - 1) {
            sb2.setLength(0);
            int min = Math.min(44, i2 - i3);
            BigInteger bigInteger = new BigInteger('1' + str.substring(i + i3, i + i3 + min));
            do {
                sb2.append((char) bigInteger.mod(valueOf).intValue());
                bigInteger = bigInteger.divide(valueOf);
            } while (!bigInteger.equals(valueOf2));
            for (int length = sb2.length() - 1; length >= 0; length--) {
                sb.append(sb2.charAt(length));
            }
            i3 += min;
        }
    }

    private static boolean a(char c2) {
        return c2 >= '0' && c2 <= '9';
    }

    private static boolean b(char c2) {
        return c2 == ' ' || (c2 >= 'A' && c2 <= 'Z');
    }

    private static boolean c(char c2) {
        return c2 == ' ' || (c2 >= 'a' && c2 <= 'z');
    }

    private static boolean d(char c2) {
        return c[c2] != -1;
    }

    private static boolean e(char c2) {
        return d[c2] != -1;
    }

    private static boolean f(char c2) {
        return c2 == '\t' || c2 == '\n' || c2 == '\r' || (c2 >= ' ' && c2 <= '~');
    }

    private static int a(CharSequence charSequence, int i) {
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

    /* JADX WARN: Code restructure failed: missing block: B:33:0x0029, code lost:
    
        return (r0 - r7) - r1;
     */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct add '--show-bad-code' argument
    */
    private static int b(java.lang.CharSequence r6, int r7) {
        /*
            r5 = 13
            int r4 = r6.length()
            r0 = r7
        L7:
            if (r0 >= r4) goto L36
            char r2 = r6.charAt(r0)
            r1 = 0
        Le:
            if (r1 >= r5) goto L25
            boolean r3 = a(r2)
            if (r3 == 0) goto L25
            if (r0 >= r4) goto L25
            int r1 = r1 + 1
            int r3 = r0 + 1
            if (r3 >= r4) goto L3b
            char r0 = r6.charAt(r3)
            r2 = r0
            r0 = r3
            goto Le
        L25:
            if (r1 < r5) goto L2a
            int r0 = r0 - r7
            int r0 = r0 - r1
        L29:
            return r0
        L2a:
            if (r1 > 0) goto L7
            char r1 = r6.charAt(r0)
            boolean r1 = f(r1)
            if (r1 != 0) goto L38
        L36:
            int r0 = r0 - r7
            goto L29
        L38:
            int r0 = r0 + 1
            goto L7
        L3b:
            r0 = r3
            goto Le
        */
        throw new UnsupportedOperationException("Method not decompiled: com.a.a.e.a.g.b(java.lang.CharSequence, int):int");
    }

    private static int a(CharSequence charSequence, byte[] bArr, int i) {
        int length = charSequence.length();
        int i2 = i;
        while (i2 < length) {
            char charAt = charSequence.charAt(i2);
            int i3 = 0;
            while (i3 < 13 && a(charAt)) {
                i3++;
                int i4 = i2 + i3;
                if (i4 >= length) {
                    break;
                }
                charAt = charSequence.charAt(i4);
            }
            if (i3 >= 13) {
                return i2 - i;
            }
            char c2 = charAt;
            int i5 = 0;
            while (i5 < 5 && f(c2)) {
                i5++;
                int i6 = i2 + i5;
                if (i6 >= length) {
                    break;
                }
                c2 = charSequence.charAt(i6);
            }
            if (i5 >= 5) {
                return i2 - i;
            }
            char charAt2 = charSequence.charAt(i2);
            if (bArr[i2] == 63 && charAt2 != '?') {
                throw new h("Non-encodable character detected: " + charAt2 + " (Unicode: " + ((int) charAt2) + ')');
            }
            i2++;
        }
        return i2 - i;
    }
}
