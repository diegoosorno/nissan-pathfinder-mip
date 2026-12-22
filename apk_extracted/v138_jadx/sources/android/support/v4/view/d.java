package android.support.v4.view;

import android.os.Build;
import android.view.KeyEvent;

/* loaded from: classes.dex */
public class d {

    /* renamed from: a, reason: collision with root package name */
    static final InterfaceC0006d f102a;

    /* renamed from: android.support.v4.view.d$d, reason: collision with other inner class name */
    interface InterfaceC0006d {
        boolean a(int i, int i2);

        boolean b(int i);
    }

    static class a implements InterfaceC0006d {
        a() {
        }

        private static int a(int i, int i2, int i3, int i4, int i5) {
            boolean z = (i2 & i3) != 0;
            int i6 = i4 | i5;
            boolean z2 = (i2 & i6) != 0;
            if (z) {
                if (z2) {
                    throw new IllegalArgumentException("bad arguments");
                }
                return i & (i6 ^ (-1));
            }
            if (z2) {
                return i & (i3 ^ (-1));
            }
            return i;
        }

        public int a(int i) {
            int i2 = (i & 192) != 0 ? i | 1 : i;
            if ((i2 & 48) != 0) {
                i2 |= 2;
            }
            return i2 & 247;
        }

        @Override // android.support.v4.view.d.InterfaceC0006d
        public boolean a(int i, int i2) {
            return a(a(a(i) & 247, i2, 1, 64, 128), i2, 2, 16, 32) == i2;
        }

        @Override // android.support.v4.view.d.InterfaceC0006d
        public boolean b(int i) {
            return (a(i) & 247) == 0;
        }
    }

    static class b extends a {
        b() {
        }
    }

    static class c extends b {
        c() {
        }

        @Override // android.support.v4.view.d.a
        public int a(int i) {
            return e.a(i);
        }

        @Override // android.support.v4.view.d.a, android.support.v4.view.d.InterfaceC0006d
        public boolean a(int i, int i2) {
            return e.a(i, i2);
        }

        @Override // android.support.v4.view.d.a, android.support.v4.view.d.InterfaceC0006d
        public boolean b(int i) {
            return e.b(i);
        }
    }

    static {
        if (Build.VERSION.SDK_INT >= 11) {
            f102a = new c();
        } else {
            f102a = new a();
        }
    }

    public static boolean a(KeyEvent keyEvent, int i) {
        return f102a.a(keyEvent.getMetaState(), i);
    }

    public static boolean a(KeyEvent keyEvent) {
        return f102a.b(keyEvent.getMetaState());
    }
}
