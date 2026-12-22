package com.andr.volley;

import android.content.Intent;

/* loaded from: classes.dex */
public class a extends s {

    /* renamed from: b, reason: collision with root package name */
    private Intent f366b;

    public a() {
    }

    public a(i iVar) {
        super(iVar);
    }

    @Override // java.lang.Throwable
    public String getMessage() {
        return this.f366b != null ? "User needs to (re)enter credentials." : super.getMessage();
    }
}
