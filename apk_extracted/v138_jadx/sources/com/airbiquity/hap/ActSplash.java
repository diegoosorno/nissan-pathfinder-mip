package com.airbiquity.hap;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.ImageView;
import com.airbiquity.h.c;
import com.airbiquity.h.h;
import com.airbiquity.h.i;
import com.nissan.nissanconnect.R;

/* loaded from: classes.dex */
public class ActSplash extends AbstractActNet {
    private static final String TAG = "ActSplash";

    @Override // com.airbiquity.hap.AbstractActNet, android.support.v4.a.e, android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        ((ImageView) findViewById(R.id.ic_logo)).setVisibility(0);
    }

    @Override // com.airbiquity.hap.AbstractActNet
    protected int getContentViewId() {
        return R.layout.act_splash;
    }

    @Override // com.airbiquity.hap.AbstractActNet
    protected h getReq() {
        return c.b();
    }

    @Override // com.airbiquity.hap.AbstractActNet
    protected void onSuccess(i iVar) {
        if (200 == iVar.f360a) {
            try {
                c.b(iVar);
                moveOn();
            } catch (Exception e) {
                Log.e(TAG, "", e);
            }
        }
    }

    @Override // com.airbiquity.hap.AbstractActNet
    protected void moveOn() {
        startActivity(new Intent(this, (Class<?>) ActSplash2.class));
        finish();
    }
}
