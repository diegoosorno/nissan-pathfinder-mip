package com.a.a.d;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.Map;

/* loaded from: classes.dex */
public final class d extends m {
    @Override // com.a.a.d.m, com.a.a.g
    public com.a.a.b.b a(String str, com.a.a.a aVar, int i, int i2, Map<com.a.a.c, ?> map) {
        if (aVar != com.a.a.a.CODE_128) {
            throw new IllegalArgumentException("Can only encode CODE_128, but got " + aVar);
        }
        return super.a(str, aVar, i, i2, map);
    }

    @Override // com.a.a.d.m
    public boolean[] a(String str) {
        int i;
        int i2;
        int i3;
        int i4 = 0;
        int length = str.length();
        if (length < 1 || length > 80) {
            throw new IllegalArgumentException("Contents length should be between 1 and 80 characters, but got " + length);
        }
        for (int i5 = 0; i5 < length; i5++) {
            char charAt = str.charAt(i5);
            if (charAt < ' ' || charAt > '~') {
                switch (charAt) {
                    case 241:
                    case 242:
                    case 243:
                    case 244:
                        break;
                    default:
                        throw new IllegalArgumentException("Bad character in input: " + charAt);
                }
            }
        }
        ArrayList<int[]> arrayList = new ArrayList();
        int i6 = 0;
        int i7 = 0;
        int i8 = 1;
        int i9 = 0;
        while (i6 < length) {
            int i10 = a(str, i6, i7 == 99 ? 2 : 4) ? 99 : 100;
            if (i10 == i7) {
                if (i7 == 100) {
                    i = str.charAt(i6) - ' ';
                    i3 = i6 + 1;
                    i2 = i7;
                } else {
                    switch (str.charAt(i6)) {
                        case 241:
                            i = 102;
                            i3 = i6 + 1;
                            i2 = i7;
                            break;
                        case 242:
                            i = 97;
                            i3 = i6 + 1;
                            i2 = i7;
                            break;
                        case 243:
                            i = 96;
                            i3 = i6 + 1;
                            i2 = i7;
                            break;
                        case 244:
                            i3 = i6 + 1;
                            i2 = i7;
                            i = 100;
                            break;
                        default:
                            i = Integer.parseInt(str.substring(i6, i6 + 2));
                            i3 = i6 + 2;
                            i2 = i7;
                            break;
                    }
                }
            } else {
                if (i7 != 0) {
                    i = i10;
                } else if (i10 == 100) {
                    i = 104;
                } else {
                    i = 105;
                }
                int i11 = i6;
                i2 = i10;
                i3 = i11;
            }
            arrayList.add(c.f164a[i]);
            int i12 = i9 + (i * i8);
            i8 = i3 != 0 ? i8 + 1 : i8;
            i9 = i12;
            i7 = i2;
            i6 = i3;
        }
        arrayList.add(c.f164a[i9 % 103]);
        arrayList.add(c.f164a[106]);
        int i13 = 0;
        for (int[] iArr : arrayList) {
            int length2 = iArr.length;
            int i14 = 0;
            while (i14 < length2) {
                int i15 = iArr[i14] + i13;
                i14++;
                i13 = i15;
            }
        }
        boolean[] zArr = new boolean[i13];
        Iterator it = arrayList.iterator();
        while (it.hasNext()) {
            i4 += a(zArr, i4, (int[]) it.next(), true);
        }
        return zArr;
    }

    private static boolean a(CharSequence charSequence, int i, int i2) {
        int i3 = i + i2;
        int length = charSequence.length();
        while (i < i3 && i < length) {
            char charAt = charSequence.charAt(i);
            if (charAt < '0' || charAt > '9') {
                if (charAt != 241) {
                    return false;
                }
                i3++;
            }
            i++;
        }
        return i3 <= length;
    }
}
