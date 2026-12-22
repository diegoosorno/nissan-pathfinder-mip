package com.airbiquity.hap;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/* loaded from: classes.dex */
public class NetworkStateReceiver extends BroadcastReceiver {
    private static StateListenerNet l;

    @Override // android.content.BroadcastReceiver
    public void onReceive(Context context, Intent intent) {
        if (l != null) {
            l.conStateChanged();
        }
    }

    public static void setListener(StateListenerNet stateListenerNet) {
        l = stateListenerNet;
    }
}
