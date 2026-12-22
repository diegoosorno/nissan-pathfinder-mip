package com.airbiquity.g;

/* loaded from: classes.dex */
public class c {
    private static String a(byte[] bArr, byte[] bArr2, byte[] bArr3, byte[] bArr4) {
        byte[] bArr5 = new byte[bArr.length + bArr2.length + bArr3.length + bArr4.length];
        System.arraycopy(bArr, 0, bArr5, 0, bArr.length);
        System.arraycopy(bArr2, 0, bArr5, bArr.length, bArr2.length);
        System.arraycopy(bArr3, 0, bArr5, bArr.length + bArr2.length, bArr3.length);
        System.arraycopy(bArr4, 0, bArr5, bArr.length + bArr2.length + bArr3.length, bArr4.length);
        for (int i = 0; i < bArr5.length; i++) {
            bArr5[i] = (byte) (d.f354a[i] ^ bArr5[i]);
        }
        return new String(bArr5) + "=";
    }

    public static String a(String str) {
        String a2 = a(d.j, d.k, d.l, d.m);
        if (str.toString().indexOf("nissan-mipgw-test.labviaaq.com") != -1 || str.toString().indexOf("nissan-mipgw-test2.labviaaq.com") != -1 || str.toString().indexOf("nissan-mipgw-test.viaaq.net") != -1 || str.toString().indexOf("nissan-mipgw-test2.viaaq.net") != -1) {
            return a(d.f355b, d.c, d.d, d.e);
        }
        return a2;
    }
}
