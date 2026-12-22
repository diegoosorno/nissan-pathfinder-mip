package com.airbiquity.e.e;

import com.airbiquity.e.b.e;
import com.airbiquity.e.h.h;
import java.util.ArrayList;

/* loaded from: classes.dex */
public class c {

    /* renamed from: a, reason: collision with root package name */
    public final ArrayList<b> f306a;

    /* renamed from: b, reason: collision with root package name */
    public final ArrayList<Object> f307b;
    public final int c;
    private boolean d;

    public c() {
        this.d = true;
        this.f306a = new ArrayList<>();
        this.f307b = new ArrayList<>();
        this.c = 16;
        b();
    }

    public c(int i) {
        this.d = true;
        this.f306a = new ArrayList<>();
        this.f307b = new ArrayList<>();
        this.c = i;
        b();
    }

    private void b() {
        this.f307b.add(new a());
    }

    public void a() {
        this.d = true;
    }

    public void a(h hVar) {
        if (this.d) {
            try {
                this.f306a.add(new b(true, hVar));
            } catch (e e) {
            }
        }
    }

    public void b(h hVar) {
        if (this.d) {
            try {
                this.f306a.add(new b(false, hVar));
            } catch (e e) {
            }
        }
    }

    public class b {

        /* renamed from: a, reason: collision with root package name */
        public final boolean f309a;

        /* renamed from: b, reason: collision with root package name */
        public final h f310b;

        public b(boolean z, h hVar) {
            this.f309a = z;
            this.f310b = new h(hVar.s());
        }
    }

    public class a {
        public a() {
        }
    }
}
