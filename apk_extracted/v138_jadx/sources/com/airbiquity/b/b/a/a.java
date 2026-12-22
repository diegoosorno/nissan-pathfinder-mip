package com.airbiquity.b.b.a;

import a.f;
import android.util.Log;
import com.airbiquity.b.c.c;
import com.airbiquity.e.b.g;
import com.airbiquity.e.b.h;
import com.airbiquity.e.c.a.d;
import com.airbiquity.e.c.a.k;
import com.airbiquity.e.e.b;
import com.airbiquity.e.h.e;
import com.airbiquity.hap.A;
import com.airbiquity.hap.P;
import java.io.File;

/* loaded from: classes.dex */
public class a extends com.airbiquity.e.b.a implements h {
    private static final com.airbiquity.e.e.a i = new com.airbiquity.e.e.a(16);
    private static final b j = new b(i, "TCPIPPackets");

    /* renamed from: a, reason: collision with root package name */
    private g f235a;
    private a.a.a c;
    private f d;
    private com.airbiquity.e.f.a e;
    private com.airbiquity.e.h.g f;

    /* renamed from: b, reason: collision with root package name */
    private boolean f236b = false;
    private int h = 0;
    private byte[] g = new byte[16384];

    public void a(g gVar) {
        if (this.f235a != null) {
            this.f235a.removeListener(this);
        }
        this.f235a = gVar;
        if (gVar != null) {
            gVar.addListener(this);
        }
    }

    @Override // com.airbiquity.e.b.h
    public void onConnectionClosed() {
        synchronized (this) {
            if (this.f235a != null) {
                this.f235a.removeListener(this);
                this.f235a = null;
                this.f236b = false;
                d();
                b();
            }
        }
    }

    private int e() {
        if (this.f235a == null) {
            return -1;
        }
        synchronized (this.f235a) {
            this.h = this.f235a.readData(this.g, this.g.length);
        }
        for (int i2 = 0; i2 < this.h - 4; i2++) {
            if ((com.airbiquity.e.i.a.a(this.g, i2, 4) ^ 1212248077) == 0) {
                return 0;
            }
        }
        for (int i3 = 0; i3 < this.h; i3++) {
            if ((com.airbiquity.e.i.a.a(this.g, i3, 1) ^ 192) == 0) {
                return 1;
            }
        }
        return -1;
    }

    @Override // com.airbiquity.e.b.h
    public void onDataReceived() {
        if (this.f236b) {
            c();
        }
        switch (e()) {
            case 0:
                f();
                break;
            case 1:
                g();
                break;
            default:
                Log.d("DetectorLayer", "Unknown Protocol Detected");
                this.h = 0;
                break;
        }
    }

    private void f() {
        Log.d("DetectorLayer", "MSP detected...");
        c cVar = new c();
        cVar.a(this);
        A.a().panAppManager.setLowerLayer(cVar);
        this.f236b = true;
        P.setB(P.KEY_DA_PROFILE_SYNC, false);
        String absolutePath = new File(A.a().getFilesDir(), "www/aq/index.html").getAbsolutePath();
        A.a().isPanHuJustConnected = true;
        Log.i("DetectorLayer", absolutePath);
        A.a().panAppManager.loadUrlOnUiThread("file://" + absolutePath);
        c();
    }

    /* JADX WARN: Type inference failed for: r0v14, types: [com.airbiquity.b.b.a.a$1] */
    private void g() {
        try {
            Log.d("DetectorLayer", "SLIP detected...");
            this.e = new com.airbiquity.e.f.a();
            this.e.a(this);
            this.f = new com.airbiquity.e.h.g();
            this.f.a(this.e);
            if (this.d == null) {
                this.c = new a.a.b();
                this.d = new f(this.c);
                new Thread() { // from class: com.airbiquity.b.b.a.a.1
                    @Override // java.lang.Thread, java.lang.Runnable
                    public void run() {
                        Log.d("DetectorLayer", "Socks started on port : 1080");
                        a.this.d.a(1080);
                    }
                }.start();
            }
            new com.airbiquity.e.g.b().a(this.f);
            e eVar = new e();
            eVar.b(true);
            eVar.b(new byte[]{-64, -88, 0, 3});
            eVar.a(true);
            eVar.b(8080);
            eVar.a(1);
            k kVar = new k(eVar, this.f);
            kVar.a(new d());
            kVar.a(new com.airbiquity.e.c.a.b());
            kVar.a(new com.airbiquity.e.c.a.c());
            kVar.a(new com.airbiquity.e.c.a.e());
            kVar.a(new com.airbiquity.e.c.a.a());
            kVar.a(new com.airbiquity.e.c.a.h());
            kVar.a(new com.airbiquity.e.c.a.g());
            eVar.b(8090);
            new k(eVar, this.f).a(new com.airbiquity.e.c.a.f());
            this.e.a();
            this.f236b = true;
        } catch (com.airbiquity.e.b.e e) {
            Log.e("DetectorLayer", " ", e);
        }
    }

    @Override // com.airbiquity.e.b.g
    public int readData(byte[] bArr, int i2) {
        int readData;
        if (this.f235a == null) {
            return 0;
        }
        if (this.h > 0) {
            if (i2 < this.h) {
                this.h = 0;
                Log.e("DetectorLayer", "Buffer is too small:" + i2 + "<" + this.h);
                return 0;
            }
            System.arraycopy(this.g, 0, bArr, 0, this.h);
            int i3 = this.h;
            this.h = 0;
            return i3;
        }
        synchronized (this.f235a) {
            this.h = this.f235a.readData(this.g, this.g.length);
            readData = this.h > 0 ? readData(bArr, i2) : 0;
        }
        return readData;
    }

    @Override // com.airbiquity.e.b.g
    public void writeData(byte[] bArr, int i2) {
        if (this.f235a != null) {
            synchronized (this.f235a) {
                this.f235a.writeData(bArr, i2);
            }
        }
    }

    @Override // com.airbiquity.e.b.g
    public void close() {
        onConnectionClosed();
    }

    public void a() {
        if (this.d != null) {
            this.d.a();
        }
        close();
    }
}
