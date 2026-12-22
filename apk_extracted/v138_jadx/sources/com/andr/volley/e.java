package com.andr.volley;

import android.os.Handler;
import java.util.concurrent.Executor;

/* loaded from: classes.dex */
public class e implements o {

    /* renamed from: a, reason: collision with root package name */
    private final Executor f375a;

    public e(final Handler handler) {
        this.f375a = new Executor() { // from class: com.andr.volley.e.1
            @Override // java.util.concurrent.Executor
            public void execute(Runnable runnable) {
                handler.post(runnable);
            }
        };
    }

    @Override // com.andr.volley.o
    public void a(l<?> lVar, n<?> nVar) {
        a(lVar, nVar, null);
    }

    @Override // com.andr.volley.o
    public void a(l<?> lVar, n<?> nVar, Runnable runnable) {
        lVar.u();
        lVar.a("post-response");
        this.f375a.execute(new a(lVar, nVar, runnable));
    }

    @Override // com.andr.volley.o
    public void a(l<?> lVar, s sVar) {
        lVar.a("post-error");
        this.f375a.execute(new a(lVar, n.a(sVar), null));
    }

    private class a implements Runnable {

        /* renamed from: b, reason: collision with root package name */
        private final l f379b;
        private final n c;
        private final Runnable d;

        public a(l lVar, n nVar, Runnable runnable) {
            this.f379b = lVar;
            this.c = nVar;
            this.d = runnable;
        }

        @Override // java.lang.Runnable
        public void run() {
            if (this.f379b.g()) {
                this.f379b.b("canceled-at-delivery");
                return;
            }
            if (this.c.a()) {
                this.f379b.a((l) this.c.f392a);
            } else {
                this.f379b.b(this.c.c);
            }
            if (this.c.d) {
                this.f379b.a("intermediate-response");
            } else {
                this.f379b.b("done");
            }
            if (this.d != null) {
                this.d.run();
            }
        }
    }
}
