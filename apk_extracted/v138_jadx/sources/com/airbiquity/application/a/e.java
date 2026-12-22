package com.airbiquity.application.a;

import org.json.JSONException;
import org.json.JSONObject;

/* loaded from: classes.dex */
public class e {

    /* renamed from: a, reason: collision with root package name */
    public final String f225a;

    /* renamed from: b, reason: collision with root package name */
    public final String f226b;

    public e(String str, String str2) {
        this.f225a = str;
        this.f226b = str2;
    }

    public JSONObject a() {
        JSONObject jSONObject = new JSONObject();
        try {
            jSONObject.put("authenticationToken", this.f225a);
            jSONObject.put("mipId", this.f226b);
            return jSONObject;
        } catch (JSONException e) {
            return null;
        }
    }
}
