package com.airbiquity.hap;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import com.airbiquity.h.h;
import com.airbiquity.h.i;
import com.airbiquity.h.m;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/* loaded from: classes.dex */
public class ActGetAvailblSubs extends AbstractActNet {
    private static final String TAG = "ActGetAvailblSubs";
    private int idCar;

    @Override // com.airbiquity.hap.AbstractActNet, android.support.v4.a.e, android.app.Activity
    protected void onCreate(Bundle bundle) {
        Bundle extras = getIntent().getExtras();
        if (extras != null) {
            this.idCar = extras.getInt("DbCars.KEY_CAR_ID");
        }
        super.onCreate(bundle);
    }

    @Override // com.airbiquity.hap.AbstractActNet
    protected boolean isCompleted() {
        return false;
    }

    @Override // com.airbiquity.hap.AbstractActNet
    protected h getReq() {
        return new h(m.a(this.idCar), (String) null);
    }

    @Override // com.airbiquity.hap.AbstractActNet
    protected void onSuccess(i iVar) {
        try {
            JSONObject jSONObject = new JSONObject(new String(iVar.f361b));
            JSONArray jSONArray = jSONObject.getJSONArray("renewableSubscriptions");
            JSONArray jSONArray2 = jSONObject.getJSONArray("addableSubscriptions");
            Log.e(TAG, "" + jSONArray);
            Log.e(TAG, "" + jSONArray2);
            moveOn();
        } catch (JSONException e) {
            Log.e(TAG, "", e);
            A.toast("Error parsing response: " + e.toString());
            finish();
        }
    }

    @Override // com.airbiquity.hap.AbstractActNet
    protected void moveOn() {
        Intent intent = new Intent(this, (Class<?>) ActCarSubs.class);
        intent.putExtra("DbCars.KEY_CAR_ID", this.idCar);
        startActivity(intent);
        finish();
    }
}
