package android.support.v4.b;

import android.support.v4.d.c;
import java.io.FileDescriptor;
import java.io.PrintWriter;

/* loaded from: classes.dex */
public class a<D> {

    /* renamed from: a, reason: collision with root package name */
    int f46a;

    /* renamed from: b, reason: collision with root package name */
    InterfaceC0000a<D> f47b;
    boolean c;
    boolean d;
    boolean e;
    boolean f;
    boolean g;

    /* renamed from: android.support.v4.b.a$a, reason: collision with other inner class name */
    public interface InterfaceC0000a<D> {
    }

    public void a(int i, InterfaceC0000a<D> interfaceC0000a) {
        if (this.f47b != null) {
            throw new IllegalStateException("There is already a listener registered");
        }
        this.f47b = interfaceC0000a;
        this.f46a = i;
    }

    public void a(InterfaceC0000a<D> interfaceC0000a) {
        if (this.f47b == null) {
            throw new IllegalStateException("No listener register");
        }
        if (this.f47b != interfaceC0000a) {
            throw new IllegalArgumentException("Attempting to unregister the wrong listener");
        }
        this.f47b = null;
    }

    public final void a() {
        this.c = true;
        this.e = false;
        this.d = false;
        b();
    }

    protected void b() {
    }

    public void c() {
        this.c = false;
        d();
    }

    protected void d() {
    }

    public void e() {
        f();
        this.e = true;
        this.c = false;
        this.d = false;
        this.f = false;
        this.g = false;
    }

    protected void f() {
    }

    public String a(D d) {
        StringBuilder sb = new StringBuilder(64);
        c.a(d, sb);
        sb.append("}");
        return sb.toString();
    }

    public String toString() {
        StringBuilder sb = new StringBuilder(64);
        c.a(this, sb);
        sb.append(" id=");
        sb.append(this.f46a);
        sb.append("}");
        return sb.toString();
    }

    public void a(String str, FileDescriptor fileDescriptor, PrintWriter printWriter, String[] strArr) {
        printWriter.print(str);
        printWriter.print("mId=");
        printWriter.print(this.f46a);
        printWriter.print(" mListener=");
        printWriter.println(this.f47b);
        if (this.c || this.f || this.g) {
            printWriter.print(str);
            printWriter.print("mStarted=");
            printWriter.print(this.c);
            printWriter.print(" mContentChanged=");
            printWriter.print(this.f);
            printWriter.print(" mProcessingChange=");
            printWriter.println(this.g);
        }
        if (this.d || this.e) {
            printWriter.print(str);
            printWriter.print("mAbandoned=");
            printWriter.print(this.d);
            printWriter.print(" mReset=");
            printWriter.println(this.e);
        }
    }
}
