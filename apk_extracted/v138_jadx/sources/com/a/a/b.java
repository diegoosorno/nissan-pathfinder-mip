package com.a.a;

/* loaded from: classes.dex */
public final class b {

    /* renamed from: a, reason: collision with root package name */
    private final int f133a;

    /* renamed from: b, reason: collision with root package name */
    private final int f134b;

    public int a() {
        return this.f133a;
    }

    public int b() {
        return this.f134b;
    }

    public boolean equals(Object obj) {
        if (!(obj instanceof b)) {
            return false;
        }
        b bVar = (b) obj;
        return this.f133a == bVar.f133a && this.f134b == bVar.f134b;
    }

    public int hashCode() {
        return (this.f133a * 32713) + this.f134b;
    }

    public String toString() {
        return this.f133a + "x" + this.f134b;
    }
}
