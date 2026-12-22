package android.support.v4.a;

import android.content.Context;
import android.content.res.Configuration;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Parcelable;
import android.support.v4.a.g;
import android.util.Log;
import android.util.SparseArray;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.animation.AccelerateInterpolator;
import android.view.animation.AlphaAnimation;
import android.view.animation.Animation;
import android.view.animation.AnimationSet;
import android.view.animation.AnimationUtils;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.Interpolator;
import android.view.animation.ScaleAnimation;
import com.airbiquity.hap.P;
import java.io.FileDescriptor;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Arrays;

/* loaded from: classes.dex */
final class h extends g {
    static final Interpolator A;
    static final Interpolator B;
    static final Interpolator C;

    /* renamed from: a, reason: collision with root package name */
    static boolean f33a = false;

    /* renamed from: b, reason: collision with root package name */
    static final boolean f34b;
    static final Interpolator z;
    ArrayList<Runnable> c;
    Runnable[] d;
    boolean e;
    ArrayList<d> f;
    ArrayList<d> g;
    ArrayList<Integer> h;
    ArrayList<b> i;
    ArrayList<d> j;
    ArrayList<b> k;
    ArrayList<Integer> l;
    ArrayList<g.a> m;
    e o;
    f p;
    d q;
    boolean r;
    boolean s;
    boolean t;
    String u;
    boolean v;
    int n = 0;
    Bundle w = null;
    SparseArray<Parcelable> x = null;
    Runnable y = new Runnable() { // from class: android.support.v4.a.h.1
        @Override // java.lang.Runnable
        public void run() {
            h.this.e();
        }
    };

    h() {
    }

    static {
        f34b = Build.VERSION.SDK_INT >= 11;
        z = new DecelerateInterpolator(2.5f);
        A = new DecelerateInterpolator(1.5f);
        B = new AccelerateInterpolator(2.5f);
        C = new AccelerateInterpolator(1.5f);
    }

    private void a(RuntimeException runtimeException) {
        Log.e("FragmentManager", runtimeException.getMessage());
        Log.e("FragmentManager", "Activity state:");
        PrintWriter printWriter = new PrintWriter(new android.support.v4.d.d("FragmentManager"));
        if (this.o != null) {
            try {
                this.o.dump("  ", null, printWriter, new String[0]);
                throw runtimeException;
            } catch (Exception e) {
                Log.e("FragmentManager", "Failed dumping state", e);
                throw runtimeException;
            }
        }
        try {
            a("  ", (FileDescriptor) null, printWriter, new String[0]);
            throw runtimeException;
        } catch (Exception e2) {
            Log.e("FragmentManager", "Failed dumping state", e2);
            throw runtimeException;
        }
    }

    @Override // android.support.v4.a.g
    public l a() {
        return new b(this);
    }

    @Override // android.support.v4.a.g
    public boolean b() {
        return e();
    }

    public boolean c() {
        t();
        b();
        return a(this.o.mHandler, (String) null, -1, 0);
    }

    public void a(Bundle bundle, String str, d dVar) {
        if (dVar.mIndex < 0) {
            a(new IllegalStateException("Fragment " + dVar + " is not currently in the FragmentManager"));
        }
        bundle.putInt(str, dVar.mIndex);
    }

    public d a(Bundle bundle, String str) {
        int i = bundle.getInt(str, -1);
        if (i == -1) {
            return null;
        }
        if (i >= this.f.size()) {
            a(new IllegalStateException("Fragement no longer exists for key " + str + ": index " + i));
        }
        d dVar = this.f.get(i);
        if (dVar == null) {
            a(new IllegalStateException("Fragement no longer exists for key " + str + ": index " + i));
            return dVar;
        }
        return dVar;
    }

    public String toString() {
        StringBuilder sb = new StringBuilder(128);
        sb.append("FragmentManager{");
        sb.append(Integer.toHexString(System.identityHashCode(this)));
        sb.append(" in ");
        if (this.q != null) {
            android.support.v4.d.c.a(this.q, sb);
        } else {
            android.support.v4.d.c.a(this.o, sb);
        }
        sb.append("}}");
        return sb.toString();
    }

