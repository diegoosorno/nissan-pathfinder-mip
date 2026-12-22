package com.andr.volley.toolbox;

import android.graphics.Bitmap;
import android.os.Handler;
import android.os.Looper;
import com.andr.volley.l;
import com.andr.volley.m;
import com.andr.volley.n;
import com.andr.volley.s;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedList;

/* loaded from: classes.dex */
public class g {

    /* renamed from: a, reason: collision with root package name */
    private final m f418a;
    private final b c;
    private Runnable g;

    /* renamed from: b, reason: collision with root package name */
    private int f419b = 100;
    private final HashMap<String, a> d = new HashMap<>();
    private final HashMap<String, a> e = new HashMap<>();
    private final Handler f = new Handler(Looper.getMainLooper());

    public interface b {
        Bitmap a(String str);

        void b(String str, Bitmap bitmap);
    }

    public interface d extends n.a {
        void a(c cVar, boolean z);
    }

    public g(m mVar, b bVar) {
        this.f418a = mVar;
        this.c = bVar;
    }

    public c a(String str, d dVar, int i, int i2) {
        a();
        String a2 = a(str, i, i2);
        Bitmap a3 = this.c.a(a2);
        if (a3 != null) {
            c cVar = new c(a3, str, null, null);
            dVar.a(cVar, true);
            return cVar;
        }
        c cVar2 = new c(null, str, a2, dVar);
        dVar.a(cVar2, true);
        a aVar = this.d.get(a2);
        if (aVar != null) {
            aVar.a(cVar2);
            return cVar2;
        }
        l<Bitmap> a4 = a(str, i, i2, a2);
        this.f418a.a(a4);
        this.d.put(a2, new a(a4, cVar2));
        return cVar2;
    }

    protected l<Bitmap> a(String str, int i, int i2, final String str2) {
        return new h(str, new n.b<Bitmap>() { // from class: com.andr.volley.toolbox.g.1
            @Override // com.andr.volley.n.b
            public void a(Bitmap bitmap) {
                g.this.a(str2, bitmap);
            }
        }, i, i2, Bitmap.Config.RGB_565, new n.a() { // from class: com.andr.volley.toolbox.g.2
            @Override // com.andr.volley.n.a
            public void a(s sVar) {
                g.this.a(str2, sVar);
            }
        });
    }

    protected void a(String str, Bitmap bitmap) {
        this.c.b(str, bitmap);
        a remove = this.d.remove(str);
        if (remove == null) {
            return;
        }
        remove.c = bitmap;
        a(str, remove);
    }

    protected void a(String str, s sVar) {
        a remove = this.d.remove(str);
        if (remove != null) {
            remove.a(sVar);
            a(str, remove);
        }
    }

    public class c {

        /* renamed from: b, reason: collision with root package name */
        private Bitmap f428b;
        private final d c;
        private final String d;
        private final String e;

        public c(Bitmap bitmap, String str, String str2, d dVar) {
            this.f428b = bitmap;
            this.e = str;
            this.d = str2;
            this.c = dVar;
        }

        public void a() {
            if (this.c != null) {
                a aVar = (a) g.this.d.get(this.d);
                if (aVar == null) {
                    a aVar2 = (a) g.this.e.get(this.d);
                    if (aVar2 != null) {
                        aVar2.b(this);
                        if (aVar2.e.size() == 0) {
                            g.this.e.remove(this.d);
                            return;
                        }
                        return;
                    }
                    return;
                }
                if (aVar.b(this)) {
                    g.this.d.remove(this.d);
                }
            }
        }

        public Bitmap b() {
            return this.f428b;
        }

        public String c() {
            return this.e;
        }
    }

    private class a {

        /* renamed from: b, reason: collision with root package name */
        private final l<?> f426b;
        private Bitmap c;
        private s d;
        private final LinkedList<c> e = new LinkedList<>();

        public a(l<?> lVar, c cVar) {
            this.f426b = lVar;
            this.e.add(cVar);
        }

        public void a(s sVar) {
            this.d = sVar;
        }

        public s a() {
            return this.d;
        }

        public void a(c cVar) {
            this.e.add(cVar);
        }

        public boolean b(c cVar) {
            this.e.remove(cVar);
            if (this.e.size() != 0) {
                return false;
            }
            this.f426b.f();
            return true;
        }
    }

    private void a(String str, a aVar) {
        this.e.put(str, aVar);
        if (this.g == null) {
            this.g = new Runnable() { // from class: com.andr.volley.toolbox.g.3
                @Override // java.lang.Runnable
                public void run() {
                    for (a aVar2 : g.this.e.values()) {
                        Iterator it = aVar2.e.iterator();
                        while (it.hasNext()) {
                            c cVar = (c) it.next();
                            if (cVar.c != null) {
                                if (aVar2.a() == null) {
                                    cVar.f428b = aVar2.c;
                                    cVar.c.a(cVar, false);
                                } else {
                                    cVar.c.a(aVar2.a());
                                }
                            }
                        }
                    }
                    g.this.e.clear();
                    g.this.g = null;
                }
            };
            this.f.postDelayed(this.g, this.f419b);
        }
    }

    private void a() {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            throw new IllegalStateException("ImageLoader must be invoked from the main thread.");
        }
    }

    private static String a(String str, int i, int i2) {
        return new StringBuilder(str.length() + 12).append("#W").append(i).append("#H").append(i2).append(str).toString();
    }
}
