package com.a.a.c.a;

/* loaded from: classes.dex */
public class k {

    /* renamed from: a, reason: collision with root package name */
    public static final k[] f155a = {new k(false, 3, 5, 8, 8, 1), new k(false, 5, 7, 10, 10, 1), new k(true, 5, 7, 16, 6, 1), new k(false, 8, 10, 12, 12, 1), new k(true, 10, 11, 14, 6, 2), new k(false, 12, 12, 14, 14, 1), new k(true, 16, 14, 24, 10, 1), new k(false, 18, 14, 16, 16, 1), new k(false, 22, 18, 18, 18, 1), new k(true, 22, 18, 16, 10, 2), new k(false, 30, 20, 20, 20, 1), new k(true, 32, 24, 16, 14, 2), new k(false, 36, 24, 22, 22, 1), new k(false, 44, 28, 24, 24, 1), new k(true, 49, 28, 22, 14, 2), new k(false, 62, 36, 14, 14, 4), new k(false, 86, 42, 16, 16, 4), new k(false, 114, 48, 18, 18, 4), new k(false, 144, 56, 20, 20, 4), new k(false, 174, 68, 22, 22, 4), new k(false, 204, 84, 24, 24, 4, 102, 42), new k(false, 280, 112, 14, 14, 16, 140, 56), new k(false, 368, 144, 16, 16, 16, 92, 36), new k(false, 456, 192, 18, 18, 16, 114, 48), new k(false, 576, 224, 20, 20, 16, 144, 56), new k(false, 696, 272, 22, 22, 16, 174, 68), new k(false, 816, 336, 24, 24, 16, 136, 56), new k(false, 1050, 408, 18, 18, 36, 175, 68), new k(false, 1304, 496, 20, 20, 36, 163, 62), new d()};
    private static k[] h = f155a;

    /* renamed from: b, reason: collision with root package name */
    final int f156b;
    final int c;
    public final int d;
    public final int e;
    int f;
    int g;
    private final boolean i;
    private final int j;

    public k(boolean z, int i, int i2, int i3, int i4, int i5) {
        this(z, i, i2, i3, i4, i5, i, i2);
    }

    private k(boolean z, int i, int i2, int i3, int i4, int i5, int i6, int i7) {
        this.i = z;
        this.f156b = i;
        this.c = i2;
        this.d = i3;
        this.e = i4;
        this.j = i5;
        this.f = i6;
        this.g = i7;
    }

    public static k a(int i, l lVar, com.a.a.b bVar, com.a.a.b bVar2, boolean z) {
        for (k kVar : h) {
            if ((lVar != l.FORCE_SQUARE || !kVar.i) && ((lVar != l.FORCE_RECTANGLE || kVar.i) && ((bVar == null || (kVar.f() >= bVar.a() && kVar.g() >= bVar.b())) && ((bVar2 == null || (kVar.f() <= bVar2.a() && kVar.g() <= bVar2.b())) && i <= kVar.f156b)))) {
                return kVar;
            }
        }
        if (z) {
            throw new IllegalArgumentException("Can't find a symbol arrangement that matches the message. Data codewords: " + i);
        }
        return null;
    }

    final int b() {
        switch (this.j) {
            case 1:
                return 1;
            case 2:
            case 4:
                return 2;
            case 16:
                return 4;
            case 36:
                return 6;
            default:
                throw new IllegalStateException("Cannot handle this number of data regions");
        }
    }

    final int c() {
        switch (this.j) {
            case 1:
            case 2:
                return 1;
            case 4:
                return 2;
            case 16:
                return 4;
            case 36:
                return 6;
            default:
                throw new IllegalStateException("Cannot handle this number of data regions");
        }
    }

    public final int d() {
        return b() * this.d;
    }

    public final int e() {
        return c() * this.e;
    }

    public final int f() {
        return d() + (b() * 2);
    }

    public final int g() {
        return e() + (c() * 2);
    }

    public int a() {
        return this.f156b / this.f;
    }

    public int a(int i) {
        return this.f;
    }

    public final int b(int i) {
        return this.g;
    }

    public final String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append(this.i ? "Rectangular Symbol:" : "Square Symbol:");
        sb.append(" data region ").append(this.d).append('x').append(this.e);
        sb.append(", symbol size ").append(f()).append('x').append(g());
        sb.append(", symbol data size ").append(d()).append('x').append(e());
        sb.append(", codewords ").append(this.f156b).append('+').append(this.c);
        return sb.toString();
    }
}