    public void a(String str, FileDescriptor fileDescriptor, PrintWriter printWriter, String[] strArr) {
        int size;
        int size2;
        int size3;
        int size4;
        int size5;
        int size6;
        String str2 = str + "    ";
        if (this.f != null && (size6 = this.f.size()) > 0) {
            printWriter.print(str);
            printWriter.print("Active Fragments in ");
            printWriter.print(Integer.toHexString(System.identityHashCode(this)));
            printWriter.println(":");
            for (int i = 0; i < size6; i++) {
                d dVar = this.f.get(i);
                printWriter.print(str);
                printWriter.print("  #");
                printWriter.print(i);
                printWriter.print(": ");
                printWriter.println(dVar);
                if (dVar != null) {
                    dVar.dump(str2, fileDescriptor, printWriter, strArr);
                }
            }
        }
        if (this.g != null && (size5 = this.g.size()) > 0) {
            printWriter.print(str);
            printWriter.println("Added Fragments:");
            for (int i2 = 0; i2 < size5; i2++) {
                d dVar2 = this.g.get(i2);
                printWriter.print(str);
                printWriter.print("  #");
                printWriter.print(i2);
                printWriter.print(": ");
                printWriter.println(dVar2.toString());
            }
        }
        if (this.j != null && (size4 = this.j.size()) > 0) {
            printWriter.print(str);
            printWriter.println("Fragments Created Menus:");
            for (int i3 = 0; i3 < size4; i3++) {
                d dVar3 = this.j.get(i3);
                printWriter.print(str);
                printWriter.print("  #");
                printWriter.print(i3);
                printWriter.print(": ");
                printWriter.println(dVar3.toString());
            }
        }
        if (this.i != null && (size3 = this.i.size()) > 0) {
            printWriter.print(str);
            printWriter.println("Back Stack:");
            for (int i4 = 0; i4 < size3; i4++) {
                b bVar = this.i.get(i4);
                printWriter.print(str);
                printWriter.print("  #");
                printWriter.print(i4);
                printWriter.print(": ");
                printWriter.println(bVar.toString());
                bVar.a(str2, fileDescriptor, printWriter, strArr);
            }
        }
        synchronized (this) {
            if (this.k != null && (size2 = this.k.size()) > 0) {
                printWriter.print(str);
                printWriter.println("Back Stack Indices:");
                for (int i5 = 0; i5 < size2; i5++) {
                    Object obj = (b) this.k.get(i5);
                    printWriter.print(str);
                    printWriter.print("  #");
                    printWriter.print(i5);
                    printWriter.print(": ");
                    printWriter.println(obj);
                }
            }
            if (this.l != null && this.l.size() > 0) {
                printWriter.print(str);
                printWriter.print("mAvailBackStackIndices: ");
                printWriter.println(Arrays.toString(this.l.toArray()));
            }
        }
        if (this.c != null && (size = this.c.size()) > 0) {
            printWriter.print(str);
            printWriter.println("Pending Actions:");
            for (int i6 = 0; i6 < size; i6++) {
                Object obj2 = (Runnable) this.c.get(i6);
                printWriter.print(str);
                printWriter.print("  #");
                printWriter.print(i6);
                printWriter.print(": ");
                printWriter.println(obj2);
            }
        }
        printWriter.print(str);
        printWriter.println("FragmentManager misc state:");
        printWriter.print(str);
        printWriter.print("  mActivity=");
        printWriter.println(this.o);
        printWriter.print(str);
        printWriter.print("  mContainer=");
        printWriter.println(this.p);
        if (this.q != null) {
            printWriter.print(str);
            printWriter.print("  mParent=");
            printWriter.println(this.q);
        }
        printWriter.print(str);
        printWriter.print("  mCurState=");
        printWriter.print(this.n);
        printWriter.print(" mStateSaved=");
        printWriter.print(this.s);
        printWriter.print(" mDestroyed=");
        printWriter.println(this.t);
        if (this.r) {
            printWriter.print(str);
            printWriter.print("  mNeedMenuInvalidate=");
            printWriter.println(this.r);
        }
        if (this.u != null) {
            printWriter.print(str);
            printWriter.print("  mNoTransactionsBecause=");
            printWriter.println(this.u);
        }
        if (this.h != null && this.h.size() > 0) {
            printWriter.print(str);
            printWriter.print("  mAvailIndices: ");
            printWriter.println(Arrays.toString(this.h.toArray()));
        }
    }

    static Animation a(Context context, float f, float f2, float f3, float f4) {
        AnimationSet animationSet = new AnimationSet(false);
        ScaleAnimation scaleAnimation = new ScaleAnimation(f, f2, f, f2, 1, 0.5f, 1, 0.5f);
        scaleAnimation.setInterpolator(z);
        scaleAnimation.setDuration(220L);
        animationSet.addAnimation(scaleAnimation);
        AlphaAnimation alphaAnimation = new AlphaAnimation(f3, f4);
        alphaAnimation.setInterpolator(A);
        alphaAnimation.setDuration(220L);
        animationSet.addAnimation(alphaAnimation);
        return animationSet;
    }

    static Animation a(Context context, float f, float f2) {
        AlphaAnimation alphaAnimation = new AlphaAnimation(f, f2);
        alphaAnimation.setInterpolator(A);
        alphaAnimation.setDuration(220L);
        return alphaAnimation;
    }

    Animation a(d dVar, int i, boolean z2, int i2) {
        int b2;
        Animation loadAnimation;
        Animation onCreateAnimation = dVar.onCreateAnimation(i, z2, dVar.mNextAnim);
        if (onCreateAnimation == null) {
            if (dVar.mNextAnim == 0 || (loadAnimation = AnimationUtils.loadAnimation(this.o, dVar.mNextAnim)) == null) {
                if (i != 0 && (b2 = b(i, z2)) >= 0) {
                    switch (b2) {
                        case 1:
                            return a(this.o, 1.125f, 1.0f, 0.0f, 1.0f);
                        case 2:
                            return a(this.o, 1.0f, 0.975f, 1.0f, 0.0f);
                        case 3:
                            return a(this.o, 0.975f, 1.0f, 0.0f, 1.0f);
                        case 4:
                            return a(this.o, 1.0f, 1.075f, 1.0f, 0.0f);
                        case 5:
                            return a(this.o, 0.0f, 1.0f);
                        case P.PREF_FILE_MIP_VERSION /* 6 */:
                            return a(this.o, 1.0f, 0.0f);
                        default:
                            if (i2 == 0 && this.o.getWindow() != null) {
                                i2 = this.o.getWindow().getAttributes().windowAnimations;
                            }
                            return i2 == 0 ? null : null;
                    }
                }
                return null;
            }
            return loadAnimation;
        }
        return onCreateAnimation;
    }

