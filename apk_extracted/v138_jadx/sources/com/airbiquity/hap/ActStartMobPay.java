package com.airbiquity.hap;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import com.airbiquity.h.e;
import com.airbiquity.h.h;
import com.airbiquity.h.i;
import com.airbiquity.h.m;
import org.json.JSONException;
import org.json.JSONObject;

/* loaded from: classes.dex */
public class ActStartMobPay extends AbstractActNet {
    public static final String KEY_PAYMENT_TYPE = "ActStartMobPay.KEY_PAYMENT_TYPE";
    public static final String KEY_SUB = "KEY_SUB";
    private static final int REQUEST_CODE_PAY = 10;
    private static final String TAG = "ActStartMobPay";
    private int idCar;
    private MetaCarSub m;

    @Override // com.airbiquity.hap.AbstractActNet, android.support.v4.a.e, android.app.Activity
    protected void onCreate(Bundle bundle) {
        Bundle extras = getIntent().getExtras();
        this.idCar = extras.getInt("DbCars.KEY_CAR_ID");
        try {
            this.m = MetaCarSub.valueOf(extras.getString(A.KEY_META_CAR_SUB));
            super.onCreate(bundle);
        } catch (JSONException e) {
            Log.e(TAG, "", e);
            A.toast("" + e);
            finish();
        }
    }

    @Override // com.airbiquity.hap.AbstractActNet
    protected h getReq() {
        return new h(m.n(), e.a(this.idCar, this.m.isAutoRenew, "PAYFLOW_SERVICE", 1 == this.m.status ? "renew" : "add"));
    }

    @Override // com.airbiquity.hap.AbstractActNet
    protected void onSuccess(i iVar) {
        try {
            JSONObject jSONObject = new JSONObject(new String(iVar.f361b));
            String string = jSONObject.getString("startPaymentUrl");
            String string2 = jSONObject.getString("completedMatchUrl");
            Intent intent = new Intent(this, (Class<?>) ActWebView.class);
            intent.putExtra(ActWebView.KEY_URL, string);
            intent.putExtra(ActWebView.KEY_DONE_STR, string2);
            startActivityForResult(intent, 10);
        } catch (JSONException e) {
            Log.e(TAG, "", e);
            A.toast("Error parsing response: " + e.toString());
            finish();
        }
    }

    @Override // android.support.v4.a.e, android.app.Activity
    protected void onActivityResult(int i, int i2, Intent intent) {
        if (i == 10) {
            setResult(i2);
            finish();
        }
    }
}
