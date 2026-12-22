package com.airbiquity.hap;

import android.os.Bundle;
import com.airbiquity.h.e;
import com.airbiquity.h.h;
import com.airbiquity.h.i;
import com.airbiquity.h.m;

/* loaded from: classes.dex */
public class ActPostAppState extends AbstractActNet {
    private long idApp;
    private boolean isOn;
    private h req;

    @Override // com.airbiquity.hap.AbstractActNet, android.support.v4.a.e, android.app.Activity
    protected void onCreate(Bundle bundle) {
        Bundle extras = getIntent().getExtras();
        this.idApp = extras.getLong("DbApps.KEY_APP_ID");
        this.isOn = extras.getBoolean("DbApps.KEY_IS_ON");
        this.req = new h(m.l(), e.a(this.idApp, this.isOn));
        super.onCreate(bundle);
    }

    @Override // com.airbiquity.hap.AbstractActNet
    protected h getReq() {
        return this.req;
    }

    @Override // com.airbiquity.hap.AbstractActNet
    protected void onSuccess(i iVar) {
        if (204 == iVar.f360a) {
            A.a().dbApps.a(this.idApp, this.isOn);
            UtilHu.sendProfileSync();
        }
        finish();
    }
}
