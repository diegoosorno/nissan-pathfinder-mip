package com.airbiquity.hap;

import android.content.Intent;
import com.airbiquity.b.a.a.a;
import com.airbiquity.h.h;
import com.airbiquity.h.i;
import com.airbiquity.h.m;

/* loaded from: classes.dex */
public class ActPostLogout extends AbstractActNet {
    @Override // com.airbiquity.hap.AbstractActNet
    protected h getReq() {
        return new h(m.c(), "");
    }

    @Override // com.airbiquity.hap.AbstractActNet
    protected void onSuccess(i iVar) {
        doLogout();
        finish();
        startActivity(new Intent(this, (Class<?>) ActWelcome.class));
    }

    @Override // com.airbiquity.hap.AbstractActNet, android.support.v4.a.e, android.app.Activity
    protected void onPause() {
        doLogout();
        finish();
        super.onPause();
    }

    private void doLogout() {
        a.b();
        P.setLoginInfo("", "");
    }
}
