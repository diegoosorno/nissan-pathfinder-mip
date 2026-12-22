package com.airbiquity.h;

import android.graphics.Bitmap;
import com.andr.volley.toolbox.g;

/* loaded from: classes.dex */
public class a extends android.support.v4.d.e<String, Bitmap> implements g.b {
    public a(int i) {
        super(i);
    }

    /* JADX INFO: Access modifiers changed from: protected */
    @Override // android.support.v4.d.e
    /* renamed from: a, reason: merged with bridge method [inline-methods] */
    public int b(String str, Bitmap bitmap) {
        return bitmap.getRowBytes() * bitmap.getHeight();
    }

    @Override // com.andr.volley.toolbox.g.b
    public Bitmap a(String str) {
        return a((a) str);
    }

    @Override // com.andr.volley.toolbox.g.b
    /* renamed from: b, reason: avoid collision after fix types in other method */
    public void b2(String str, Bitmap bitmap) {
        a((a) str, (String) bitmap);
    }
}
