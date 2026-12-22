package com.airbiquity.application.a;

import org.json.JSONException;
import org.json.JSONObject;

/* loaded from: classes.dex */
public class b {

    /* renamed from: a, reason: collision with root package name */
    public final String f219a;

    /* renamed from: b, reason: collision with root package name */
    public final String f220b;

    public b(String str, String str2) {
        this.f219a = str;
        this.f220b = str2;
    }

    public JSONObject a() {
        JSONObject jSONObject = new JSONObject();
        try {
            jSONObject.put("clientGatewayUrl", this.f219a);
            jSONObject.put("mimicTetheringUrl", this.f220b);
            return jSONObject;
        } catch (JSONException e) {
            return null;
        }
    }
}
