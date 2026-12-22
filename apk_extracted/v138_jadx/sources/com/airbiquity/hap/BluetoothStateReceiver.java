package com.airbiquity.hap;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import com.airbiquity.b.a.a.a;

/* loaded from: classes.dex */
public class BluetoothStateReceiver extends BroadcastReceiver {
    private static final String TAG = "BluetoothStateReceiver";

    @Override // android.content.BroadcastReceiver
    public void onReceive(Context context, Intent intent) {
        Bundle extras = intent.getExtras();
        if (extras != null) {
            int i = extras.getInt("android.bluetooth.adapter.extra.STATE");
            Log.d(TAG, "BT state=" + i);
            switch (i) {
                case 10:
                    a.b();
                    break;
                case 12:
                    if (P.getMipId() != "") {
                        context.startService(new Intent(context, (Class<?>) HapService.class));
                        break;
                    }
                    break;
            }
        }
    }
}
