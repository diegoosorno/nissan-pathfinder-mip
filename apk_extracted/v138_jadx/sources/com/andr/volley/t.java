package com.andr.volley;

import android.os.SystemClock;
import android.util.Log;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/* loaded from: classes.dex */
public class t {

    /* renamed from: a, reason: collision with root package name */
    public static String f395a = "Volley";

    /* renamed from: b, reason: collision with root package name */
    public static boolean f396b = Log.isLoggable(f395a, 2);

    public static void a(String str, Object... objArr) {
        if (f396b) {
            Log.v(f395a, d(str, objArr));
        }
    }

    public static void b(String str, Object... objArr) {
        Log.d(f395a, d(str, objArr));
    }

    public static void c(String str, Object... objArr) {
        Log.e(f395a, d(str, objArr));
    }

    public static void a(Throwable th, String str, Object... objArr) {
        Log.e(f395a, d(str, objArr), th);
    }

    private static String d(String str, Object... objArr) {
        String str2;
        if (objArr != null) {
            str = String.format(Locale.US, str, objArr);
        }
        StackTraceElement[] stackTrace = new Throwable().fillInStackTrace().getStackTrace();
        int i = 2;
        while (true) {
            if (i >= stackTrace.length) {
                str2 = "<unknown>";
                break;
            }
            if (stackTrace[i].getClass().equals(t.class)) {
                i++;
            } else {
                String className = stackTrace[i].getClassName();
                String substring = className.substring(className.lastIndexOf(46) + 1);
                str2 = substring.substring(substring.lastIndexOf(36) + 1) + "." + stackTrace[i].getMethodName();
                break;
            }
        }
        return String.format(Locale.US, "[%d] %s: %s", Long.valueOf(Thread.currentThread().getId()), str2, str);
    }

    static class a {

        /* renamed from: a, reason: collision with root package name */
        public static final boolean f397a = t.f396b;

        /* renamed from: b, reason: collision with root package name */
        private final List<C0014a> f398b = new ArrayList();
        private boolean c = false;

        a() {
        }

        /* renamed from: com.andr.volley.t$a$a, reason: collision with other inner class name */
        private static class C0014a {

            /* renamed from: a, reason: collision with root package name */
            public final String f399a;

            /* renamed from: b, reason: collision with root package name */
            public final long f400b;
            public final long c;

            public C0014a(String str, long j, long j2) {
                this.f399a = str;
                this.f400b = j;
                this.c = j2;
            }
        }

        public synchronized void a(String str, long j) {
            if (this.c) {
                throw new IllegalStateException("Marker added to finished log");
            }
            this.f398b.add(new C0014a(str, j, SystemClock.elapsedRealtime()));
        }

        public synchronized void a(String str) {
            this.c = true;
            long a2 = a();
            if (a2 > 0) {
                long j = this.f398b.get(0).c;
                t.b("(%-4d ms) %s", Long.valueOf(a2), str);
                long j2 = j;
                for (C0014a c0014a : this.f398b) {
                    long j3 = c0014a.c;
                    t.b("(+%-4d) [%2d] %s", Long.valueOf(j3 - j2), Long.valueOf(c0014a.f400b), c0014a.f399a);
                    j2 = j3;
                }
            }
        }

        protected void finalize() {
            if (!this.c) {
                a("Request on the loose");
                t.c("Marker log finalized without finish() - uncaught exit point for request", new Object[0]);
            }
        }

        private long a() {
            if (this.f398b.size() == 0) {
                return 0L;
            }
            return this.f398b.get(this.f398b.size() - 1).c - this.f398b.get(0).c;
        }
    }
}
