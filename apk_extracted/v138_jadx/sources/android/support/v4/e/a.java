package android.support.v4.e;

import android.content.Context;
import android.graphics.Canvas;
import android.os.Build;

/* loaded from: classes.dex */
public class a {

    /* renamed from: b, reason: collision with root package name */
    private static final c f69b;

    /* renamed from: a, reason: collision with root package name */
    private Object f70a;

    interface c {
        Object a(Context context);

        void a(Object obj, int i, int i2);

        boolean a(Object obj);

        boolean a(Object obj, float f);

        boolean a(Object obj, Canvas canvas);

        void b(Object obj);

        boolean c(Object obj);
    }

    static {
        if (Build.VERSION.SDK_INT >= 14) {
            f69b = new b();
        } else {
            f69b = new C0002a();
        }
    }

    /* renamed from: android.support.v4.e.a$a, reason: collision with other inner class name */
    static class C0002a implements c {
        C0002a() {
        }

        @Override // android.support.v4.e.a.c
        public Object a(Context context) {
            return null;
        }

        @Override // android.support.v4.e.a.c
        public void a(Object obj, int i, int i2) {
        }

        @Override // android.support.v4.e.a.c
        public boolean a(Object obj) {
            return true;
        }

        @Override // android.support.v4.e.a.c
        public void b(Object obj) {
        }

        @Override // android.support.v4.e.a.c
        public boolean a(Object obj, float f) {
            return false;
        }

        @Override // android.support.v4.e.a.c
        public boolean c(Object obj) {
            return false;
        }

        @Override // android.support.v4.e.a.c
        public boolean a(Object obj, Canvas canvas) {
            return false;
        }
    }

    static class b implements c {
        b() {
        }

        @Override // android.support.v4.e.a.c
        public Object a(Context context) {
            return android.support.v4.e.b.a(context);
        }

        @Override // android.support.v4.e.a.c
        public void a(Object obj, int i, int i2) {
            android.support.v4.e.b.a(obj, i, i2);
        }

        @Override // android.support.v4.e.a.c
        public boolean a(Object obj) {
            return android.support.v4.e.b.a(obj);
        }

        @Override // android.support.v4.e.a.c
        public void b(Object obj) {
            android.support.v4.e.b.b(obj);
        }

        @Override // android.support.v4.e.a.c
        public boolean a(Object obj, float f) {
            return android.support.v4.e.b.a(obj, f);
        }

        @Override // android.support.v4.e.a.c
        public boolean c(Object obj) {
            return android.support.v4.e.b.c(obj);
        }

        @Override // android.support.v4.e.a.c
        public boolean a(Object obj, Canvas canvas) {
            return android.support.v4.e.b.a(obj, canvas);
        }
    }

    public a(Context context) {
        this.f70a = f69b.a(context);
    }

    public void a(int i, int i2) {
        f69b.a(this.f70a, i, i2);
    }

    public boolean a() {
        return f69b.a(this.f70a);
    }

    public void b() {
        f69b.b(this.f70a);
    }

    public boolean a(float f) {
        return f69b.a(this.f70a, f);
    }

    public boolean c() {
        return f69b.c(this.f70a);
    }

    public boolean a(Canvas canvas) {
        return f69b.a(this.f70a, canvas);
    }
}