    public void a(d dVar) {
        if (dVar.mDeferStart) {
            if (this.e) {
                this.v = true;
            } else {
                dVar.mDeferStart = false;
                a(dVar, this.n, 0, 0, false);
            }
        }
    }

    /* JADX WARN: Removed duplicated region for block: B:29:0x0045 A[FALL_THROUGH, PHI: r11
  0x0045: PHI (r11v6 int) = 
  (r11v4 int)
  (r11v4 int)
  (r11v4 int)
  (r11v4 int)
  (r11v4 int)
  (r11v4 int)
  (r11v5 int)
  (r11v4 int)
  (r11v7 int)
  (r11v7 int)
 binds: [B:109:0x0242, B:111:0x0246, B:112:0x024b, B:131:0x0383, B:135:0x038e, B:134:0x0389, B:120:0x0260, B:28:0x0042, B:103:0x0210, B:107:0x022e] A[DONT_GENERATE, DONT_INLINE]] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct add '--show-bad-code' argument
    */
    void a(final android.support.v4.a.d r10, int r11, int r12, int r13, boolean r14) {
        /*
            Method dump skipped, instructions count: 950
            To view this dump add '--comments-level debug' option
        */
        throw new UnsupportedOperationException("Method not decompiled: android.support.v4.a.h.a(android.support.v4.a.d, int, int, int, boolean):void");
    }

    void b(d dVar) {
        a(dVar, this.n, 0, 0, false);
    }

    void a(int i, boolean z2) {
        a(i, 0, 0, z2);
    }

    void a(int i, int i2, int i3, boolean z2) {
        if (this.o == null && i != 0) {
            throw new IllegalStateException("No activity");
        }
        if (z2 || this.n != i) {
            this.n = i;
            if (this.f != null) {
                int i4 = 0;
                boolean z3 = false;
                while (i4 < this.f.size()) {
                    d dVar = this.f.get(i4);
                    if (dVar != null) {
                        a(dVar, i, i2, i3, false);
                        if (dVar.mLoaderManager != null) {
                            z3 |= dVar.mLoaderManager.a();
                        }
                    }
                    i4++;
                    z3 = z3;
                }
                if (!z3) {
                    d();
                }
                if (this.r && this.o != null && this.n == 5) {
                    this.o.supportInvalidateOptionsMenu();
                    this.r = false;
                }
            }
        }
    }

    void d() {
        if (this.f != null) {
            int i = 0;
            while (true) {
                int i2 = i;
                if (i2 < this.f.size()) {
                    d dVar = this.f.get(i2);
                    if (dVar != null) {
                        a(dVar);
                    }
                    i = i2 + 1;
                } else {
                    return;
                }
            }
        }
    }

    void c(d dVar) {
        if (dVar.mIndex < 0) {
            if (this.h == null || this.h.size() <= 0) {
                if (this.f == null) {
                    this.f = new ArrayList<>();
                }
                dVar.setIndex(this.f.size(), this.q);
                this.f.add(dVar);
            } else {
                dVar.setIndex(this.h.remove(this.h.size() - 1).intValue(), this.q);
                this.f.set(dVar.mIndex, dVar);
            }
            if (f33a) {
                Log.v("FragmentManager", "Allocated fragment index " + dVar);
            }
        }
    }

    void d(d dVar) {
        if (dVar.mIndex >= 0) {
            if (f33a) {
                Log.v("FragmentManager", "Freeing fragment index " + dVar);
            }
            this.f.set(dVar.mIndex, null);
            if (this.h == null) {
                this.h = new ArrayList<>();
            }
            this.h.add(Integer.valueOf(dVar.mIndex));
            this.o.invalidateSupportFragment(dVar.mWho);
            dVar.initState();
        }
    }

    public void a(d dVar, boolean z2) {
        if (this.g == null) {
            this.g = new ArrayList<>();
        }
        if (f33a) {
            Log.v("FragmentManager", "add: " + dVar);
        }
        c(dVar);
        if (!dVar.mDetached) {
            if (this.g.contains(dVar)) {
                throw new IllegalStateException("Fragment already added: " + dVar);
            }
            this.g.add(dVar);
            dVar.mAdded = true;
            dVar.mRemoving = false;
            if (dVar.mHasMenu && dVar.mMenuVisible) {
                this.r = true;
            }
            if (z2) {
                b(dVar);
            }
        }
    }

    public void a(d dVar, int i, int i2) {
        if (f33a) {
            Log.v("FragmentManager", "remove: " + dVar + " nesting=" + dVar.mBackStackNesting);
        }
        boolean z2 = !dVar.isInBackStack();
        if (!dVar.mDetached || z2) {
            if (this.g != null) {
                this.g.remove(dVar);
            }
            if (dVar.mHasMenu && dVar.mMenuVisible) {
                this.r = true;
            }
            dVar.mAdded = false;
            dVar.mRemoving = true;
            a(dVar, z2 ? 0 : 1, i, i2, false);
        }
    }

