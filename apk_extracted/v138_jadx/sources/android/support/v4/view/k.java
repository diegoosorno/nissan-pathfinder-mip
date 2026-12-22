package android.support.v4.view;

import android.graphics.Paint;
import android.os.Build;
import android.view.View;

/* loaded from: classes.dex */
public class k {

    /* renamed from: a, reason: collision with root package name */
    static final i f105a;

    interface i {
        int a(View view);

        void a(View view, int i, Paint paint);

        void a(View view, android.support.v4.view.a aVar);

        void a(View view, Runnable runnable);

        boolean a(View view, int i);

        void b(View view);

        void b(View view, int i);

        int c(View view);
    }

    static class a implements i {
        a() {
        }

        @Override // android.support.v4.view.k.i
        public boolean a(View view, int i) {
            return false;
        }

        @Override // android.support.v4.view.k.i
        public int a(View view) {
            return 2;
        }

        @Override // android.support.v4.view.k.i
        public void a(View view, android.support.v4.view.a aVar) {
        }

        @Override // android.support.v4.view.k.i
        public void b(View view) {
            view.postInvalidateDelayed(a());
        }

        @Override // android.support.v4.view.k.i
        public void a(View view, Runnable runnable) {
            view.postDelayed(runnable, a());
        }

        long a() {
            return 10L;
        }

        @Override // android.support.v4.view.k.i
        public int c(View view) {
            return 0;
        }

        @Override // android.support.v4.view.k.i
        public void b(View view, int i) {
        }

        @Override // android.support.v4.view.k.i
        public void a(View view, int i, Paint paint) {
        }
    }

    static class b extends a {
        b() {
        }
    }

    static class c extends b {
        c() {
        }

        @Override // android.support.v4.view.k.a, android.support.v4.view.k.i
        public int a(View view) {
            return l.a(view);
        }
    }

    static class d extends c {
        d() {
        }

        @Override // android.support.v4.view.k.a
        long a() {
            return m.a();
        }

        @Override // android.support.v4.view.k.a, android.support.v4.view.k.i
        public void a(View view, int i, Paint paint) {
            m.a(view, i, paint);
        }
    }

    static class e extends d {
        e() {
        }

        @Override // android.support.v4.view.k.a, android.support.v4.view.k.i
        public boolean a(View view, int i) {
            return n.a(view, i);
        }

        @Override // android.support.v4.view.k.a, android.support.v4.view.k.i
        public void a(View view, android.support.v4.view.a aVar) {
            n.a(view, aVar.a());
        }
    }

    static class f extends e {
        f() {
        }

        @Override // android.support.v4.view.k.a, android.support.v4.view.k.i
        public void b(View view) {
            o.a(view);
        }

        @Override // android.support.v4.view.k.a, android.support.v4.view.k.i
        public void a(View view, Runnable runnable) {
            o.a(view, runnable);
        }

        @Override // android.support.v4.view.k.a, android.support.v4.view.k.i
        public int c(View view) {
            return o.b(view);
        }

        @Override // android.support.v4.view.k.a, android.support.v4.view.k.i
        public void b(View view, int i) {
            o.a(view, i);
        }
    }

    static class g extends f {
        g() {
        }
    }

    static class h extends g {
        h() {
        }
    }

    static {
        int i2 = Build.VERSION.SDK_INT;
        if (i2 >= 19) {
            f105a = new h();
            return;
        }
        if (i2 >= 17) {
            f105a = new g();
            return;
        }
        if (i2 >= 16) {
            f105a = new f();
            return;
        }
        if (i2 >= 14) {
            f105a = new e();
            return;
        }
        if (i2 >= 11) {
            f105a = new d();
        } else if (i2 >= 9) {
            f105a = new c();
        } else {
            f105a = new a();
        }
    }

    public static boolean a(View view, int i2) {
        return f105a.a(view, i2);
    }

    public static int a(View view) {
        return f105a.a(view);
    }

    public static void a(View view, android.support.v4.view.a aVar) {
        f105a.a(view, aVar);
    }

    public static void b(View view) {
        f105a.b(view);
    }

    public static void a(View view, Runnable runnable) {
        f105a.a(view, runnable);
    }

    public static int c(View view) {
        return f105a.c(view);
    }

    public static void b(View view, int i2) {
        f105a.b(view, i2);
    }

    public static void a(View view, int i2, Paint paint) {
        f105a.a(view, i2, paint);
    }
}
