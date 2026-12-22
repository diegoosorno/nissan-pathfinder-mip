package com.airbiquity.hap;

import android.content.Intent;
import android.os.Bundle;
import android.support.v4.a.e;
import android.view.View;
import android.widget.Button;
import com.nissan.nissanconnect.R;

/* loaded from: classes.dex */
public class ActCarExtras extends e {
    @Override // android.support.v4.a.e, android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        setContentView(R.layout.act_car_extras);
        Button button = (Button) findViewById(R.id.btnParkedCar);
        Button button2 = (Button) findViewById(R.id.btnTirePressure);
        button.setTypeface(A.a().fontNorm);
        button2.setTypeface(A.a().fontNorm);
    }

    public void btnParkedCar(View view) {
        startActivity(new Intent(this, (Class<?>) ActCarLocation.class));
    }

    public void btnTirePressure(View view) {
        startActivity(new Intent(this, (Class<?>) ActTirePressure.class));
    }
}
