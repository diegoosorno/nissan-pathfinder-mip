package com.airbiquity.b.c;

/* loaded from: classes.dex */
public class b {
    private static b c = new b();

    /* renamed from: a, reason: collision with root package name */
    private int f239a = 1;

    /* renamed from: b, reason: collision with root package name */
    private short f240b = 1;

    private b() {
    }

    public static b a() {
        return c;
    }

    public synchronized int b() {
        int i;
        if (this.f239a < 0) {
            this.f239a = 1;
        }
        i = this.f239a;
        this.f239a = i + 1;
        return i;
    }

    public synchronized short c() {
        short s;
        if (this.f240b < 0) {
            this.f240b = (short) 1;
        }
        s = this.f240b;
        this.f240b = (short) (s + 1);
        return s;
    }
}
