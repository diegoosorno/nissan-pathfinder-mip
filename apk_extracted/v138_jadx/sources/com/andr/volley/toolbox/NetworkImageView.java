package com.andr.volley.toolbox;

import android.content.Context;
import android.text.TextUtils;
import android.util.AttributeSet;
import android.widget.ImageView;
import com.andr.volley.s;
import com.andr.volley.toolbox.g;

/* loaded from: classes.dex */
public class NetworkImageView extends ImageView {

    /* renamed from: a, reason: collision with root package name */
    private String f401a;

    /* renamed from: b, reason: collision with root package name */
    private int f402b;
    private int c;
    private g d;
    private g.c e;

    public NetworkImageView(Context context) {
        this(context, null);
    }

    public NetworkImageView(Context context, AttributeSet attributeSet) {
        this(context, attributeSet, 0);
    }

    public NetworkImageView(Context context, AttributeSet attributeSet, int i) {
        super(context, attributeSet, i);
    }

    public void a(String str, g gVar) {
        this.f401a = str;
        this.d = gVar;
        a(false);
    }

    public void setDefaultImageResId(int i) {
        this.f402b = i;
    }

    public void setErrorImageResId(int i) {
        this.c = i;
    }

    void a(boolean z) {
        boolean z2;
        boolean z3;
        int width = getWidth();
        int height = getHeight();
        if (getLayoutParams() != null) {
            z3 = getLayoutParams().width == -2;
            z2 = getLayoutParams().height == -2;
        } else {
            z2 = false;
            z3 = false;
        }
        boolean z4 = z3 && z2;
        if (width != 0 || height != 0 || z4) {
            if (TextUtils.isEmpty(this.f401a)) {
                if (this.e != null) {
                    this.e.a();
                    this.e = null;
                }
                a();
                return;
            }
            if (this.e != null && this.e.c() != null) {
                if (!this.e.c().equals(this.f401a)) {
                    this.e.a();
                    a();
                } else {
                    return;
                }
            }
            this.e = this.d.a(this.f401a, new AnonymousClass1(z), z3 ? 0 : width, z2 ? 0 : height);
        }
    }

    /* renamed from: com.andr.volley.toolbox.NetworkImageView$1, reason: invalid class name */
    class AnonymousClass1 implements g.d {

        /* renamed from: a, reason: collision with root package name */
        final /* synthetic */ boolean f403a;

        AnonymousClass1(boolean z) {
            this.f403a = z;
        }

        @Override // com.andr.volley.n.a
        public void a(s sVar) {
            if (NetworkImageView.this.c != 0) {
                NetworkImageView.this.setImageResource(NetworkImageView.this.c);
            }
        }

        @Override // com.andr.volley.toolbox.g.d
        public void a(final g.c cVar, boolean z) {
            if (z && this.f403a) {
                NetworkImageView.this.post(new Runnable() { // from class: com.andr.volley.toolbox.NetworkImageView.1.1
                    @Override // java.lang.Runnable
                    public void run() {
                        AnonymousClass1.this.a(cVar, false);
                    }
                });
            } else {
                if (cVar.b() == null) {
                    if (NetworkImageView.this.f402b != 0) {
                        NetworkImageView.this.setImageResource(NetworkImageView.this.f402b);
                        return;
                    }
                    return;
                }
                NetworkImageView.this.setImageBitmap(cVar.b());
            }
        }
    }

    private void a() {
        if (this.f402b != 0) {
            setImageResource(this.f402b);
        } else {
            setImageBitmap(null);
        }
    }

    @Override // android.view.View
    protected void onLayout(boolean z, int i, int i2, int i3, int i4) {
        super.onLayout(z, i, i2, i3, i4);
        a(true);
    }

    @Override // android.widget.ImageView, android.view.View
    protected void onDetachedFromWindow() {
        if (this.e != null) {
            this.e.a();
            setImageBitmap(null);
            this.e = null;
        }
        super.onDetachedFromWindow();
    }

    @Override // android.widget.ImageView, android.view.View
    protected void drawableStateChanged() {
        super.drawableStateChanged();
        invalidate();
    }
}