    public void b(d dVar, int i, int i2) {
        if (f33a) {
            Log.v("FragmentManager", "hide: " + dVar);
        }
        if (!dVar.mHidden) {
            dVar.mHidden = true;
            if (dVar.mView != null) {
                Animation a2 = a(dVar, i, false, i2);
                if (a2 != null) {
                    dVar.mView.startAnimation(a2);
                }
                dVar.mView.setVisibility(8);
            }
            if (dVar.mAdded && dVar.mHasMenu && dVar.mMenuVisible) {
                this.r = true;
            }
            dVar.onHiddenChanged(true);
        }
    }

    public void c(d dVar, int i, int i2) {
        if (f33a) {
            Log.v("FragmentManager", "show: " + dVar);
        }
        if (dVar.mHidden) {
            dVar.mHidden = false;
            if (dVar.mView != null) {
                Animation a2 = a(dVar, i, true, i2);
                if (a2 != null) {
                    dVar.mView.startAnimation(a2);
                }
                dVar.mView.setVisibility(0);
            }
            if (dVar.mAdded && dVar.mHasMenu && dVar.mMenuVisible) {
                this.r = true;
            }
            dVar.onHiddenChanged(false);
        }
    }

    public void d(d dVar, int i, int i2) {
        if (f33a) {
            Log.v("FragmentManager", "detach: " + dVar);
        }
        if (!dVar.mDetached) {
            dVar.mDetached = true;
            if (dVar.mAdded) {
                if (this.g != null) {
                    if (f33a) {
                        Log.v("FragmentManager", "remove from detach: " + dVar);
                    }
                    this.g.remove(dVar);
                }
                if (dVar.mHasMenu && dVar.mMenuVisible) {
                    this.r = true;
                }
                dVar.mAdded = false;
                a(dVar, 1, i, i2, false);
            }
        }
    }

    public void e(d dVar, int i, int i2) {
        if (f33a) {
            Log.v("FragmentManager", "attach: " + dVar);
        }
        if (dVar.mDetached) {
            dVar.mDetached = false;
            if (!dVar.mAdded) {
                if (this.g == null) {
                    this.g = new ArrayList<>();
                }
                if (this.g.contains(dVar)) {
                    throw new IllegalStateException("Fragment already added: " + dVar);
                }
                if (f33a) {
                    Log.v("FragmentManager", "add from attach: " + dVar);
                }
                this.g.add(dVar);
                dVar.mAdded = true;
                if (dVar.mHasMenu && dVar.mMenuVisible) {
                    this.r = true;
                }
                a(dVar, this.n, i, i2, false);
            }
        }
    }

    public d a(int i) {
        if (this.g != null) {
            for (int size = this.g.size() - 1; size >= 0; size--) {
                d dVar = this.g.get(size);
                if (dVar != null && dVar.mFragmentId == i) {
                    return dVar;
                }
            }
        }
        if (this.f != null) {
            for (int size2 = this.f.size() - 1; size2 >= 0; size2--) {
                d dVar2 = this.f.get(size2);
                if (dVar2 != null && dVar2.mFragmentId == i) {
                    return dVar2;
                }
            }
        }
        return null;
    }

    @Override // android.support.v4.a.g
    public d a(String str) {
        if (this.g != null && str != null) {
            for (int size = this.g.size() - 1; size >= 0; size--) {
                d dVar = this.g.get(size);
                if (dVar != null && str.equals(dVar.mTag)) {
                    return dVar;
                }
            }
        }
        if (this.f != null && str != null) {
            for (int size2 = this.f.size() - 1; size2 >= 0; size2--) {
                d dVar2 = this.f.get(size2);
                if (dVar2 != null && str.equals(dVar2.mTag)) {
                    return dVar2;
                }
            }
        }
        return null;
    }

    public d b(String str) {
        d findFragmentByWho;
        if (this.f != null && str != null) {
            for (int size = this.f.size() - 1; size >= 0; size--) {
                d dVar = this.f.get(size);
                if (dVar != null && (findFragmentByWho = dVar.findFragmentByWho(str)) != null) {
                    return findFragmentByWho;
                }
            }
        }
        return null;
    }

    private void t() {
        if (this.s) {
            throw new IllegalStateException("Can not perform this action after onSaveInstanceState");
        }
        if (this.u != null) {
            throw new IllegalStateException("Can not perform this action inside of " + this.u);
        }
    }

    public void a(Runnable runnable, boolean z2) {
        if (!z2) {
            t();
        }
        synchronized (this) {
            if (this.t || this.o == null) {
                throw new IllegalStateException("Activity has been destroyed");
            }
            if (this.c == null) {
                this.c = new ArrayList<>();
            }
            this.c.add(runnable);
            if (this.c.size() == 1) {
                this.o.mHandler.removeCallbacks(this.y);
                this.o.mHandler.post(this.y);
            }
        }
    }

    public int a(b bVar) {
        int size;
        synchronized (this) {
            if (this.l == null || this.l.size() <= 0) {
                if (this.k == null) {
                    this.k = new ArrayList<>();
                }
                size = this.k.size();
                if (f33a) {
                    Log.v("FragmentManager", "Setting back stack index " + size + " to " + bVar);
                }
                this.k.add(bVar);
            } else {
                size = this.l.remove(this.l.size() - 1).intValue();
                if (f33a) {
                    Log.v("FragmentManager", "Adding back stack index " + size + " with " + bVar);
                }
                this.k.set(size, bVar);
            }
        }
        return size;
    }

