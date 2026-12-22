package android.support.v4.view.a;

import android.os.Build;

/* loaded from: classes.dex */
public class g {

    /* renamed from: a, reason: collision with root package name */
    private static final c f98a;

    /* renamed from: b, reason: collision with root package name */
    private final Object f99b;

    interface c {
        Object a();

        void a(Object obj, int i);

        void a(Object obj, boolean z);

        void b(Object obj, int i);

        void c(Object obj, int i);
    }

    static class e implements c {
        e() {
        }

        @Override // android.support.v4.view.a.g.c
        public Object a() {
            return null;
        }

        @Override // android.support.v4.view.a.g.c
        public void a(Object obj, int i) {
        }

        @Override // android.support.v4.view.a.g.c
        public void b(Object obj, int i) {
        }

        @Override // android.support.v4.view.a.g.c
        public void a(Object obj, boolean z) {
        }

        @Override // android.support.v4.view.a.g.c
        public void c(Object obj, int i) {
        }
    }

    static class a extends e {
        a() {
        }

        @Override // android.support.v4.view.a.g.e, android.support.v4.view.a.g.c
        public Object a() {
            return h.a();
        }

        @Override // android.support.v4.view.a.g.e, android.support.v4.view.a.g.c
        public void a(Object obj, int i) {
            h.a(obj, i);
        }

        @Override // android.support.v4.view.a.g.e, android.support.v4.view.a.g.c
        public void b(Object obj, int i) {
            h.b(obj, i);
        }

        @Override // android.support.v4.view.a.g.e, android.support.v4.view.a.g.c
        public void a(Object obj, boolean z) {
            h.a(obj, z);
        }

        @Override // android.support.v4.view.a.g.e, android.support.v4.view.a.g.c
        public void c(Object obj, int i) {
            h.c(obj, i);
        }
    }

    static class b extends a {
        b() {
        }
    }

    static class d extends b {
        d() {
        }
    }

    static {
        if (Build.VERSION.SDK_INT >= 16) {
            f98a = new d();
            return;
        }
        if (Build.VERSION.SDK_INT >= 15) {
            f98a = new b();
        } else if (Build.VERSION.SDK_INT >= 14) {
            f98a = new a();
        } else {
            f98a = new e();
        }
    }

    public g(Object obj) {
        this.f99b = obj;
    }

    public static g a() {
        return new g(f98a.a());
    }

    public void a(boolean z) {
        f98a.a(this.f99b, z);
    }

    public void a(int i) {
        f98a.b(this.f99b, i);
    }

    public void b(int i) {
        f98a.a(this.f99b, i);
    }

    public void c(int i) {
        f98a.c(this.f99b, i);
    }

    public int hashCode() {
        if (this.f99b == null) {
            return 0;
        }
        return this.f99b.hashCode();
    }

    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (obj != null && getClass() == obj.getClass()) {
            g gVar = (g) obj;
            return this.f99b == null ? gVar.f99b == null : this.f99b.equals(gVar.f99b);
        }
        return false;
    }
}
