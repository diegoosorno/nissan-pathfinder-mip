package com.airbiquity.e.i;

/* loaded from: classes.dex */
public class a {
    public static int a(byte b2) {
        if (b2 < 0) {
            return b2 + 256;
        }
        return b2;
    }

    public static int a(byte[] bArr, int i) {
        return ((b(bArr, i) << 8) & 65280) + b(bArr, i + 1);
    }

    public static int b(byte[] bArr, int i) {
        if (bArr == null || i >= bArr.length || i < 0) {
            return 0;
        }
        return a(bArr[i]);
    }

    public static int a(int i) {
        while (((-65536) & i) != 0) {
            i = (65535 & i) + (i >>> 16);
        }
        return i;
    }

    public static int a(byte[] bArr, int i, int i2) {
        int i3 = 0;
        for (int i4 = 0; i4 < 4 && i4 < i2 && i4 + i < bArr.length; i4++) {
            i3 = (i3 * 256) + a(bArr[i4 + i]);
        }
        return i3;
    }

    public static int a(int i, byte[] bArr, int i2, int i3) {
        for (int i4 = 0; i4 < i3; i4++) {
            i += a(bArr, (i4 * 2) + i2);
        }
        return i;
    }

    public static String a(byte[] bArr) {
        if (bArr == null || bArr.length <= 0) {
            return "";
        }
        String str = "";
        int i = 0;
        while (i < bArr.length) {
            if (i > 0) {
                str = str + ".";
            }
            String str2 = str + a(bArr[i]);
            i++;
            str = str2;
        }
        return str;
    }

    public static void b(int i, byte[] bArr, int i2, int i3) {
        for (int i4 = 0; i4 < 4 && i4 < i3 && bArr != null; i4++) {
            bArr[i4 + i2] = (byte) (i >>> (((i3 - 1) - i4) * 8));
        }
    }

    public static int b(int i) {
        return (i ^ (-1)) & 65535;
    }
}