    public void a(int i, b bVar) {
        synchronized (this) {
            if (this.k == null) {
                this.k = new ArrayList<>();
            }
            int size = this.k.size();
            if (i < size) {
                if (f33a) {
                    Log.v("FragmentManager", "Setting back stack index " + i + " to " + bVar);
                }
                this.k.set(i, bVar);
            } else {
                while (size < i) {
                    this.k.add(null);
                    if (this.l == null) {
                        this.l = new ArrayList<>();
                    }
                    if (f33a) {
                        Log.v("FragmentManager", "Adding available back stack index " + size);
                    }
                    this.l.add(Integer.valueOf(size));
                    size++;
                }
                if (f33a) {
                    Log.v("FragmentManager", "Adding back stack index " + i + " with " + bVar);
                }
                this.k.add(bVar);
            }
        }
    }

    public void b(int i) {
        synchronized (this) {
            this.k.set(i, null);
            if (this.l == null) {
                this.l = new ArrayList<>();
            }
            if (f33a) {
                Log.v("FragmentManager", "Freeing back stack index " + i);
            }
            this.l.add(Integer.valueOf(i));
        }
    }

    /* JADX WARN: Code restructure failed: missing block: B:23:0x0083, code lost:
    
        r6.e = true;
        r1 = 0;
     */
    /* JADX WARN: Code restructure failed: missing block: B:24:0x0086, code lost:
    
        if (r1 >= r3) goto L49;
     */
    /* JADX WARN: Code restructure failed: missing block: B:25:0x0088, code lost:
    
        r6.d[r1].run();
        r6.d[r1] = null;
        r1 = r1 + 1;
     */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct add '--show-bad-code' argument
    */
    public boolean e() {
        /*
            r6 = this;
            r0 = 1
            r2 = 0
            boolean r1 = r6.e
            if (r1 == 0) goto Le
            java.lang.IllegalStateException r0 = new java.lang.IllegalStateException
            java.lang.String r1 = "Recursive entry to executePendingTransactions"
            r0.<init>(r1)
            throw r0
        Le:
            android.os.Looper r1 = android.os.Looper.myLooper()
            android.support.v4.a.e r3 = r6.o
            android.os.Handler r3 = r3.mHandler
            android.os.Looper r3 = r3.getLooper()
            if (r1 == r3) goto L24
            java.lang.IllegalStateException r0 = new java.lang.IllegalStateException
            java.lang.String r1 = "Must be called from main thread of process"
            r0.<init>(r1)
            throw r0
        L24:
            r1 = r2
        L25:
            monitor-enter(r6)
            java.util.ArrayList<java.lang.Runnable> r3 = r6.c     // Catch: java.lang.Throwable -> L97
            if (r3 == 0) goto L32
            java.util.ArrayList<java.lang.Runnable> r3 = r6.c     // Catch: java.lang.Throwable -> L97
            int r3 = r3.size()     // Catch: java.lang.Throwable -> L97
            if (r3 != 0) goto L5a
        L32:
            monitor-exit(r6)     // Catch: java.lang.Throwable -> L97
            boolean r0 = r6.v
            if (r0 == 0) goto La5
            r3 = r2
            r4 = r2
        L39:
            java.util.ArrayList<android.support.v4.a.d> r0 = r6.f
            int r0 = r0.size()
            if (r3 >= r0) goto L9e
            java.util.ArrayList<android.support.v4.a.d> r0 = r6.f
            java.lang.Object r0 = r0.get(r3)
            android.support.v4.a.d r0 = (android.support.v4.a.d) r0
            if (r0 == 0) goto L56
            android.support.v4.a.n r5 = r0.mLoaderManager
            if (r5 == 0) goto L56
            android.support.v4.a.n r0 = r0.mLoaderManager
            boolean r0 = r0.a()
            r4 = r4 | r0
        L56:
            int r0 = r3 + 1
            r3 = r0
            goto L39
        L5a:
            java.util.ArrayList<java.lang.Runnable> r1 = r6.c     // Catch: java.lang.Throwable -> L97
            int r3 = r1.size()     // Catch: java.lang.Throwable -> L97
            java.lang.Runnable[] r1 = r6.d     // Catch: java.lang.Throwable -> L97
            if (r1 == 0) goto L69
            java.lang.Runnable[] r1 = r6.d     // Catch: java.lang.Throwable -> L97
            int r1 = r1.length     // Catch: java.lang.Throwable -> L97
            if (r1 >= r3) goto L6d
        L69:
            java.lang.Runnable[] r1 = new java.lang.Runnable[r3]     // Catch: java.lang.Throwable -> L97
            r6.d = r1     // Catch: java.lang.Throwable -> L97
        L6d:
            java.util.ArrayList<java.lang.Runnable> r1 = r6.c     // Catch: java.lang.Throwable -> L97
            java.lang.Runnable[] r4 = r6.d     // Catch: java.lang.Throwable -> L97
            r1.toArray(r4)     // Catch: java.lang.Throwable -> L97
            java.util.ArrayList<java.lang.Runnable> r1 = r6.c     // Catch: java.lang.Throwable -> L97
            r1.clear()     // Catch: java.lang.Throwable -> L97
            android.support.v4.a.e r1 = r6.o     // Catch: java.lang.Throwable -> L97
            android.os.Handler r1 = r1.mHandler     // Catch: java.lang.Throwable -> L97
            java.lang.Runnable r4 = r6.y     // Catch: java.lang.Throwable -> L97
            r1.removeCallbacks(r4)     // Catch: java.lang.Throwable -> L97
            monitor-exit(r6)     // Catch: java.lang.Throwable -> L97
            r6.e = r0
            r1 = r2
        L86:
            if (r1 >= r3) goto L9a
            java.lang.Runnable[] r4 = r6.d
            r4 = r4[r1]
            r4.run()
            java.lang.Runnable[] r4 = r6.d
            r5 = 0
            r4[r1] = r5
            int r1 = r1 + 1
            goto L86
        L97:
            r0 = move-exception
            monitor-exit(r6)     // Catch: java.lang.Throwable -> L97
            throw r0
        L9a:
            r6.e = r2
            r1 = r0
            goto L25
        L9e:
            if (r4 != 0) goto La5
            r6.v = r2
            r6.d()
        La5:
            return r1
        */
        throw new UnsupportedOperationException("Method not decompiled: android.support.v4.a.h.e():boolean");
    }

