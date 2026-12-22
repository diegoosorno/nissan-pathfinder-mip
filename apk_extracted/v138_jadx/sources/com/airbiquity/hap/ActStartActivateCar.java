package com.airbiquity.hap;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;

/* loaded from: classes.dex */
public class ActStartActivateCar extends Activity {
    @Override // android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        Intent intent = new Intent(this, (Class<?>) ActGetCarList.class);
        intent.putExtra(A.KEY_NEXT_CLASS, ActProcessCarList.class);
        startActivity(intent);
        finish();
    }
}
