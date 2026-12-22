package com.airbiquity.b.c;

import java.util.Iterator;
import java.util.concurrent.ConcurrentLinkedQueue;

/* loaded from: classes.dex */
public class d {

    /* renamed from: a, reason: collision with root package name */
    public final byte[] f243a;

    /* renamed from: b, reason: collision with root package name */
    public final short f244b;
    public final short c;

    public d(byte[] bArr, short s, short s2) {
        this.f243a = bArr;
        this.f244b = s;
        this.c = s2;
    }

    public d(ConcurrentLinkedQueue<e> concurrentLinkedQueue) {
        e peek = concurrentLinkedQueue.peek();
        this.c = peek.g;
        this.f244b = peek.d;
        Iterator<e> it = concurrentLinkedQueue.iterator();
        int i = 0;
        while (it.hasNext()) {
            i = it.next().c + i;
        }
        this.f243a = new byte[i];
        Iterator<e> it2 = concurrentLinkedQueue.iterator();
        int i2 = 0;
        while (it2.hasNext()) {
            byte[] bArr = it2.next().h;
            System.arraycopy(bArr, 0, this.f243a, i2, bArr.length);
            i2 = bArr.length + i2;
        }
    }
}
