package com.airbiquity.h;

import android.util.Log;
import com.airbiquity.hap.A;
import com.airbiquity.hap.P;
import org.json.JSONArray;
import org.json.JSONObject;

/* loaded from: classes.dex */
public class f {
    public static void a(String str) {
        JSONArray jSONArray = new JSONObject(str).getJSONArray("appStartUpInfoList");
        A.a().knownNomadicApps.clear();
        A.a().knownNomadicApps.put("com.airbiquity.hap.test.Marco", "com.airbiquity.hap.test");
        for (int i = 0; i < jSONArray.length(); i++) {
            JSONObject jSONObject = jSONArray.getJSONObject(i);
            String optString = jSONObject.optString("appName");
            String optString2 = jSONObject.optString("startUpCommand");
            String optString3 = jSONObject.optString("mipVersion");
            A.a().knownNomadicApps.put(optString, optString2);
            if (P.getS(optString, 6).length() == 0) {
                P.setS(optString, optString3, 6);
            }
        }
        Log.d("JsonUtil", "appMapping size = " + A.a().knownNomadicApps.size());
    }
}
