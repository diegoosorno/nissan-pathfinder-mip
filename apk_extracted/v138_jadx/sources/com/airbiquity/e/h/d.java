package com.airbiquity.e.h;

import java.util.Date;

/* loaded from: classes.dex */
public class d {

    /* renamed from: a, reason: collision with root package name */
    protected final h f325a;

    /* renamed from: b, reason: collision with root package name */
    protected final int f326b;
    protected final int c;
    protected long d;
    protected int e = 0;

    public d(h hVar, int i) {
        this.f325a = hVar;
        this.f326b = hVar.h();
        this.c = this.f326b + hVar.o();
        this.d = new Date().getTime() + i;
    }
}
