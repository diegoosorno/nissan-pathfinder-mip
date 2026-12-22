package com.airbiquity.e.h;

import android.util.Log;

/* loaded from: classes.dex */
public class h {

    /* renamed from: b, reason: collision with root package name */
    private static final String[] f331b = {"Reserved", "ICMP", "IGMP", "GGP", "IP-in-IP encapsulation", "5", "TCP", "7", "EGP", "9", "10", "11", "12", "13", "14", "15", "16", "UDP"};
    private byte[] c;

    /* renamed from: a, reason: collision with root package name */
    boolean f332a = false;
    private int d = 0;
    private boolean e = false;
    private int f = 0;
    private int g = -1;
    private byte[] h = {0, 0, 0, 0};
    private byte[] i = {0, 0, 0, 0};
    private int j = 0;
    private int k = 0;
    private int l = 0;
    private int m = 0;
    private int n = 0;
    private int o = 0;
    private int p = 0;
    private int q = 0;
    private byte r = 0;
    private int s = 1;
    private int t = 0;

    public h(byte[] bArr) {
        a(bArr, bArr.length);
    }

    public h() {
    }

    public void a(byte[] bArr, int i) {
        boolean z = false;
        if (this.f332a) {
            Log.e("ERROR", "setBuffer() called while packet is locked");
        }
        this.c = bArr;
        this.d = i;
        this.e = false;
        this.r = (byte) 0;
        if (this.d >= 20 && x()) {
            if (6 == this.g) {
                z = t();
            } else if (17 == this.g) {
                z = v();
            }
            this.e = z;
        }
    }

    private boolean t() {
        this.t = 0;
        if (this.g != 6) {
            return false;
        }
        this.r = (byte) 1;
        if (this.d - this.f < 20) {
            return false;
        }
        this.j = (((this.c[this.f + 12] >> 4) & 15) * 4) + this.f;
        if (this.j > this.d) {
            return false;
        }
        this.k = com.airbiquity.e.i.a.a(this.c, this.f);
        this.l = com.airbiquity.e.i.a.a(this.c, this.f + 2);
        this.m = com.airbiquity.e.i.a.a(this.c, this.f + 4, 4);
        this.n = com.airbiquity.e.i.a.a(this.c, this.f + 8, 4);
        this.o = this.c[this.f + 13] & 63;
        this.p = com.airbiquity.e.i.a.a(this.c, this.f + 14, 2);
        int i = 40;
        while (i < this.j) {
            i += f(i);
        }
        if (i != this.j) {
            return false;
        }
        if (u() != 65535) {
            Log.e("TCPIPPacket", "Bad checksum?");
        }
        return true;
    }

    private int f(int i) {
        switch (this.c[i]) {
            case 0:
            case 1:
                return 1;
            case 2:
                if (i + 4 > this.j || this.c[i + 1] != 4) {
                    return this.d;
                }
                this.t = com.airbiquity.e.i.a.a(this.c, i + 2);
                return 4;
            default:
                int a2 = com.airbiquity.e.i.a.a(this.c[i + 1]);
                if (a2 + i > this.j) {
                    return this.d;
                }
                return a2;
        }
    }

    private int u() {
        int i = this.d - this.f;
        return com.airbiquity.e.i.a.a(i + com.airbiquity.e.i.a.a(com.airbiquity.e.i.a.a(com.airbiquity.e.i.a.a(0, this.c, this.f, (i + 1) / 2), this.h, 0, 2), this.i, 0, 2) + 6);
    }

    private boolean v() {
        if (this.g != 17) {
            return false;
        }
        this.r = (byte) 2;
        if (this.d - this.f < 8) {
            return false;
        }
        this.j = this.f + 8;
        if (this.j > this.d) {
            return false;
        }
        this.k = com.airbiquity.e.i.a.a(this.c, this.f);
        this.l = com.airbiquity.e.i.a.a(this.c, this.f + 2);
        this.q = com.airbiquity.e.i.a.a(this.c, this.f + 4);
        if (this.q + this.f == this.d) {
            return com.airbiquity.e.i.a.a(this.c, this.f + 6) + 0 == 0 || 65535 == w();
        }
        return false;
    }

