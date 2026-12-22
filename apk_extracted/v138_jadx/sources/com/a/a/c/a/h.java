package com.a.a.c.a;

import java.nio.charset.Charset;

/* loaded from: classes.dex */
final class h {

    /* renamed from: a, reason: collision with root package name */
    String f151a;

    /* renamed from: b, reason: collision with root package name */
    StringBuilder f152b;
    int c;
    int d;
    k e;
    private l f;
    private com.a.a.b g;
    private com.a.a.b h;
    private int i;

    h(String str) {
        byte[] bytes = str.getBytes(Charset.forName("ISO-8859-1"));
        StringBuilder sb = new StringBuilder(bytes.length);
        int length = bytes.length;
        for (int i = 0; i < length; i++) {
            char c = (char) (bytes[i] & 255);
            if (c == '?' && str.charAt(i) != '?') {
                throw new IllegalArgumentException("Message contains characters outside ISO-8859-1 encoding.");
            }
            sb.append(c);
        }
        this.f151a = sb.toString();
        this.f = l.FORCE_NONE;
        this.f152b = new StringBuilder(str.length());
        this.d = -1;
    }

    public void a(l lVar) {
        this.f = lVar;
    }

    public void a(com.a.a.b bVar, com.a.a.b bVar2) {
        this.g = bVar;
        this.h = bVar2;
    }

    public void a(int i) {
        this.i = i;
    }

    public char a() {
        return this.f151a.charAt(this.c);
    }

    public void a(String str) {
        this.f152b.append(str);
    }

    public void a(char c) {
        this.f152b.append(c);
    }

    public int b() {
        return this.f152b.length();
    }

    public void b(int i) {
        this.d = i;
    }

    public void c() {
        this.d = -1;
    }

    public boolean d() {
        return this.c < h();
    }

    private int h() {
        return this.f151a.length() - this.i;
    }

    public int e() {
        return h() - this.c;
    }

    public void f() {
        c(b());
    }

    public void c(int i) {
        if (this.e == null || i > this.e.f156b) {
            this.e = k.a(i, this.f, this.g, this.h, true);
        }
    }

    public void g() {
        this.e = null;
    }
}
