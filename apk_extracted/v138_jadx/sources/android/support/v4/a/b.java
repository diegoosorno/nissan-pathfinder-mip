package android.support.v4.a;

import android.util.Log;
import com.airbiquity.hap.P;
import java.io.FileDescriptor;
import java.io.PrintWriter;
import java.util.ArrayList;

/* loaded from: classes.dex */
final class b extends l implements Runnable {

    /* renamed from: a, reason: collision with root package name */
    final h f20a;

    /* renamed from: b, reason: collision with root package name */
    a f21b;
    a c;
    int d;
    int e;
    int f;
    int g;
    int h;
    int i;
    int j;
    boolean k;
    String m;
    boolean n;
    int p;
    CharSequence q;
    int r;
    CharSequence s;
    boolean l = true;
    int o = -1;

    static final class a {

        /* renamed from: a, reason: collision with root package name */
        a f22a;

        /* renamed from: b, reason: collision with root package name */
        a f23b;
        int c;
        d d;
        int e;
        int f;
        int g;
        int h;
        ArrayList<d> i;

        a() {
        }
    }

    public String toString() {
        StringBuilder sb = new StringBuilder(128);
        sb.append("BackStackEntry{");
        sb.append(Integer.toHexString(System.identityHashCode(this)));
        if (this.o >= 0) {
            sb.append(" #");
            sb.append(this.o);
        }
        if (this.m != null) {
            sb.append(" ");
            sb.append(this.m);
        }
        sb.append("}");
        return sb.toString();
    }

    public void a(String str, FileDescriptor fileDescriptor, PrintWriter printWriter, String[] strArr) {
        a(str, printWriter, true);
    }

    public void a(String str, PrintWriter printWriter, boolean z) {
        String str2;
        if (z) {
            printWriter.print(str);
            printWriter.print("mName=");
            printWriter.print(this.m);
            printWriter.print(" mIndex=");
            printWriter.print(this.o);
            printWriter.print(" mCommitted=");
            printWriter.println(this.n);
            if (this.i != 0) {
                printWriter.print(str);
                printWriter.print("mTransition=#");
                printWriter.print(Integer.toHexString(this.i));
                printWriter.print(" mTransitionStyle=#");
                printWriter.println(Integer.toHexString(this.j));
            }
            if (this.e != 0 || this.f != 0) {
                printWriter.print(str);
                printWriter.print("mEnterAnim=#");
                printWriter.print(Integer.toHexString(this.e));
                printWriter.print(" mExitAnim=#");
                printWriter.println(Integer.toHexString(this.f));
            }
            if (this.g != 0 || this.h != 0) {
                printWriter.print(str);
                printWriter.print("mPopEnterAnim=#");
                printWriter.print(Integer.toHexString(this.g));
                printWriter.print(" mPopExitAnim=#");
                printWriter.println(Integer.toHexString(this.h));
            }
            if (this.p != 0 || this.q != null) {
                printWriter.print(str);
                printWriter.print("mBreadCrumbTitleRes=#");
                printWriter.print(Integer.toHexString(this.p));
                printWriter.print(" mBreadCrumbTitleText=");
                printWriter.println(this.q);
            }
            if (this.r != 0 || this.s != null) {
                printWriter.print(str);
                printWriter.print("mBreadCrumbShortTitleRes=#");
                printWriter.print(Integer.toHexString(this.r));
                printWriter.print(" mBreadCrumbShortTitleText=");
                printWriter.println(this.s);
            }
        }
        if (this.f21b != null) {
            printWriter.print(str);
            printWriter.println("Operations:");
            String str3 = str + "    ";
            int i = 0;
            a aVar = this.f21b;
            while (aVar != null) {
                switch (aVar.c) {
                    case 0:
                        str2 = "NULL";
                        break;
                    case 1:
                        str2 = "ADD";
                        break;
                    case 2:
                        str2 = "REPLACE";
                        break;
                    case 3:
                        str2 = "REMOVE";
                        break;
                    case 4:
                        str2 = "HIDE";
                        break;
                    case 5:
                        str2 = "SHOW";
                        break;
                    case P.PREF_FILE_MIP_VERSION /* 6 */:
                        str2 = "DETACH";
                        break;
                    case 7:
                        str2 = "ATTACH";
                        break;
                    default:
                        str2 = "cmd=" + aVar.c;
                        break;
                }
                printWriter.print(str);
                printWriter.print("  Op #");
                printWriter.print(i);
                printWriter.print(": ");
                printWriter.print(str2);
                printWriter.print(" ");
                printWriter.println(aVar.d);
                if (z) {
                    if (aVar.e != 0 || aVar.f != 0) {
                        printWriter.print(str);
                        printWriter.print("enterAnim=#");
                        printWriter.print(Integer.toHexString(aVar.e));
                        printWriter.print(" exitAnim=#");
                        printWriter.println(Integer.toHexString(aVar.f));
                    }
                    if (aVar.g != 0 || aVar.h != 0) {
                        printWriter.print(str);
                        printWriter.print("popEnterAnim=#");
                        printWriter.print(Integer.toHexString(aVar.g));
                        printWriter.print(" popExitAnim=#");
                        printWriter.println(Integer.toHexString(aVar.h));
                    }
                }
                if (aVar.i != null && aVar.i.size() > 0) {
                    for (int i2 = 0; i2 < aVar.i.size(); i2++) {
                        printWriter.print(str3);
                        if (aVar.i.size() == 1) {
                            printWriter.print("Removed: ");
                        } else {
                            if (i2 == 0) {
                                printWriter.println("Removed:");
                            }
                            printWriter.print(str3);
                            printWriter.print("  #");
                            printWriter.print(i2);
                            printWriter.print(": ");
                        }
                        printWriter.println(aVar.i.get(i2));
                    }
                }
                aVar = aVar.f22a;
                i++;
            }
        }
    }

