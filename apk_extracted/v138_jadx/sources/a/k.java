package a;

import java.io.IOException;

/* loaded from: classes.dex */
public class k extends IOException {

    /* renamed from: a, reason: collision with root package name */
    static final String[] f12a = {"Succeeded", "General SOCKS server failure", "Connection not allowed by ruleset", "Network unreachable", "Host unreachable", "Connection refused", "TTL expired", "Command not supported", "Address type not supported"};

    /* renamed from: b, reason: collision with root package name */
    static final String[] f13b = {"SOCKS server not specified", "Unable to contact SOCKS server", "IO error", "None of Authentication methods are supported", "Authentication failed", "General SOCKS fault"};
    String c;
    int d;

    public k(int i) {
        this.d = i;
        if ((i >> 16) == 0) {
            this.c = i <= f12a.length ? f12a[i] : "Unknown error message";
        } else {
            int i2 = (i >> 16) - 1;
            this.c = i2 <= f13b.length ? f13b[i2] : "Unknown error message";
        }
    }

    public k(int i, String str) {
        this.d = i;
        this.c = str;
    }

    @Override // java.lang.Throwable
    public String toString() {
        return this.c;
    }
}
