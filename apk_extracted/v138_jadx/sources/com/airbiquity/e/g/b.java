package com.airbiquity.e.g;

import android.util.Log;
import com.airbiquity.e.b.c;
import com.airbiquity.e.b.d;
import com.airbiquity.e.b.g;
import com.airbiquity.e.h.e;

/* loaded from: classes.dex */
public class b implements d {

    /* renamed from: a, reason: collision with root package name */
    private c f318a;

    public void a(c cVar) {
        if (this.f318a != null) {
            this.f318a.b(this);
        }
        this.f318a = cVar;
        if (this.f318a != null) {
            this.f318a.a(this);
        }
    }

    @Override // com.airbiquity.e.b.d
    public void a(com.airbiquity.e.b.b bVar, com.airbiquity.e.b.b bVar2, byte[] bArr) {
        if (this.f318a != null && (bVar2 instanceof e) && (bVar instanceof e)) {
            e eVar = (e) bVar;
            e eVar2 = (e) bVar2;
            if (eVar.a() == 1 && eVar2.a() == 1 && eVar2.b() == 1080) {
                try {
                    g a2 = this.f318a.a(eVar, eVar2);
                    a aVar = new a();
                    aVar.a();
                    aVar.a(a2);
                } catch (com.airbiquity.e.b.e e) {
                    Log.e("SocksProxyPortListener", "", e);
                }
            }
        }
    }

    @Override // com.airbiquity.e.b.d
    public void a(g gVar, com.airbiquity.e.b.b bVar, com.airbiquity.e.b.b bVar2) {
    }
}
