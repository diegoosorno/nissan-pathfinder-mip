package com.airbiquity.hap;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import com.airbiquity.h.e;
import com.airbiquity.h.h;
import com.airbiquity.h.m;
import com.nissan.nissanconnect.R;

/* loaded from: classes.dex */
public class ActActivateCarRental extends Activity {
    public static final int REQ_ACTIVATE_RENTAL_CAR = 10;

    @Override // android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        MetaHuInfo metaHuInfo = A.a().lastHuInfo;
        h hVar = new h(m.t(), e.b(metaHuInfo.sn, metaHuInfo.type));
        Intent intent = new Intent(this, (Class<?>) ActPost.class);
        String string = getString(R.string.carActivated);
        intent.putExtra("NetReq.KEY_REQ", hVar);
        intent.putExtra(A.KEY_MSG, string);
        startActivityForResult(intent, 10);
    }

    @Override // android.app.Activity
    protected void onActivityResult(int i, int i2, Intent intent) {
        finish();
    }
}
