package android.support.v4.view;

import android.os.Build;
import android.view.ViewConfiguration;

/* loaded from: classes.dex */
public class p {

    /* renamed from: a, reason: collision with root package name */
    static final c f106a;

    interface c {
        int a(ViewConfiguration viewConfiguration);
    }

    static class a implements c {
        a() {
        }

        @Override // android.support.v4.view.p.c
        public int a(ViewConfiguration viewConfiguration) {
            return viewConfiguration.getScaledTouchSlop();
        }
    }

    static class b implements c {
        b() {
        }

        @Override // android.support.v4.view.p.c
        public int a(ViewConfiguration viewConfiguration) {
            return q.a(viewConfiguration);
        }
    }

    static {
        if (Build.VERSION.SDK_INT >= 11) {
            f106a = new b();
        } else {
            f106a = new a();
        }
    }

    public static int a(ViewConfiguration viewConfiguration) {
        return f106a.a(viewConfiguration);
    }
}
