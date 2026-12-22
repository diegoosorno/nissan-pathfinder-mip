package com.andr.volley;

/* loaded from: classes.dex */
public class d implements p {

    /* renamed from: a, reason: collision with root package name */
    private int f373a;

    /* renamed from: b, reason: collision with root package name */
    private int f374b;
    private final int c;
    private final float d;

    public d() {
        this(2500, 1, 1.0f);
    }

    public d(int i, int i2, float f) {
        this.f373a = i;
        this.c = i2;
        this.d = f;
    }

    @Override // com.andr.volley.p
    public int a() {
        return this.f373a;
    }

    @Override // com.andr.volley.p
    public int b() {
        return this.f374b;
    }

    @Override // com.andr.volley.p
    public void a(s sVar) {
        this.f374b++;
        this.f373a = (int) (this.f373a + (this.f373a * this.d));
        if (!c()) {
            throw sVar;
        }
    }

    protected boolean c() {
        return this.f374b <= this.c;
    }
}
