package com.airbiquity.a;

import java.net.URLEncoder;
import java.util.concurrent.LinkedBlockingQueue;

/* loaded from: classes.dex */
public class b implements Runnable {

    /* renamed from: b, reason: collision with root package name */
    private static final String f208b = URLEncoder.encode("audio/x-wav;codec=pcm;bit=16;rate=16000");
    private String c;
    private Thread e;
    private int h;
    private boolean d = false;
    private final Object f = new Object();
    private boolean g = false;

    /* renamed from: a, reason: collision with root package name */
    public final LinkedBlockingQueue<a> f209a = new LinkedBlockingQueue<>();

    public b(String str) {
        this.c = str;
    }

    /* JADX WARN: Multi-variable type inference failed */
    /* JADX WARN: Removed duplicated region for block: B:104:0x0267 A[Catch: IOException -> 0x026b, TRY_LEAVE, TryCatch #3 {IOException -> 0x026b, blocks: (B:110:0x0262, B:104:0x0267), top: B:109:0x0262 }] */
    /* JADX WARN: Removed duplicated region for block: B:109:0x0262 A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /* JADX WARN: Removed duplicated region for block: B:85:0x01fe A[Catch: IOException -> 0x0203, TRY_LEAVE, TryCatch #10 {IOException -> 0x0203, blocks: (B:93:0x01f9, B:85:0x01fe), top: B:92:0x01f9 }] */
    /* JADX WARN: Removed duplicated region for block: B:91:? A[RETURN, SYNTHETIC] */
    /* JADX WARN: Removed duplicated region for block: B:92:0x01f9 A[EXC_TOP_SPLITTER, SYNTHETIC] */
    @Override // java.lang.Runnable
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct add '--show-bad-code' argument
    */
    public void run() {
        /*
            Method dump skipped, instructions count: 680
            To view this dump add '--comments-level debug' option
        */
        throw new UnsupportedOperationException("Method not decompiled: com.airbiquity.a.b.run():void");
    }

    public boolean a(boolean z) {
        synchronized (this.f) {
            this.g = z;
            if (this.g) {
                this.f.notify();
            } else if (this.e != null) {
                this.e.interrupt();
            }
        }
        return true;
    }

    public void a(short[] sArr, int i) {
        a aVar = new a();
        aVar.f211a = i;
        System.arraycopy(sArr, 0, aVar.f212b, 0, i);
        this.f209a.add(aVar);
    }

    class a {

        /* renamed from: a, reason: collision with root package name */
        int f211a;

        /* renamed from: b, reason: collision with root package name */
        short[] f212b = new short[8192];

        a() {
        }
    }

    public void a(int i) {
        this.h = i;
    }
}
