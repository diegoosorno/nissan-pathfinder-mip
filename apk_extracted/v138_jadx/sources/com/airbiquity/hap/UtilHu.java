package com.airbiquity.hap;

import android.util.Log;
import com.airbiquity.application.manager.a;
import com.airbiquity.h.e;
import org.json.JSONObject;

/* loaded from: classes.dex */
public class UtilHu {
    private static final String TAG = "UtilHu";

    public static void onCarActivated(boolean z) {
        try {
            A.a().qLongPolling.put(new a("hap", 0, e.c(z ? "success" : "failure").getBytes(), "application/json"));
        } catch (InterruptedException e) {
            Log.e(TAG, "", e);
        }
    }

    public static void sendProfileSync() {
        try {
            JSONObject jSONObject = new JSONObject();
            jSONObject.put("event", "handsetProfileUpdate");
            A.a().qLongPolling.put(new a("hap", 0, jSONObject.toString().getBytes(), "application/json"));
            Log.d(TAG, "" + jSONObject);
        } catch (Exception e) {
            Log.e(TAG, "", e);
        }
    }
}
