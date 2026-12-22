package android.support.v4.view;

import android.os.Build;
import android.view.MotionEvent;

/* loaded from: classes.dex */
public class f {

    /* renamed from: a, reason: collision with root package name */
    static final c f103a;

    interface c {
        int a(MotionEvent motionEvent, int i);

        int b(MotionEvent motionEvent, int i);

        float c(MotionEvent motionEvent, int i);

        float d(MotionEvent motionEvent, int i);
    }

    static class a implements c {
        a() {
        }

        @Override // android.support.v4.view.f.c
        public int a(MotionEvent motionEvent, int i) {
            return i == 0 ? 0 : -1;
        }

        @Override // android.support.v4.view.f.c
        public int b(MotionEvent motionEvent, int i) {
            if (i == 0) {
                return 0;
            }
            throw new IndexOutOfBoundsException("Pre-Eclair does not support multiple pointers");
        }

        @Override // android.support.v4.view.f.c
        public float c(MotionEvent motionEvent, int i) {
            if (i == 0) {
                return motionEvent.getX();
            }
            throw new IndexOutOfBoundsException("Pre-Eclair does not support multiple pointers");
        }

        @Override // android.support.v4.view.f.c
        public float d(MotionEvent motionEvent, int i) {
            if (i == 0) {
                return motionEvent.getY();
            }
            throw new IndexOutOfBoundsException("Pre-Eclair does not support multiple pointers");
        }
    }

    static class b implements c {
        b() {
        }

        @Override // android.support.v4.view.f.c
        public int a(MotionEvent motionEvent, int i) {
            return g.a(motionEvent, i);
        }

        @Override // android.support.v4.view.f.c
        public int b(MotionEvent motionEvent, int i) {
            return g.b(motionEvent, i);
        }

        @Override // android.support.v4.view.f.c
        public float c(MotionEvent motionEvent, int i) {
            return g.c(motionEvent, i);
        }

        @Override // android.support.v4.view.f.c
        public float d(MotionEvent motionEvent, int i) {
            return g.d(motionEvent, i);
        }
    }

    static {
        if (Build.VERSION.SDK_INT >= 5) {
            f103a = new b();
        } else {
            f103a = new a();
        }
    }

    public static int a(MotionEvent motionEvent) {
        return (motionEvent.getAction() & 65280) >> 8;
    }

    public static int a(MotionEvent motionEvent, int i) {
        return f103a.a(motionEvent, i);
    }

    public static int b(MotionEvent motionEvent, int i) {
        return f103a.b(motionEvent, i);
    }

    public static float c(MotionEvent motionEvent, int i) {
        return f103a.c(motionEvent, i);
    }

    public static float d(MotionEvent motionEvent, int i) {
        return f103a.d(motionEvent, i);
    }
}