    public b(h hVar) {
        this.f20a = hVar;
    }

    void a(a aVar) {
        if (this.f21b == null) {
            this.c = aVar;
            this.f21b = aVar;
        } else {
            aVar.f23b = this.c;
            this.c.f22a = aVar;
            this.c = aVar;
        }
        aVar.e = this.e;
        aVar.f = this.f;
        aVar.g = this.g;
        aVar.h = this.h;
        this.d++;
    }

    @Override // android.support.v4.a.l
    public l a(int i, d dVar, String str) {
        a(i, dVar, str, 1);
        return this;
    }

    private void a(int i, d dVar, String str, int i2) {
        dVar.mFragmentManager = this.f20a;
        if (str != null) {
            if (dVar.mTag != null && !str.equals(dVar.mTag)) {
                throw new IllegalStateException("Can't change tag of fragment " + dVar + ": was " + dVar.mTag + " now " + str);
            }
            dVar.mTag = str;
        }
        if (i != 0) {
            if (dVar.mFragmentId != 0 && dVar.mFragmentId != i) {
                throw new IllegalStateException("Can't change container ID of fragment " + dVar + ": was " + dVar.mFragmentId + " now " + i);
            }
            dVar.mFragmentId = i;
            dVar.mContainerId = i;
        }
        a aVar = new a();
        aVar.c = i2;
        aVar.d = dVar;
        a(aVar);
    }

    @Override // android.support.v4.a.l
    public l a(d dVar) {
        a aVar = new a();
        aVar.c = 6;
        aVar.d = dVar;
        a(aVar);
        return this;
    }

    @Override // android.support.v4.a.l
    public l b(d dVar) {
        a aVar = new a();
        aVar.c = 7;
        aVar.d = dVar;
        a(aVar);
        return this;
    }

    void a(int i) {
        if (this.k) {
            if (h.f33a) {
                Log.v("FragmentManager", "Bump nesting in " + this + " by " + i);
            }
            for (a aVar = this.f21b; aVar != null; aVar = aVar.f22a) {
                if (aVar.d != null) {
                    aVar.d.mBackStackNesting += i;
                    if (h.f33a) {
                        Log.v("FragmentManager", "Bump nesting of " + aVar.d + " to " + aVar.d.mBackStackNesting);
                    }
                }
                if (aVar.i != null) {
                    for (int size = aVar.i.size() - 1; size >= 0; size--) {
                        d dVar = aVar.i.get(size);
                        dVar.mBackStackNesting += i;
                        if (h.f33a) {
                            Log.v("FragmentManager", "Bump nesting of " + dVar + " to " + dVar.mBackStackNesting);
                        }
                    }
                }
            }
        }
    }

    @Override // android.support.v4.a.l
    public int a() {
        return a(true);
    }

    int a(boolean z) {
        if (this.n) {
            throw new IllegalStateException("commit already called");
        }
        if (h.f33a) {
            Log.v("FragmentManager", "Commit: " + this);
            a("  ", (FileDescriptor) null, new PrintWriter(new android.support.v4.d.d("FragmentManager")), (String[]) null);
        }
        this.n = true;
        if (this.k) {
            this.o = this.f20a.a(this);
        } else {
            this.o = -1;
        }
        this.f20a.a(this, z);
        return this.o;
    }

