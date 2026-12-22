package com.andr.volley;

import com.andr.volley.b;

/* loaded from: classes.dex */
public class n<T> {

    /* renamed from: a, reason: collision with root package name */
    public final T f392a;

    /* renamed from: b, reason: collision with root package name */
    public final b.a f393b;
    public final s c;
    public boolean d;

    public interface a {
        void a(s sVar);
    }

    public interface b<T> {
        void a(T t);
    }

    public static <T> n<T> a(T t, b.a aVar) {
        return new n<>(t, aVar);
    }

    public static <T> n<T> a(s sVar) {
        return new n<>(sVar);
    }

    public boolean a() {
        return this.c == null;
    }

    private n(T t, b.a aVar) {
        this.d = false;
        this.f392a = t;
        this.f393b = aVar;
        this.c = null;
    }

    private n(s sVar) {
        this.d = false;
        this.f392a = null;
        this.f393b = null;
        this.c = sVar;
    }
}
