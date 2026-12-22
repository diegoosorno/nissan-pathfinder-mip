package com.airbiquity.hap;

import android.content.Intent;
import android.os.Bundle;
import com.airbiquity.h.h;
import com.airbiquity.h.i;

/* loaded from: classes.dex */
public class ActPostCreateAcc extends AbstractActNet {
    private Bundle bundleNext;
    private h req;

    @Override // com.airbiquity.hap.AbstractActNet, android.support.v4.a.e, android.app.Activity
    protected void onCreate(Bundle bundle) {
        Bundle extras = getIntent().getExtras();
        this.req = (h) extras.getParcelable("NetReq.KEY_REQ");
        this.bundleNext = extras.getBundle(ActMsg.KEY_NEXT_BUNDLE);
        super.onCreate(bundle);
    }

    @Override // com.airbiquity.hap.AbstractActNet
    protected h getReq() {
        return this.req;
    }

    @Override // com.airbiquity.hap.AbstractActNet
    protected void onSuccess(i iVar) {
        if (204 == iVar.f360a) {
            P.setI(P.KEY_HOME_VISITS_QNTT, 0);
            Intent intent = new Intent(this, (Class<?>) ActLogin.class);
            intent.putExtra(ActMsg.KEY_NEXT_BUNDLE, this.bundleNext);
            startActivity(intent);
            setResult(-1);
            finish();
        }
        finish();
    }
}
