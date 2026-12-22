package com.airbiquity.e.b;

import java.util.Iterator;
import java.util.concurrent.ConcurrentLinkedQueue;

/* loaded from: classes.dex */
public abstract class a implements g {

    /* renamed from: a, reason: collision with root package name */
    private ConcurrentLinkedQueue<h> f276a = new ConcurrentLinkedQueue<>();

    @Override // com.airbiquity.e.b.g
    public void addListener(h hVar) {
        this.f276a.add(hVar);
    }

    @Override // com.airbiquity.e.b.g
    public void removeListener(h hVar) {
        this.f276a.remove(hVar);
    }

    protected void b() {
        this.f276a.clear();
    }

    protected void c() {
        Iterator<h> it = this.f276a.iterator();
        while (it.hasNext()) {
            it.next().onDataReceived();
        }
    }

    protected void d() {
        Iterator<h> it = this.f276a.iterator();
        while (it.hasNext()) {
            it.next().onConnectionClosed();
        }
    }
}
