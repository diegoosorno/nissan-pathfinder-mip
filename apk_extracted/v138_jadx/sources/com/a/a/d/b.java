package com.a.a.d;

import java.util.Arrays;

/* loaded from: classes.dex */
public final class b extends m {

    /* renamed from: a, reason: collision with root package name */
    private static final char[] f162a = {'A', 'B', 'C', 'D'};

    /* renamed from: b, reason: collision with root package name */
    private static final char[] f163b = {'T', 'N', '*', 'E'};

    @Override // com.a.a.d.m
    public boolean[] a(String str) {
        int i;
        if (!a.a(f162a, Character.toUpperCase(str.charAt(0)))) {
            throw new IllegalArgumentException("Codabar should start with one of the following: " + Arrays.toString(f162a));
        }
        if (!a.a(f163b, Character.toUpperCase(str.charAt(str.length() - 1)))) {
            throw new IllegalArgumentException("Codabar should end with one of the following: " + Arrays.toString(f163b));
        }
        char[] cArr = {'/', ':', '+', '.'};
        int i2 = 20;
        for (int i3 = 1; i3 < str.length() - 1; i3++) {
            if (Character.isDigit(str.charAt(i3)) || str.charAt(i3) == '-' || str.charAt(i3) == '$') {
                i2 += 9;
            } else if (a.a(cArr, str.charAt(i3))) {
                i2 += 10;
            } else {
                throw new IllegalArgumentException("Cannot encode : '" + str.charAt(i3) + '\'');
            }
        }
        boolean[] zArr = new boolean[(str.length() - 1) + i2];
        int i4 = 0;
        for (int i5 = 0; i5 < str.length(); i5++) {
            char upperCase = Character.toUpperCase(str.charAt(i5));
            if (i5 == str.length() - 1) {
                switch (upperCase) {
                    case '*':
                        upperCase = 'C';
                        break;
                    case 'E':
                        upperCase = 'D';
                        break;
                    case 'N':
                        upperCase = 'B';
                        break;
                    case 'T':
                        upperCase = 'A';
                        break;
                }
            }
            int i6 = 0;
            while (true) {
                if (i6 >= a.f160a.length) {
                    i = 0;
                } else if (upperCase != a.f160a[i6]) {
                    i6++;
                } else {
                    i = a.f161b[i6];
                }
            }
            int i7 = 0;
            int i8 = 0;
            boolean z = true;
            while (i7 < 7) {
                zArr[i4] = z;
                int i9 = i4 + 1;
                if (((i >> (6 - i7)) & 1) == 0 || i8 == 1) {
                    i7++;
                    i8 = 0;
                    z = !z;
                    i4 = i9;
                } else {
                    i8++;
                    i4 = i9;
                }
            }
            if (i5 < str.length() - 1) {
                zArr[i4] = false;
                i4++;
            }
        }
        return zArr;
    }
}
