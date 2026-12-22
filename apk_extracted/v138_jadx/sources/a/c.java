package a;

import java.io.IOException;
import java.io.InputStream;
import java.io.InterruptedIOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.Socket;

/* loaded from: classes.dex */
public abstract class c {
    protected static c j = null;

    /* renamed from: b, reason: collision with root package name */
    protected InetAddress f3b;
    protected int d;
    protected InputStream f;
    protected OutputStream g;
    protected int h;
    protected c i;

    /* renamed from: a, reason: collision with root package name */
    protected d f2a = new d();
    protected String c = null;
    protected Socket e = null;

    protected abstract e a(int i, String str, int i2);

    protected abstract e a(int i, InetAddress inetAddress, int i2);

    protected abstract e a(InputStream inputStream);

    protected abstract c b();

    c(c cVar, InetAddress inetAddress, int i) {
        this.f3b = null;
        this.i = null;
        this.i = cVar;
        this.f3b = inetAddress;
        this.d = i;
    }

    public boolean a(String str) {
        return this.f2a.a(str);
    }

    public boolean a(InetAddress inetAddress) {
        return this.f2a.a(inetAddress);
    }

    public String toString() {
        return "" + this.f3b.getHostName() + ":" + this.d + "\tVersion " + this.h;
    }

    protected void a() {
        try {
            if (this.i == null) {
                this.e = new Socket(this.f3b, this.d);
            } else if (this.f3b != null) {
                this.e = new m(this.i, this.f3b, this.d);
            } else {
                this.e = new m(this.i, this.c, this.d);
            }
            this.f = this.e.getInputStream();
            this.g = this.e.getOutputStream();
        } catch (k e) {
            throw e;
        } catch (IOException e2) {
            throw new k(196608, "" + e2);
        }
    }

    protected e a(InetAddress inetAddress, int i) {
        try {
            a();
            return a(a(1, inetAddress, i));
        } catch (k e) {
            d();
            throw e;
        }
    }

    protected e a(String str, int i) {
        try {
            a();
            return a(a(1, str, i));
        } catch (k e) {
            d();
            throw e;
        }
    }

    protected e b(InetAddress inetAddress, int i) {
        try {
            a();
            return a(a(2, inetAddress, i));
        } catch (k e) {
            d();
            throw e;
        }
    }

    protected e c() {
        try {
            return a(this.f);
        } catch (InterruptedIOException e) {
            throw e;
        } catch (IOException e2) {
            d();
            throw new k(196608, "While Trying accept:" + e2);
        }
    }

    protected e c(InetAddress inetAddress, int i) {
        try {
            a();
            e a2 = a(3, inetAddress, i);
            if (a2 != null) {
                return a(a2);
            }
            d();
            throw new k(524288, "This version of proxy does not support UDP associate, use version 5");
        } catch (k e) {
            d();
            throw e;
        }
    }

    protected void d() {
        try {
            if (this.e != null) {
                this.e.close();
            }
            this.e = null;
        } catch (IOException e) {
        }
    }

    protected e a(e eVar) {
        try {
            eVar.a(this.g);
            return a(this.f);
        } catch (k e) {
            throw e;
        } catch (IOException e2) {
            throw new k(196608, "" + e2);
        }
    }
}
