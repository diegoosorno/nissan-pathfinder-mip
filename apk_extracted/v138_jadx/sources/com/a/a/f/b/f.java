package com.a.a.f.b;

/* loaded from: classes.dex */
public final class f {

    /* renamed from: a, reason: collision with root package name */
    private com.a.a.f.a.b f206a;

    /* renamed from: b, reason: collision with root package name */
    private com.a.a.f.a.a f207b;
    private com.a.a.f.a.c c;
    private int d = -1;
    private b e;

    public b a() {
        return this.e;
    }

    public String toString() {
        StringBuilder sb = new StringBuilder(200);
        sb.append("<<\n");
        sb.append(" mode: ");
        sb.append(this.f206a);
        sb.append("\n ecLevel: ");
        sb.append(this.f207b);
        sb.append("\n version: ");
        sb.append(this.c);
        sb.append("\n maskPattern: ");
        sb.append(this.d);
        if (this.e == null) {
            sb.append("\n matrix: null\n");
        } else {
            sb.append("\n matrix:\n");
            sb.append(this.e.toString());
        }
        sb.append(">>\n");
        return sb.toString();
    }

    public void a(com.a.a.f.a.b bVar) {
        this.f206a = bVar;
    }

    public void a(com.a.a.f.a.a aVar) {
        this.f207b = aVar;
    }

    public void a(com.a.a.f.a.c cVar) {
        this.c = cVar;
    }

    public void a(int i) {
        this.d = i;
    }

    public void a(b bVar) {
        this.e = bVar;
    }

    public static boolean b(int i) {
        return i >= 0 && i < 8;
    }
}