    private int w() {
        int a2 = com.airbiquity.e.i.a.a(com.airbiquity.e.i.a.a(0, this.h, 0, 2), this.i, 0, 2) + 17 + this.q;
        for (int i = 0; i <= this.d; i += 2) {
            a2 += com.airbiquity.e.i.a.a(this.c, this.f + i);
        }
        return com.airbiquity.e.i.a.a(a2);
    }

    private boolean x() {
        int i;
        if ((this.c[0] >> 4) != 4 || (i = (this.c[0] & 15) * 4) > this.d || i < 20) {
            return false;
        }
        this.f = i;
        this.g = this.c[9];
        if (this.g != 6 && this.g != 17) {
            z();
        }
        if (com.airbiquity.e.i.a.a(this.c, 2) != this.d) {
            return false;
        }
        for (int i2 = 0; i2 < 4; i2++) {
            this.h[i2] = this.c[i2 + 12];
            this.i[i2] = this.c[i2 + 16];
        }
        if (65535 == y()) {
            return 6 == this.g || 17 == this.g;
        }
        return false;
    }

    private int y() {
        int i = 0;
        for (int i2 = 0; i2 < this.f; i2 += 2) {
            i += com.airbiquity.e.i.a.a(this.c, i2);
        }
        return com.airbiquity.e.i.a.a(i);
    }

    private void z() {
        if (this.g >= 0 && this.g < f331b.length) {
            Log.d("IP Protocol Version", f331b[this.g]);
        } else {
            Log.d("IP Protocol Version", "Unknown protocol - " + Integer.toString(this.g));
        }
    }

    public boolean a() {
        return this.e;
    }

    public int b() {
        return this.o;
    }

    public byte[] c() {
        return this.i;
    }

    public byte[] d() {
        return this.h;
    }

    public int e() {
        return this.l;
    }

    public int f() {
        return this.k;
    }

    public byte g() {
        return this.r;
    }

    public int h() {
        return this.m;
    }

    public void i() {
        byte[] bArr = this.h;
        this.h = this.i;
        this.i = bArr;
        int i = this.k;
        this.k = this.l;
        this.l = i;
    }

    public void a(int i) {
        this.o = i;
    }

    public void b(int i) {
        this.m = i;
    }

    public void c(int i) {
        this.n = i;
    }

    public void d(int i) {
        this.p = i;
    }

    public void j() {
        if (this.f332a) {
            throw new com.airbiquity.e.b.e("TCPIPPacket is locked while createMessage() is called");
        }
        int A = this.c != null ? this.d : A() + 40;
        if (this.c == null) {
            this.c = new byte[A];
            this.d = A;
        }
        g(A);
        B();
        if (this.d < this.c.length) {
            this.c[this.d] = 0;
        }
        com.airbiquity.e.i.a.b(com.airbiquity.e.i.a.b(u()), this.c, this.f + 16, 2);
        if (u() != 65535) {
            Log.e("TCPIPPacket", "ERROR while calculating TCP checksum");
        }
    }

    private int A() {
        if (this.t == 0) {
            return 0;
        }
        return 4;
    }

    private void B() {
        this.j = this.f + 20 + A();
        com.airbiquity.e.i.a.b(this.k, this.c, this.f, 2);
        com.airbiquity.e.i.a.b(this.l, this.c, this.f + 2, 2);
        com.airbiquity.e.i.a.b(this.m, this.c, this.f + 4, 4);
        com.airbiquity.e.i.a.b(this.n, this.c, this.f + 8, 4);
        this.c[this.f + 12] = (byte) ((((this.j - 20) / 4) << 4) & 240);
        this.c[this.f + 13] = (byte) (this.o & 63);
        com.airbiquity.e.i.a.b(this.p, this.c, this.f + 14, 2);
        com.airbiquity.e.i.a.b(0, this.c, this.f + 16, 2);
        com.airbiquity.e.i.a.b(0, this.c, this.f + 18, 2);
        if (this.t > 0) {
            this.c[this.f + 20] = 2;
            this.c[this.f + 21] = 4;
            com.airbiquity.e.i.a.b(this.t, this.c, this.f + 22, 2);
        }
    }

