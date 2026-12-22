package com.andr.volley.toolbox;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import com.andr.volley.k;
import com.andr.volley.l;
import com.andr.volley.n;
import com.andr.volley.p;
import com.andr.volley.t;

/* loaded from: classes.dex */
public class h extends l<Bitmap> {
    private static final Object e = new Object();

    /* renamed from: a, reason: collision with root package name */
    private final n.b<Bitmap> f429a;

    /* renamed from: b, reason: collision with root package name */
    private final Bitmap.Config f430b;
    private final int c;
    private final int d;

    public h(String str, n.b<Bitmap> bVar, int i, int i2, Bitmap.Config config, n.a aVar) {
        super(0, str, aVar);
        a((p) new com.andr.volley.d(1000, 2, 2.0f));
        this.f429a = bVar;
        this.f430b = config;
        this.c = i;
        this.d = i2;
    }

    @Override // com.andr.volley.l
    public l.a r() {
        return l.a.LOW;
    }

    private static int b(int i, int i2, int i3, int i4) {
        if (i == 0 && i2 == 0) {
            return i3;
        }
        if (i == 0) {
            return (int) ((i2 / i4) * i3);
        }
        if (i2 != 0) {
            double d = i4 / i3;
            if (i * d > i2) {
                return (int) (i2 / d);
            }
            return i;
        }
        return i;
    }

    @Override // com.andr.volley.l
    protected n<Bitmap> a(com.andr.volley.i iVar) {
        n<Bitmap> a2;
        synchronized (e) {
            try {
                a2 = b(iVar);
            } catch (OutOfMemoryError e2) {
                t.c("Caught OOM for %d byte image, url=%s", Integer.valueOf(iVar.f383b.length), c());
                a2 = n.a(new k(e2));
            }
        }
        return a2;
    }

    private n<Bitmap> b(com.andr.volley.i iVar) {
        Bitmap bitmap;
        byte[] bArr = iVar.f383b;
        BitmapFactory.Options options = new BitmapFactory.Options();
        if (this.c == 0 && this.d == 0) {
            options.inPreferredConfig = this.f430b;
            bitmap = BitmapFactory.decodeByteArray(bArr, 0, bArr.length, options);
        } else {
            options.inJustDecodeBounds = true;
            BitmapFactory.decodeByteArray(bArr, 0, bArr.length, options);
            int i = options.outWidth;
            int i2 = options.outHeight;
            int b2 = b(this.c, this.d, i, i2);
            int b3 = b(this.d, this.c, i2, i);
            options.inJustDecodeBounds = false;
            options.inSampleSize = a(i, i2, b2, b3);
            Bitmap decodeByteArray = BitmapFactory.decodeByteArray(bArr, 0, bArr.length, options);
            if (decodeByteArray == null || (decodeByteArray.getWidth() <= b2 && decodeByteArray.getHeight() <= b3)) {
                bitmap = decodeByteArray;
            } else {
                bitmap = Bitmap.createScaledBitmap(decodeByteArray, b2, b3, true);
                decodeByteArray.recycle();
            }
        }
        if (bitmap == null) {
            return n.a(new k(iVar));
        }
        return n.a(bitmap, d.a(iVar));
    }

    /* JADX INFO: Access modifiers changed from: protected */
    @Override // com.andr.volley.l
    public void a(Bitmap bitmap) {
        this.f429a.a(bitmap);
    }

    static int a(int i, int i2, int i3, int i4) {
        float f = 1.0f;
        while (f * 2.0f <= Math.min(i / i3, i2 / i4)) {
            f *= 2.0f;
        }
        return (int) f;
    }
}
