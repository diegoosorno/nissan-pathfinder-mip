package android.support.v4.view.a;

import android.os.Build;
import android.os.Bundle;
import android.support.v4.view.a.e;
import android.support.v4.view.a.f;
import java.util.ArrayList;
import java.util.List;

/* loaded from: classes.dex */
public class d {

    /* renamed from: a, reason: collision with root package name */
    private static final a f90a;

    /* renamed from: b, reason: collision with root package name */
    private final Object f91b;

    interface a {
        Object a(d dVar);
    }

    /* renamed from: android.support.v4.view.a.d$d, reason: collision with other inner class name */
    static class C0005d implements a {
        C0005d() {
        }

        @Override // android.support.v4.view.a.d.a
        public Object a(d dVar) {
            return null;
        }
    }

    static class b extends C0005d {
        b() {
        }

        @Override // android.support.v4.view.a.d.C0005d, android.support.v4.view.a.d.a
        public Object a(final d dVar) {
            return e.a(new e.a() { // from class: android.support.v4.view.a.d.b.1
                @Override // android.support.v4.view.a.e.a
                public boolean a(int i, int i2, Bundle bundle) {
                    return dVar.a(i, i2, bundle);
                }

                @Override // android.support.v4.view.a.e.a
                public List<Object> a(String str, int i) {
                    List<android.support.v4.view.a.a> a2 = dVar.a(str, i);
                    ArrayList arrayList = new ArrayList();
                    int size = a2.size();
                    for (int i2 = 0; i2 < size; i2++) {
                        arrayList.add(a2.get(i2).a());
                    }
                    return arrayList;
                }

                @Override // android.support.v4.view.a.e.a
                public Object a(int i) {
                    android.support.v4.view.a.a a2 = dVar.a(i);
                    if (a2 == null) {
                        return null;
                    }
                    return a2.a();
                }
            });
        }
    }

    static class c extends C0005d {
        c() {
        }

        @Override // android.support.v4.view.a.d.C0005d, android.support.v4.view.a.d.a
        public Object a(final d dVar) {
            return f.a(new f.a() { // from class: android.support.v4.view.a.d.c.1
                @Override // android.support.v4.view.a.f.a
                public boolean a(int i, int i2, Bundle bundle) {
                    return dVar.a(i, i2, bundle);
                }

                @Override // android.support.v4.view.a.f.a
                public List<Object> a(String str, int i) {
                    List<android.support.v4.view.a.a> a2 = dVar.a(str, i);
                    ArrayList arrayList = new ArrayList();
                    int size = a2.size();
                    for (int i2 = 0; i2 < size; i2++) {
                        arrayList.add(a2.get(i2).a());
                    }
                    return arrayList;
                }

                @Override // android.support.v4.view.a.f.a
                public Object a(int i) {
                    android.support.v4.view.a.a a2 = dVar.a(i);
                    if (a2 == null) {
                        return null;
                    }
                    return a2.a();
                }

                @Override // android.support.v4.view.a.f.a
                public Object b(int i) {
                    android.support.v4.view.a.a b2 = dVar.b(i);
                    if (b2 == null) {
                        return null;
                    }
                    return b2.a();
                }
            });
        }
    }

    static {
        if (Build.VERSION.SDK_INT >= 19) {
            f90a = new c();
        } else if (Build.VERSION.SDK_INT >= 16) {
            f90a = new b();
        } else {
            f90a = new C0005d();
        }
    }

    public d() {
        this.f91b = f90a.a(this);
    }

    public d(Object obj) {
        this.f91b = obj;
    }

    public Object a() {
        return this.f91b;
    }

    public android.support.v4.view.a.a a(int i) {
        return null;
    }

    public boolean a(int i, int i2, Bundle bundle) {
        return false;
    }

    public List<android.support.v4.view.a.a> a(String str, int i) {
        return null;
    }

    public android.support.v4.view.a.a b(int i) {
        return null;
    }
}
