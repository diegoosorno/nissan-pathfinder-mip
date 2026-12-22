package com.andr.volley;

import java.util.Collections;
import java.util.Map;

/* loaded from: classes.dex */
public interface b {
    a a(String str);

    void a();

    void a(String str, a aVar);

    public static class a {

        /* renamed from: a, reason: collision with root package name */
        public byte[] f367a;

        /* renamed from: b, reason: collision with root package name */
        public String f368b;
        public long c;
        public long d;
        public long e;
        public Map<String, String> f = Collections.emptyMap();

        public boolean a() {
            return this.d < System.currentTimeMillis();
        }

        public boolean b() {
            return this.e < System.currentTimeMillis();
        }
    }
}
