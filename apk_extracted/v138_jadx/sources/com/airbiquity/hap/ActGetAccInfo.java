package com.airbiquity.hap;

import android.util.Log;
import com.airbiquity.h.h;
import com.airbiquity.h.i;
import com.airbiquity.h.m;
import org.json.JSONException;
import org.json.JSONObject;

/* loaded from: classes.dex */
public class ActGetAccInfo extends AbstractActNet {
    private static final String TAG = "ActGetAccInfo";

    @Override // com.airbiquity.hap.AbstractActNet
    protected boolean isCompleted() {
        return !P.isUserNorm();
    }

    @Override // com.airbiquity.hap.AbstractActNet
    protected h getReq() {
        return new h(m.p(), (String) null);
    }

    @Override // com.airbiquity.hap.AbstractActNet
    protected void onSuccess(i iVar) {
        try {
            JSONObject jSONObject = new JSONObject(new String(iVar.f361b));
            P.setS(P.KEY_USER_ID, jSONObject.optString("email"));
            P.setS(P.KEY_USER_NAME_FIRST, jSONObject.optString("firstName"));
            P.setS(P.KEY_USER_NAME_LAST, jSONObject.optString("lastName"));
            moveOn();
        } catch (JSONException e) {
            Log.e(TAG, "", e);
            A.toast("Error parsing response: " + e.toString());
        }
        finish();
    }
}
