package com.a.a.d;

/* loaded from: classes.dex */
public abstract class o extends l {

    /* renamed from: b, reason: collision with root package name */
    static final int[] f173b = {1, 1, 1};
    static final int[] c = {1, 1, 1, 1, 1};
    static final int[][] d = {new int[]{3, 2, 1, 1}, new int[]{2, 2, 2, 1}, new int[]{2, 1, 2, 2}, new int[]{1, 4, 1, 1}, new int[]{1, 1, 3, 2}, new int[]{1, 2, 3, 1}, new int[]{1, 1, 1, 4}, new int[]{1, 3, 1, 2}, new int[]{1, 2, 1, 3}, new int[]{3, 1, 1, 2}};
    static final int[][] e = new int[20][];

    static {
        int i = 10;
        System.arraycopy(d, 0, e, 0, 10);
        while (true) {
            int i2 = i;
            if (i2 < 20) {
                int[] iArr = d[i2 - 10];
                int[] iArr2 = new int[iArr.length];
                for (int i3 = 0; i3 < iArr.length; i3++) {
                    iArr2[i3] = iArr[(iArr.length - i3) - 1];
                }
                e[i2] = iArr2;
                i = i2 + 1;
            } else {
                return;
            }
        }
    }

    static boolean a(CharSequence charSequence) {
        int length = charSequence.length();
        if (length == 0) {
            return false;
        }
        int i = 0;
        for (int i2 = length - 2; i2 >= 0; i2 -= 2) {
            int charAt = charSequence.charAt(i2) - '0';
            if (charAt < 0 || charAt > 9) {
                throw com.a.a.d.a();
            }
            i += charAt;
        }
        int i3 = i * 3;
        for (int i4 = length - 1; i4 >= 0; i4 -= 2) {
            int charAt2 = charSequence.charAt(i4) - '0';
            if (charAt2 < 0 || charAt2 > 9) {
                throw com.a.a.d.a();
            }
            i3 += charAt2;
        }
        return i3 % 10 == 0;
    }
}
