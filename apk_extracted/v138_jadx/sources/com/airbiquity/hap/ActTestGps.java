package com.airbiquity.hap;

import android.os.Bundle;
import android.support.v4.a.e;
import android.util.Log;
import android.view.View;
import android.widget.TextView;
import com.nissan.nissanconnect.R;

/* loaded from: classes.dex */
public class ActTestGps extends e {
    private static final String TAG = "ActTestGps";
    private volatile StringBuffer sb;
    private TextView tvMsg;

    @Override // android.support.v4.a.e, android.app.Activity
    protected void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        setContentView(R.layout.act_test_gps);
        this.tvMsg = (TextView) findViewById(R.id.tvMsg);
        this.sb = new StringBuffer();
    }

    public void btnGetFix(View view) {
        new Thread(new Runnable() { // from class: com.airbiquity.hap.ActTestGps.1
            @Override // java.lang.Runnable
            public void run() {
                String locToString = UtilUi.locToString(A.getLocation());
                Log.i(ActTestGps.TAG, locToString);
                ActTestGps.this.sb.append(locToString);
                ActTestGps.this.runOnUiThread(new Runnable() { // from class: com.airbiquity.hap.ActTestGps.1.1
                    @Override // java.lang.Runnable
                    public void run() {
                        ActTestGps.this.tvMsg.setText("" + ((Object) ActTestGps.this.sb));
                    }
                });
            }
        }).start();
    }

    public void btnClear(View view) {
        this.sb.delete(0, this.sb.length());
        this.tvMsg.setText("" + ((Object) this.sb));
    }
}
