package com.airbiquity.hap;

import android.content.Intent;
import android.os.Bundle;
import android.support.v4.a.e;
import android.view.View;
import android.widget.Button;
import com.nissan.nissanconnect.R;

/* loaded from: classes.dex */
public class ActGuestIntro extends e {
    @Override // android.support.v4.a.e, android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        setContentView(R.layout.act_guest_intro);
        ((Button) findViewById(R.id.btnNext)).setTypeface(A.a().fontNorm);
    }

    public void btnNext(View view) {
        startActivity(new Intent(this, (Class<?>) ActCheckHuConGest.class));
        finish();
    }
}