    private void g(int i) {
        this.f = 20;
        this.c[0] = (byte) ((this.f / 4) + 64);
        this.c[1] = 0;
        com.airbiquity.e.i.a.b(i, this.c, 2, 2);
        com.airbiquity.e.i.a.b(C(), this.c, 4, 2);
        byte[] bArr = this.c;
        this.c[7] = 0;
        bArr[6] = 0;
        this.c[8] = 55;
        this.c[9] = 6;
        byte[] bArr2 = this.c;
        this.c[11] = 0;
        bArr2[10] = 0;
        for (int i2 = 0; i2 < 4; i2++) {
            this.c[i2 + 12] = this.h[i2];
            this.c[i2 + 16] = this.i[i2];
        }
        com.airbiquity.e.i.a.b(com.airbiquity.e.i.a.b(y()), this.c, 10, 2);
        if (y() != 65535) {
            Log.e("TCPIPPacket", "ERROR while recalculating IP Checksum");
        }
    }

    private synchronized int C() {
        this.s++;
        return this.s;
    }

    public void k() {
        if (this.f332a) {
            Log.e("TCPIPPacket", "freeBuffer() called while packet is locked");
        }
        this.c = null;
    }

    public byte[] l() {
        return this.c;
    }

    public int m() {
        return this.d;
    }

    public int n() {
        return this.n;
    }

    public int o() {
        return this.d - this.j;
    }

    public int p() {
        return this.j;
    }

    public int q() {
        return this.p;
    }

    public void a(byte[] bArr, int i, int i2, int i3, byte[] bArr2, byte[] bArr3, int i4, int i5) {
        this.d = i + 20 + 20;
        this.t = 0;
        if (this.f332a) {
            Log.e("TCPIPPacket", "init() called while packet is locked");
        }
        for (int i6 = 0; i6 < 4; i6++) {
            this.h[i6] = bArr2[i6];
            this.i[i6] = bArr3[i6];
        }
        this.k = i4;
        this.l = i5;
        this.c = new byte[this.d];
        this.o = 0;
        this.f = 20;
        this.j = this.f + 20;
        this.g = i3;
        if (bArr != null && i > 0) {
            System.arraycopy(bArr, i2, this.c, this.f + 20, i);
        }
    }

    public String toString() {
        String str = ((((((a(this.h) + ":") + String.valueOf(this.k)) + " -> ") + a(this.i)) + ":") + String.valueOf(this.l)) + " (P" + String.valueOf(this.g) + ")";
        int i = this.d - this.j;
        String str2 = str + " TL " + this.d;
        if (i > 0) {
            str2 = (str2 + " DS " + i) + " DO " + this.j;
        }
        return (str2 + " SeqNo " + this.m + " AckNo " + this.n) + D();
    }

    private String D() {
        String str = (this.o & 16) == 16 ? "  ACK" : " ";
        if ((this.o & 1) == 1) {
            str = str + " FIN";
        }
        if ((this.o & 2) == 2) {
            str = str + " SYN";
        }
        if ((this.o & 4) == 4) {
            str = str + " RST";
        }
        if ((this.o & 8) == 8) {
            str = str + " PSH";
        }
        if ((this.o & 32) == 32) {
            return str + " URG";
        }
        return str;
    }

    private String a(byte[] bArr) {
        String valueOf = String.valueOf(com.airbiquity.e.i.a.a(bArr[0]));
        for (int i = 1; i < 4; i++) {
            valueOf = valueOf + "." + String.valueOf(com.airbiquity.e.i.a.a(bArr[i]));
        }
        return valueOf;
    }

    public int r() {
        if (this.t == 0) {
            return 536;
        }
        return this.t;
    }

    public void e(int i) {
        this.t = i;
    }

    public byte[] s() {
        if (this.c == null) {
            return null;
        }
        int p = p() + o();
        if (p > 0) {
            byte[] bArr = new byte[p];
            System.arraycopy(this.c, 0, bArr, 0, p - 1);
            return bArr;
        }
        return new byte[0];
    }
}