    @Override // java.lang.Runnable
    public void run() {
        d dVar;
        if (h.f33a) {
            Log.v("FragmentManager", "Run: " + this);
        }
        if (this.k && this.o < 0) {
            throw new IllegalStateException("addToBackStack() called after commit()");
        }
        a(1);
        for (a aVar = this.f21b; aVar != null; aVar = aVar.f22a) {
            switch (aVar.c) {
                case 1:
                    d dVar2 = aVar.d;
                    dVar2.mNextAnim = aVar.e;
                    this.f20a.a(dVar2, false);
                    break;
                case 2:
                    d dVar3 = aVar.d;
                    if (this.f20a.g != null) {
                        dVar = dVar3;
                        for (int i = 0; i < this.f20a.g.size(); i++) {
                            d dVar4 = this.f20a.g.get(i);
                            if (h.f33a) {
                                Log.v("FragmentManager", "OP_REPLACE: adding=" + dVar + " old=" + dVar4);
                            }
                            if (dVar == null || dVar4.mContainerId == dVar.mContainerId) {
                                if (dVar4 == dVar) {
                                    dVar = null;
                                    aVar.d = null;
                                } else {
                                    if (aVar.i == null) {
                                        aVar.i = new ArrayList<>();
                                    }
                                    aVar.i.add(dVar4);
                                    dVar4.mNextAnim = aVar.f;
                                    if (this.k) {
                                        dVar4.mBackStackNesting++;
                                        if (h.f33a) {
                                            Log.v("FragmentManager", "Bump nesting of " + dVar4 + " to " + dVar4.mBackStackNesting);
                                        }
                                    }
                                    this.f20a.a(dVar4, this.i, this.j);
                                }
                            }
                        }
                    } else {
                        dVar = dVar3;
                    }
                    if (dVar != null) {
                        dVar.mNextAnim = aVar.e;
                        this.f20a.a(dVar, false);
                        break;
                    } else {
                        break;
                    }
                case 3:
                    d dVar5 = aVar.d;
                    dVar5.mNextAnim = aVar.f;
                    this.f20a.a(dVar5, this.i, this.j);
                    break;
                case 4:
                    d dVar6 = aVar.d;
                    dVar6.mNextAnim = aVar.f;
                    this.f20a.b(dVar6, this.i, this.j);
                    break;
                case 5:
                    d dVar7 = aVar.d;
                    dVar7.mNextAnim = aVar.e;
                    this.f20a.c(dVar7, this.i, this.j);
                    break;
                case P.PREF_FILE_MIP_VERSION /* 6 */:
                    d dVar8 = aVar.d;
                    dVar8.mNextAnim = aVar.f;
                    this.f20a.d(dVar8, this.i, this.j);
                    break;
                case 7:
                    d dVar9 = aVar.d;
                    dVar9.mNextAnim = aVar.e;
                    this.f20a.e(dVar9, this.i, this.j);
                    break;
                default:
                    throw new IllegalArgumentException("Unknown cmd: " + aVar.c);
            }
        }
        this.f20a.a(this.f20a.n, this.i, this.j, true);
        if (this.k) {
            this.f20a.b(this);
        }
    }

    public void b(boolean z) {
        if (h.f33a) {
            Log.v("FragmentManager", "popFromBackStack: " + this);
            a("  ", (FileDescriptor) null, new PrintWriter(new android.support.v4.d.d("FragmentManager")), (String[]) null);
        }
        a(-1);
        for (a aVar = this.c; aVar != null; aVar = aVar.f23b) {
            switch (aVar.c) {
                case 1:
                    d dVar = aVar.d;
                    dVar.mNextAnim = aVar.h;
                    this.f20a.a(dVar, h.c(this.i), this.j);
                    break;
                case 2:
                    d dVar2 = aVar.d;
                    if (dVar2 != null) {
                        dVar2.mNextAnim = aVar.h;
                        this.f20a.a(dVar2, h.c(this.i), this.j);
                    }
                    if (aVar.i != null) {
                        for (int i = 0; i < aVar.i.size(); i++) {
                            d dVar3 = aVar.i.get(i);
                            dVar3.mNextAnim = aVar.g;
                            this.f20a.a(dVar3, false);
                        }
                        break;
                    } else {
                        break;
                    }
                case 3:
                    d dVar4 = aVar.d;
                    dVar4.mNextAnim = aVar.g;
                    this.f20a.a(dVar4, false);
                    break;
                case 4:
                    d dVar5 = aVar.d;
                    dVar5.mNextAnim = aVar.g;
                    this.f20a.c(dVar5, h.c(this.i), this.j);
                    break;
                case 5:
                    d dVar6 = aVar.d;
                    dVar6.mNextAnim = aVar.h;
                    this.f20a.b(dVar6, h.c(this.i), this.j);
                    break;
                case P.PREF_FILE_MIP_VERSION /* 6 */:
                    d dVar7 = aVar.d;
                    dVar7.mNextAnim = aVar.g;
                    this.f20a.e(dVar7, h.c(this.i), this.j);
                    break;
                case 7:
                    d dVar8 = aVar.d;
                    dVar8.mNextAnim = aVar.g;
                    this.f20a.d(dVar8, h.c(this.i), this.j);
                    break;
                default:
                    throw new IllegalArgumentException("Unknown cmd: " + aVar.c);
            }
        }
        if (z) {
            this.f20a.a(this.f20a.n, h.c(this.i), this.j, true);
        }
        if (this.o >= 0) {
            this.f20a.b(this.o);
            this.o = -1;
        }
    }

    public String b() {
        return this.m;
    }
}