    void f() {
        if (this.m != null) {
            int i = 0;
            while (true) {
                int i2 = i;
                if (i2 < this.m.size()) {
                    this.m.get(i2).a();
                    i = i2 + 1;
                } else {
                    return;
                }
            }
        }
    }

    void b(b bVar) {
        if (this.i == null) {
            this.i = new ArrayList<>();
        }
        this.i.add(bVar);
        f();
    }

    boolean a(Handler handler, String str, int i, int i2) {
        if (this.i == null) {
            return false;
        }
        if (str == null && i < 0 && (i2 & 1) == 0) {
            int size = this.i.size() - 1;
            if (size < 0) {
                return false;
            }
            this.i.remove(size).b(true);
            f();
        } else {
            int i3 = -1;
            if (str != null || i >= 0) {
                int size2 = this.i.size() - 1;
                while (size2 >= 0) {
                    b bVar = this.i.get(size2);
                    if ((str != null && str.equals(bVar.b())) || (i >= 0 && i == bVar.o)) {
                        break;
                    }
                    size2--;
                }
                if (size2 < 0) {
                    return false;
                }
                if ((i2 & 1) != 0) {
                    size2--;
                    while (size2 >= 0) {
                        b bVar2 = this.i.get(size2);
                        if ((str == null || !str.equals(bVar2.b())) && (i < 0 || i != bVar2.o)) {
                            break;
                        }
                        size2--;
                    }
                }
                i3 = size2;
            }
            if (i3 == this.i.size() - 1) {
                return false;
            }
            ArrayList arrayList = new ArrayList();
            for (int size3 = this.i.size() - 1; size3 > i3; size3--) {
                arrayList.add(this.i.remove(size3));
            }
            int size4 = arrayList.size() - 1;
            int i4 = 0;
            while (i4 <= size4) {
                if (f33a) {
                    Log.v("FragmentManager", "Popping back stack state: " + arrayList.get(i4));
                }
                ((b) arrayList.get(i4)).b(i4 == size4);
                i4++;
            }
            f();
        }
        return true;
    }

    ArrayList<d> g() {
        ArrayList<d> arrayList = null;
        if (this.f != null) {
            int i = 0;
            while (true) {
                int i2 = i;
                if (i2 >= this.f.size()) {
                    break;
                }
                d dVar = this.f.get(i2);
                if (dVar != null && dVar.mRetainInstance) {
                    if (arrayList == null) {
                        arrayList = new ArrayList<>();
                    }
                    arrayList.add(dVar);
                    dVar.mRetaining = true;
                    dVar.mTargetIndex = dVar.mTarget != null ? dVar.mTarget.mIndex : -1;
                    if (f33a) {
                        Log.v("FragmentManager", "retainNonConfig: keeping retained " + dVar);
                    }
                }
                i = i2 + 1;
            }
        }
        return arrayList;
    }

    void e(d dVar) {
        if (dVar.mInnerView != null) {
            if (this.x == null) {
                this.x = new SparseArray<>();
            } else {
                this.x.clear();
            }
            dVar.mInnerView.saveHierarchyState(this.x);
            if (this.x.size() > 0) {
                dVar.mSavedViewState = this.x;
                this.x = null;
            }
        }
    }

    Bundle f(d dVar) {
        Bundle bundle;
        if (this.w == null) {
            this.w = new Bundle();
        }
        dVar.performSaveInstanceState(this.w);
        if (this.w.isEmpty()) {
            bundle = null;
        } else {
            bundle = this.w;
            this.w = null;
        }
        if (dVar.mView != null) {
            e(dVar);
        }
        if (dVar.mSavedViewState != null) {
            if (bundle == null) {
                bundle = new Bundle();
            }
            bundle.putSparseParcelableArray("android:view_state", dVar.mSavedViewState);
        }
        if (!dVar.mUserVisibleHint) {
            if (bundle == null) {
                bundle = new Bundle();
            }
            bundle.putBoolean("android:user_visible_hint", dVar.mUserVisibleHint);
        }
        return bundle;
    }

