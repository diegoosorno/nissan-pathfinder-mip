package com.airbiquity.hap;

import android.content.pm.PackageManager;
import android.os.Bundle;
import android.support.v4.a.e;
import android.util.Log;
import android.widget.TextView;
import com.nissan.nissanconnect.R;

/* loaded from: classes.dex */
public class ActAbout extends e {
    private static final String TAG = ActAbout.class.getSimpleName();

    @Override // android.support.v4.a.e, android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        setContentView(R.layout.act_about);
        try {
            ((TextView) findViewById(R.id.tvVer)).setText(getPackageManager().getPackageInfo(getPackageName(), 0).versionName);
        } catch (PackageManager.NameNotFoundException e) {
            Log.v(TAG, "", e);
        }
    }
}
