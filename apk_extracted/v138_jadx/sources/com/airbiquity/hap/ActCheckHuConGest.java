package com.airbiquity.hap;

import android.content.Intent;
import android.os.Bundle;
import android.support.v4.a.e;
import android.view.View;
import android.widget.Button;
import com.nissan.nissanconnect.R;

/* loaded from: classes.dex */
public class ActCheckHuConGest extends e {
    @Override // android.support.v4.a.e, android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        setContentView(R.layout.act_check_hu_con_guest);
        ((Button) findViewById(R.id.btnOk)).setTypeface(A.a().fontNorm);
    }

    @Override // android.support.v4.a.e, android.app.Activity
    protected void onResume() {
        super.onResume();
        check();
    }

    private void check() {
        MetaHuInfo metaHuInfo = A.a().curHuInfo;
        if (metaHuInfo == null || metaHuInfo.sn.length() < 1 || !A.a().isLogHuConnected()) {
            A.toast(R.string.pleaseConnectToHuShortGuesst);
        } else {
            startActivity(new Intent(this, (Class<?>) ActHome.class));
            finish();
        }
    }

    public void btnOk(View view) {
        check();
    }
}
