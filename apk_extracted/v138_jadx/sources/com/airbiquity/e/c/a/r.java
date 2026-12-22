package com.airbiquity.e.c.a;

/* loaded from: classes.dex */
public class r {

    /* renamed from: a, reason: collision with root package name */
    public final String f295a;

    /* renamed from: b, reason: collision with root package name */
    public final String f296b;
    public final String c;
    public final byte[] d;

    public r(String str, String str2, String str3, byte[] bArr) {
        this.f295a = str == null ? "" : str;
        this.f296b = str2 == null ? "" : str2;
        this.c = str3;
        this.d = bArr == null ? new byte[0] : bArr;
    }

    public String toString() {
        String str = "size=" + this.d.length;
        if ("application/json".equalsIgnoreCase(this.c) && this.d.length > 1) {
            str = new String(this.d);
        }
        return "URL=" + this.f295a + " method=" + this.f296b + " type=" + this.c + " cont " + str;
    }
}
