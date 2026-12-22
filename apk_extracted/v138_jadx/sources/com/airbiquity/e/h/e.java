package com.airbiquity.e.h;

/* loaded from: classes.dex */
public class e implements com.airbiquity.e.b.b {

    /* renamed from: b, reason: collision with root package name */
    protected int f328b;

    /* renamed from: a, reason: collision with root package name */
    protected byte[] f327a = {0, 0, 0, 0};
    protected int c = 0;
    protected boolean d = false;
    protected boolean e = false;

    @Override // com.airbiquity.e.b.b
    public boolean a(com.airbiquity.e.b.b bVar) {
        boolean z;
        if (bVar != null && (bVar instanceof e)) {
            e eVar = (e) bVar;
            if (this.c == eVar.c) {
                if (!this.d && !eVar.d) {
                    z = true;
                } else if (this.d && eVar.d) {
                    int i = 0;
                    while (true) {
                        if (i >= 4) {
                            z = true;
                            break;
                        }
                        if (eVar.f327a[i] != this.f327a[i]) {
                            z = false;
                            break;
                        }
                        i++;
                    }
                } else {
                    z = false;
                }
                if (z) {
                    if (!this.e && !eVar.e) {
                        return true;
                    }
                    if (this.e && eVar.e && this.f328b == eVar.f328b) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    public boolean b(com.airbiquity.e.b.b bVar) {
        boolean z;
        if (bVar == null || !(bVar instanceof e)) {
            return false;
        }
        e eVar = (e) bVar;
        if (this.c != eVar.c && eVar.c != 0) {
            return false;
        }
        if (!eVar.d) {
            z = true;
        } else if (this.d) {
            int i = 0;
            while (true) {
                if (i >= 4) {
                    z = true;
                    break;
                }
                if (eVar.f327a[i] != this.f327a[i]) {
                    z = false;
                    break;
                }
                i++;
            }
        } else {
            z = false;
        }
        if (!z) {
            return false;
        }
        if (eVar.e) {
            return this.e && eVar.e && this.f328b == eVar.f328b;
        }
        return true;
    }

    public boolean a(byte[] bArr) {
        if (bArr == null || bArr.length != 4) {
            return false;
        }
        if (this.d) {
            for (int i = 0; i < 4; i++) {
                if (this.f327a[i] != bArr[i]) {
                    return false;
                }
            }
        }
        return true;
    }

    public boolean a(int i, byte b2) {
        if (this.e && this.f328b != i) {
            return false;
        }
        if (this.c != 1 || b2 == 1) {
            return this.c != 2 || b2 == 2;
        }
        return false;
    }

    public void a(boolean z) {
        this.e = z;
    }

    public void b(boolean z) {
        this.d = z;
    }

    public void a(int i) {
        this.c = i;
    }

    public int a() {
        return this.c;
    }

    public int b() {
        return this.f328b;
    }

    public void a(e eVar) {
        this.f328b = eVar.f328b;
        this.c = eVar.c;
        System.arraycopy(eVar.f327a, 0, this.f327a, 0, 4);
        this.d = eVar.d;
        this.e = eVar.e;
    }

    public void b(int i) {
        this.f328b = i;
    }

    public void b(byte[] bArr) {
        for (int i = 0; i < 4; i++) {
            this.f327a[i] = bArr[i];
        }
    }

    public String toString() {
        return com.airbiquity.e.i.a.a(this.f327a) + ":" + this.f328b + " " + this.c;
    }

    public boolean equals(Object obj) {
        boolean z = this == obj;
        if (!z && (obj instanceof e)) {
            e eVar = (e) obj;
            z = this.d == eVar.d && this.c == eVar.c && this.e == eVar.e && (!this.e || this.f328b == eVar.f328b);
            if (z && this.d && this.f327a.length == eVar.f327a.length) {
                for (int i = 0; z && i < this.f327a.length; i++) {
                    z = this.f327a[i] == eVar.f327a[i];
                }
            }
        }
        return z;
    }
}
