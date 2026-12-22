package com.airbiquity.hap;

import android.content.Intent;
import android.os.Bundle;
import android.support.v4.a.e;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import com.nissan.nissanconnect.R;

/* loaded from: classes.dex */
public class ActPleasePair extends e {
    public static final int REQ_FILL_ADD_CAR = 10;
    public static final int REQ_SHOW_MSG = 20;

    @Override // android.support.v4.a.e, android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        setContentView(R.layout.act_please_pair);
        ((Button) findViewById(R.id.btnOk)).setTypeface(A.a().fontNorm);
        ((TextView) findViewById(R.id.tvMsg)).setTypeface(A.a().fontNorm);
        if (P.isCountryLinkAway()) {
            startActivity(new Intent(this, (Class<?>) ActLinkawayAddCar.class));
            finish();
        } else if (!P.isCountryFactoryFeed() || A.a().isLogHuConnected()) {
            next();
        }
    }

    @Override // android.support.v4.a.e, android.app.Activity
    protected void onResume() {
        if (A.a().isLogHuConnected()) {
            finish();
        }
        super.onResume();
    }

    public void btnOk(View view) {
        next();
    }

    private void next() {
        startActivityForResult(new Intent(this, (Class<?>) ActFillAddCar.class), 10);
    }

    @Override // android.support.v4.a.e, android.app.Activity
    protected void onActivityResult(int i, int i2, Intent intent) {
        if (10 == i && -1 == i2) {
            String string = getString(R.string.carAdded);
            Intent intent2 = new Intent(this, (Class<?>) ActMsg.class);
            intent2.putExtra(A.KEY_MSG, string);
            startActivityForResult(intent2, 20);
        }
        if (20 == i) {
            startActivity(new Intent(this, (Class<?>) ActGetCarList.class));
            setResult(-1);
            finish();
        }
    }
}