    Parcelable h() {
        int[] iArr;
        int size;
        int size2;
        boolean z2;
        c[] cVarArr = null;
        e();
        if (f34b) {
            this.s = true;
        }
        if (this.f == null || this.f.size() <= 0) {
            return null;
        }
        int size3 = this.f.size();
        k[] kVarArr = new k[size3];
        int i = 0;
        boolean z3 = false;
        while (i < size3) {
            d dVar = this.f.get(i);
            if (dVar != null) {
                if (dVar.mIndex < 0) {
                    a(new IllegalStateException("Failure saving state: active " + dVar + " has cleared index: " + dVar.mIndex));
                }
                k kVar = new k(dVar);
                kVarArr[i] = kVar;
                if (dVar.mState > 0 && kVar.j == null) {
                    kVar.j = f(dVar);
                    if (dVar.mTarget != null) {
                        if (dVar.mTarget.mIndex < 0) {
                            a(new IllegalStateException("Failure saving state: " + dVar + " has target not in fragment manager: " + dVar.mTarget));
                        }
                        if (kVar.j == null) {
                            kVar.j = new Bundle();
                        }
                        a(kVar.j, "android:target_state", dVar.mTarget);
                        if (dVar.mTargetRequestCode != 0) {
                            kVar.j.putInt("android:target_req_state", dVar.mTargetRequestCode);
                        }
                    }
                } else {
                    kVar.j = dVar.mSavedFragmentState;
                }
                if (f33a) {
                    Log.v("FragmentManager", "Saved state of " + dVar + ": " + kVar.j);
                }
                z2 = true;
            } else {
                z2 = z3;
            }
            i++;
            z3 = z2;
        }
        if (!z3) {
            if (!f33a) {
                return null;
            }
            Log.v("FragmentManager", "saveAllState: no fragments!");
            return null;
        }
        if (this.g == null || (size2 = this.g.size()) <= 0) {
            iArr = null;
        } else {
            iArr = new int[size2];
            for (int i2 = 0; i2 < size2; i2++) {
                iArr[i2] = this.g.get(i2).mIndex;
                if (iArr[i2] < 0) {
                    a(new IllegalStateException("Failure saving state: active " + this.g.get(i2) + " has cleared index: " + iArr[i2]));
                }
                if (f33a) {
                    Log.v("FragmentManager", "saveAllState: adding fragment #" + i2 + ": " + this.g.get(i2));
                }
            }
        }
        if (this.i != null && (size = this.i.size()) > 0) {
            cVarArr = new c[size];
            for (int i3 = 0; i3 < size; i3++) {
                cVarArr[i3] = new c(this, this.i.get(i3));
                if (f33a) {
                    Log.v("FragmentManager", "saveAllState: adding back stack #" + i3 + ": " + this.i.get(i3));
                }
            }
        }
        i iVar = new i();
        iVar.f38a = kVarArr;
        iVar.f39b = iArr;
        iVar.c = cVarArr;
        return iVar;
    }

    void a(Parcelable parcelable, ArrayList<d> arrayList) {
        if (parcelable != null) {
            i iVar = (i) parcelable;
            if (iVar.f38a != null) {
                if (arrayList != null) {
                    for (int i = 0; i < arrayList.size(); i++) {
                        d dVar = arrayList.get(i);
                        if (f33a) {
                            Log.v("FragmentManager", "restoreAllState: re-attaching retained " + dVar);
                        }
                        k kVar = iVar.f38a[dVar.mIndex];
                        kVar.k = dVar;
                        dVar.mSavedViewState = null;
                        dVar.mBackStackNesting = 0;
                        dVar.mInLayout = false;
                        dVar.mAdded = false;
                        dVar.mTarget = null;
                        if (kVar.j != null) {
                            kVar.j.setClassLoader(this.o.getClassLoader());
                            dVar.mSavedViewState = kVar.j.getSparseParcelableArray("android:view_state");
                        }
                    }
                }
                this.f = new ArrayList<>(iVar.f38a.length);
                if (this.h != null) {
                    this.h.clear();
                }
                for (int i2 = 0; i2 < iVar.f38a.length; i2++) {
                    k kVar2 = iVar.f38a[i2];
                    if (kVar2 != null) {
                        d a2 = kVar2.a(this.o, this.q);
                        if (f33a) {
                            Log.v("FragmentManager", "restoreAllState: active #" + i2 + ": " + a2);
                        }
                        this.f.add(a2);
                        kVar2.k = null;
                    } else {
                        this.f.add(null);
                        if (this.h == null) {
                            this.h = new ArrayList<>();
                        }
                        if (f33a) {
                            Log.v("FragmentManager", "restoreAllState: avail #" + i2);
                        }
                        this.h.add(Integer.valueOf(i2));
                    }
                }
                if (arrayList != null) {
                    for (int i3 = 0; i3 < arrayList.size(); i3++) {
                        d dVar2 = arrayList.get(i3);
                        if (dVar2.mTargetIndex >= 0) {
                            if (dVar2.mTargetIndex < this.f.size()) {
                                dVar2.mTarget = this.f.get(dVar2.mTargetIndex);
                            } else {
                                Log.w("FragmentManager", "Re-attaching retained fragment " + dVar2 + " target no longer exists: " + dVar2.mTargetIndex);
                                dVar2.mTarget = null;
                            }
                        }
                    }
                }
                if (iVar.f39b != null) {
                    this.g = new ArrayList<>(iVar.f39b.length);
                    for (int i4 = 0; i4 < iVar.f39b.length; i4++) {
                        d dVar3 = this.f.get(iVar.f39b[i4]);
                        if (dVar3 == null) {
                            a(new IllegalStateException("No instantiated fragment for index #" + iVar.f39b[i4]));
                        }
                        dVar3.mAdded = true;
                        if (f33a) {
                            Log.v("FragmentManager", "restoreAllState: added #" + i4 + ": " + dVar3);
                        }
                        if (this.g.contains(dVar3)) {
                            throw new IllegalStateException("Already added!");
                        }
                        this.g.add(dVar3);
                    }
                } else {
                    this.g = null;
                }
                if (iVar.c != null) {
                    this.i = new ArrayList<>(iVar.c.length);
                    for (int i5 = 0; i5 < iVar.c.length; i5++) {
                        b a3 = iVar.c[i5].a(this);
                        if (f33a) {
                            Log.v("FragmentManager", "restoreAllState: back stack #" + i5 + " (index " + a3.o + "): " + a3);
                            a3.a("  ", new PrintWriter(new android.support.v4.d.d("FragmentManager")), false);
                        }
                        this.i.add(a3);
                        if (a3.o >= 0) {
                            a(a3.o, a3);
                        }
                    }
                    return;
                }
                this.i = null;
            }
        }
    }

