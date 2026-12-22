package android.support.v4.view;

import android.os.Build;
import android.view.VelocityTracker;

/* loaded from: classes.dex */
public class i {

    /* renamed from: a, reason: collision with root package name */
    static final c f104a;

    interface c {
        float a(VelocityTracker velocityTracker, int i);
    }

    static class a implements c {
        a() {
        }

        @Override // android.support.v4.view.i.c
        public float a(VelocityTracker velocityTracker, int i) {
            return velocityTracker.getXVelocity();
        }
    }

    static class b implements c {
        b() {
        }

        @Override // android.support.v4.view.i.c
        public float a(VelocityTracker velocityTracker, int i) {
            return j.a(velocityTracker, i);
        }
    }

    static {
        if (Build.VERSION.SDK_INT >= 11) {
            f104a = new b();
        } else {
            f104a = new a();
        }
    }

    public static float a(VelocityTracker velocityTracker, int i) {
        return f104a.a(velocityTracker, i);
    }
}
