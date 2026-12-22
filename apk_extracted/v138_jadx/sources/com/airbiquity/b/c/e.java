package com.airbiquity.b.c;

import android.util.Log;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;

/* loaded from: classes.dex */
public class e {

    /* renamed from: a, reason: collision with root package name */
    public final int f245a;

    /* renamed from: b, reason: collision with root package name */
    public final short f246b;
    public final int c;
    public final short d;
    public final short e;
    public final short f;
    public final short g;
    public final byte[] h;
    public final short i;
    public final short j;

    public e(byte[] bArr) {
        this.f245a = com.airbiquity.b.d.b.a(bArr, 0);
        this.f246b = com.airbiquity.b.d.b.b(bArr, 4);
        this.c = com.airbiquity.b.d.b.a(bArr, 6);
        this.d = com.airbiquity.b.d.b.b(bArr, 10);
        this.e = com.airbiquity.b.d.b.b(bArr, 12);
        this.f = com.airbiquity.b.d.b.b(bArr, 14);
        this.g = com.airbiquity.b.d.b.b(bArr, 16);
        this.h = new byte[this.c];
        System.arraycopy(bArr, 18, this.h, 0, this.h.length);
        int i = this.c + 18;
        this.i = com.airbiquity.b.d.b.b(bArr, i);
        this.j = com.airbiquity.b.d.a.a(bArr, i);
    }

    public int a() {
        return this.c + 18 + 2;
    }

    public boolean b() {
        return this.i == this.j;
    }

    public byte c() {
        return (byte) ((this.d >>> 12) & 15);
    }

    public static byte[] a(byte[] bArr, int i, int i2, short s, short s2, short s3, short s4) {
        try {
            ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream(i2 + 18 + 2);
            DataOutputStream dataOutputStream = new DataOutputStream(byteArrayOutputStream);
            a(i2, s, s2, s3, s4, dataOutputStream);
            dataOutputStream.write(bArr, i, i2);
            dataOutputStream.writeShort(0);
            byte[] byteArray = byteArrayOutputStream.toByteArray();
            dataOutputStream.close();
            byteArrayOutputStream.close();
            int length = byteArray.length - 2;
            System.arraycopy(com.airbiquity.b.d.b.a(com.airbiquity.b.d.a.a(byteArray, length)), 0, byteArray, length, 2);
            return byteArray;
        } catch (IOException e) {
            Log.e("MspSegment", "", e);
            return null;
        }
    }

    public static byte[] a(short s, short s2, short s3) {
        byte[] a2 = com.airbiquity.b.d.b.a(s3);
        return a(a2, 0, a2.length, s2, (short) 1, (short) 1, s);
    }

    public static byte[] a(short s, short s2) {
        byte[] bArr = new byte[0];
        return a(bArr, 0, bArr.length, s2, (short) 1, (short) 1, s);
    }

    public static void a(int i, short s, short s2, short s3, int i2, DataOutputStream dataOutputStream) {
        try {
            dataOutputStream.writeInt(1212248077);
            dataOutputStream.writeShort(257);
            dataOutputStream.writeInt(i);
            dataOutputStream.writeShort(s);
            dataOutputStream.writeShort(s2);
            dataOutputStream.writeShort(s3);
            dataOutputStream.writeShort(i2);
        } catch (IOException e) {
            Log.e("MspSegment", "createHeader", e);
        }
    }
}