    public void a(e eVar, f fVar, d dVar) {
        if (this.o != null) {
            throw new IllegalStateException("Already attached");
        }
        this.o = eVar;
        this.p = fVar;
        this.q = dVar;
    }

    public void i() {
        this.s = false;
    }

    public void j() {
        this.s = false;
        a(1, false);
    }

    public void k() {
        this.s = false;
        a(2, false);
    }

    public void l() {
        this.s = false;
        a(4, false);
    }

    public void m() {
        this.s = false;
        a(5, false);
    }

    public void n() {
        a(4, false);
    }

    public void o() {
        this.s = true;
        a(3, false);
    }

    public void p() {
        a(2, false);
    }

    public void q() {
        a(1, false);
    }

    public void r() {
        this.t = true;
        e();
        a(0, false);
        this.o = null;
        this.p = null;
        this.q = null;
    }

    public void a(Configuration configuration) {
        if (this.g != null) {
            int i = 0;
            while (true) {
                int i2 = i;
                if (i2 < this.g.size()) {
                    d dVar = this.g.get(i2);
                    if (dVar != null) {
                        dVar.performConfigurationChanged(configuration);
                    }
                    i = i2 + 1;
                } else {
                    return;
                }
            }
        }
    }

    public void s() {
        if (this.g != null) {
            int i = 0;
            while (true) {
                int i2 = i;
                if (i2 < this.g.size()) {
                    d dVar = this.g.get(i2);
                    if (dVar != null) {
                        dVar.performLowMemory();
                    }
                    i = i2 + 1;
                } else {
                    return;
                }
            }
        }
    }

    public boolean a(Menu menu, MenuInflater menuInflater) {
        boolean z2;
        ArrayList<d> arrayList = null;
        if (this.g != null) {
            int i = 0;
            z2 = false;
            while (i < this.g.size()) {
                d dVar = this.g.get(i);
                if (dVar != null && dVar.performCreateOptionsMenu(menu, menuInflater)) {
                    z2 = true;
                    if (arrayList == null) {
                        arrayList = new ArrayList<>();
                    }
                    arrayList.add(dVar);
                }
                i++;
                z2 = z2;
            }
        } else {
            z2 = false;
        }
        if (this.j != null) {
            for (int i2 = 0; i2 < this.j.size(); i2++) {
                d dVar2 = this.j.get(i2);
                if (arrayList == null || !arrayList.contains(dVar2)) {
                    dVar2.onDestroyOptionsMenu();
                }
            }
        }
        this.j = arrayList;
        return z2;
    }

    public boolean a(Menu menu) {
        if (this.g == null) {
            return false;
        }
        boolean z2 = false;
        for (int i = 0; i < this.g.size(); i++) {
            d dVar = this.g.get(i);
            if (dVar != null && dVar.performPrepareOptionsMenu(menu)) {
                z2 = true;
            }
        }
        return z2;
    }

    public boolean a(MenuItem menuItem) {
        if (this.g == null) {
            return false;
        }
        for (int i = 0; i < this.g.size(); i++) {
            d dVar = this.g.get(i);
            if (dVar != null && dVar.performOptionsItemSelected(menuItem)) {
                return true;
            }
        }
        return false;
    }

    public boolean b(MenuItem menuItem) {
        if (this.g == null) {
            return false;
        }
        for (int i = 0; i < this.g.size(); i++) {
            d dVar = this.g.get(i);
            if (dVar != null && dVar.performContextItemSelected(menuItem)) {
                return true;
            }
        }
        return false;
    }

    public void b(Menu menu) {
        if (this.g != null) {
            int i = 0;
            while (true) {
                int i2 = i;
                if (i2 < this.g.size()) {
                    d dVar = this.g.get(i2);
                    if (dVar != null) {
                        dVar.performOptionsMenuClosed(menu);
                    }
                    i = i2 + 1;
                } else {
                    return;
                }
            }
        }
    }

    public static int c(int i) {
        switch (i) {
            case 4097:
                return 8194;
            case 4099:
                return 4099;
            case 8194:
                return 4097;
            default:
                return 0;
        }
    }

    public static int b(int i, boolean z2) {
        switch (i) {
            case 4097:
                return z2 ? 1 : 2;
            case 4099:
                return z2 ? 5 : 6;
            case 8194:
                return z2 ? 3 : 4;
            default:
                return -1;
        }
    }
}
