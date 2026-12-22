package a;

import java.io.OutputStream;
import java.net.InetAddress;

/* loaded from: classes.dex */
public abstract class e {

    /* renamed from: a, reason: collision with root package name */
    public InetAddress f6a;

    /* renamed from: b, reason: collision with root package name */
    public int f7b;
    public int c;
    public int d;
    public String e;
    public String f;

    public abstract void a(OutputStream outputStream);

    e(int i, InetAddress inetAddress, int i2) {
        this.f6a = null;
        this.e = null;
        this.f = null;
        this.d = i;
        this.f6a = inetAddress;
        this.c = i2;
    }

    e() {
        this.f6a = null;
        this.e = null;
        this.f = null;
    }

    public InetAddress a() {
        return this.f6a;
    }

    public String toString() {
        return "Proxy Message:\nVersion:" + this.f7b + "\nCommand:" + this.d + "\nIP:     " + this.f6a + "\nPort:   " + this.c + "\nUser:   " + this.f + "\n";
    }

    static final String a(byte[] bArr, int i) {
        String str = "" + (bArr[i] & 255);
        for (int i2 = i + 1; i2 < i + 4; i2++) {
            str = str + "." + (bArr[i2] & 255);
        }
        return str;
    }

    static final String b(byte[] bArr, int i) {
        return null;
    }
}
