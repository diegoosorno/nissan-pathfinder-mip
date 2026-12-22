package com.airbiquity.e.b;

/* loaded from: classes.dex */
public abstract class f implements c, h {

    /* renamed from: a, reason: collision with root package name */
    protected d[] f277a = new d[40];

    /* renamed from: b, reason: collision with root package name */
    protected g f278b;

    @Override // com.airbiquity.e.b.c
    public void a(d dVar) {
        synchronized (this) {
            int i = 40;
            for (int i2 = 0; i2 < 40; i2++) {
                if (this.f277a[i2] != dVar) {
                    if (this.f277a[i2] == null && i2 < i) {
                        i = i2;
                    }
                } else {
                    return;
                }
            }
            if (i < 40) {
                this.f277a[i] = dVar;
            }
        }
    }

    @Override // com.airbiquity.e.b.c
    public void b(d dVar) {
        synchronized (this) {
            for (int i = 0; i < 40; i++) {
                if (this.f277a[i] == dVar) {
                    this.f277a[i] = null;
                }
            }
        }
    }

    public void a(g gVar) {
        synchronized (this) {
            if (this.f278b != null) {
                this.f278b.removeListener(this);
            }
            this.f278b = gVar;
            if (gVar != null) {
                gVar.addListener(this);
            }
        }
    }

    protected void a(g gVar, b bVar, b bVar2) {
        d[] dVarArr = new d[40];
        synchronized (this) {
            System.arraycopy(this.f277a, 0, dVarArr, 0, 40);
        }
        for (int i = 0; i < 40; i++) {
            if (dVarArr[i] != null) {
                dVarArr[i].a(gVar, bVar, bVar2);
            }
        }
    }

    protected void a(b bVar, b bVar2, byte[] bArr) {
        d[] dVarArr = new d[40];
        synchronized (this) {
            System.arraycopy(this.f277a, 0, dVarArr, 0, 40);
        }
        for (int i = 0; i < 40; i++) {
            if (dVarArr[i] != null) {
                dVarArr[i].a(bVar, bVar2, bArr);
            }
        }
    }
}
