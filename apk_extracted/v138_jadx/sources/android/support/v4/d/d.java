package android.support.v4.d;

import android.util.Log;
import java.io.Writer;

/* loaded from: classes.dex */
public class d extends Writer {

    /* renamed from: a, reason: collision with root package name */
    private final String f54a;

    /* renamed from: b, reason: collision with root package name */
    private StringBuilder f55b = new StringBuilder(128);

    public d(String str) {
        this.f54a = str;
    }

    @Override // java.io.Writer, java.io.Closeable, java.lang.AutoCloseable
    public void close() {
        a();
    }

    @Override // java.io.Writer, java.io.Flushable
    public void flush() {
        a();
    }

    @Override // java.io.Writer
    public void write(char[] cArr, int i, int i2) {
        for (int i3 = 0; i3 < i2; i3++) {
            char c = cArr[i + i3];
            if (c == '\n') {
                a();
            } else {
                this.f55b.append(c);
            }
        }
    }

    private void a() {
        if (this.f55b.length() > 0) {
            Log.d(this.f54a, this.f55b.toString());
            this.f55b.delete(0, this.f55b.length());
        }
    }
}
