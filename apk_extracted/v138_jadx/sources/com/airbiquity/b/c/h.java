package com.airbiquity.b.c;

import android.util.Base64;
import com.airbiquity.hap.A;
import org.json.JSONException;
import org.json.JSONObject;

/* loaded from: classes.dex */
public class h extends Thread {

    /* renamed from: a, reason: collision with root package name */
    private boolean f262a = true;

    @Override // java.lang.Thread, java.lang.Runnable
    public void run() {
        while (this.f262a) {
            try {
                com.airbiquity.application.manager.a take = A.a().qLongPolling.take();
                if (take != null && take.a()) {
                    if (take.f227a.equals("hap")) {
                        a(take);
                    } else {
                        String str = take.d;
                        String str2 = new String(take.c);
                        int b2 = b.a().b();
                        if (take.d.indexOf("image/") != -1) {
                            String str3 = "hap://" + b2;
                            f.imageMap.put(str3, take.c);
                            b(b2, take.f227a, "base64", str3);
                        } else if (take.d.equalsIgnoreCase("application/octet-stream")) {
                            f.messageMap.put(Integer.valueOf(b2), Base64.encodeToString(take.c, 2));
                            a(b2, take.f227a, "base64", take.d);
                        } else {
                            f.messageMap.put(Integer.valueOf(b2), str2);
                            a(b2, take.f227a, str, take.d);
                        }
                    }
                }
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        }
    }

    /* JADX WARN: Code restructure failed: missing block: B:24:0x0097, code lost:
    
        if (r3.equals("handsetProfileUpdate") == false) goto L19;
     */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct add '--show-bad-code' argument
    */
    private void a(com.airbiquity.application.manager.a r6) {
        /*
            r5 = this;
            r0 = 1
            r1 = 0
            org.json.JSONObject r2 = new org.json.JSONObject     // Catch: org.json.JSONException -> L9b
            java.lang.String r3 = new java.lang.String     // Catch: org.json.JSONException -> L9b
            byte[] r4 = r6.c     // Catch: org.json.JSONException -> L9b
            r3.<init>(r4)     // Catch: org.json.JSONException -> L9b
            r2.<init>(r3)     // Catch: org.json.JSONException -> L9b
            java.lang.String r3 = "event"
            java.lang.String r4 = ""
            java.lang.String r3 = r2.optString(r3, r4)     // Catch: org.json.JSONException -> L9b
            java.lang.String r4 = "vehicleActivation"
            boolean r4 = r3.equals(r4)     // Catch: org.json.JSONException -> L9b
            if (r4 == 0) goto L91
            java.lang.String r3 = "result"
            java.lang.String r4 = ""
            java.lang.String r2 = r2.optString(r3, r4)     // Catch: org.json.JSONException -> L9b
            java.lang.String r3 = "success"
            boolean r3 = r2.equals(r3)     // Catch: org.json.JSONException -> L9b
            if (r3 == 0) goto L87
        L2e:
            if (r0 == 0) goto L86
            java.lang.String r0 = "A.KEY_DA_HU_INFO"
            java.lang.String r0 = com.airbiquity.hap.P.getS(r0)     // Catch: org.json.JSONException -> L9b
            java.lang.String r1 = "PanLongPollingWorker"
            java.lang.StringBuilder r2 = new java.lang.StringBuilder     // Catch: org.json.JSONException -> L9b
            r2.<init>()     // Catch: org.json.JSONException -> L9b
            java.lang.String r3 = "huInfo = "
            java.lang.StringBuilder r2 = r2.append(r3)     // Catch: org.json.JSONException -> L9b
            java.lang.StringBuilder r2 = r2.append(r0)     // Catch: org.json.JSONException -> L9b
            java.lang.String r2 = r2.toString()     // Catch: org.json.JSONException -> L9b
            android.util.Log.d(r1, r2)     // Catch: org.json.JSONException -> L9b
            java.lang.String r1 = "PanLongPollingWorker"
            java.lang.StringBuilder r2 = new java.lang.StringBuilder     // Catch: org.json.JSONException -> L9b
            r2.<init>()     // Catch: org.json.JSONException -> L9b
            java.lang.String r3 = "isPanHuJustConnected = "
            java.lang.StringBuilder r2 = r2.append(r3)     // Catch: org.json.JSONException -> L9b
            com.airbiquity.hap.A r3 = com.airbiquity.hap.A.a()     // Catch: org.json.JSONException -> L9b
            boolean r3 = r3.isPanHuJustConnected     // Catch: org.json.JSONException -> L9b
            java.lang.StringBuilder r2 = r2.append(r3)     // Catch: org.json.JSONException -> L9b
            java.lang.String r2 = r2.toString()     // Catch: org.json.JSONException -> L9b
            android.util.Log.d(r1, r2)     // Catch: org.json.JSONException -> L9b
            if (r0 == 0) goto L86
            java.lang.String r1 = ""
            boolean r1 = r1.equals(r0)     // Catch: org.json.JSONException -> L9b
            if (r1 != 0) goto L86
            com.airbiquity.f.c.c r1 = new com.airbiquity.f.c.c     // Catch: org.json.JSONException -> L9b
            r1.<init>(r0)     // Catch: org.json.JSONException -> L9b
            com.airbiquity.hap.A r0 = com.airbiquity.hap.A.a()     // Catch: org.json.JSONException -> L9b
            com.airbiquity.b.c.f r0 = r0.panAppManager     // Catch: org.json.JSONException -> L9b
            java.util.concurrent.ExecutorService r0 = r0.threadPool     // Catch: org.json.JSONException -> L9b
            r0.execute(r1)     // Catch: org.json.JSONException -> L9b
        L86:
            return
        L87:
            java.lang.String r0 = "failure"
            boolean r0 = r2.equals(r0)     // Catch: org.json.JSONException -> L9b
            if (r0 == 0) goto L99
            r0 = r1
            goto L2e
        L91:
            java.lang.String r2 = "handsetProfileUpdate"
            boolean r2 = r3.equals(r2)     // Catch: org.json.JSONException -> L9b
            if (r2 != 0) goto L2e
        L99:
            r0 = r1
            goto L2e
        L9b:
            r0 = move-exception
            r0.printStackTrace()
            goto L86
        */
        throw new UnsupportedOperationException("Method not decompiled: com.airbiquity.b.c.h.a(com.airbiquity.application.manager.a):void");
    }

    private void a(int i, String str, String str2, String str3) {
        JSONObject jSONObject = new JSONObject();
        try {
            jSONObject.put("name", "APP_MESSAGE");
            JSONObject jSONObject2 = new JSONObject();
            jSONObject2.put("sequenceNumber", i);
            jSONObject2.put("appName", str);
            jSONObject2.put("transferEncoding", str2);
            jSONObject2.put("contentType", str3);
            jSONObject.put("data", jSONObject2);
        } catch (JSONException e) {
            e.printStackTrace();
        }
        A.a().sendPanAppManagerJsNotification("javascript:onNotification(" + jSONObject.toString() + ")");
    }

    private void b(int i, String str, String str2, String str3) {
        JSONObject jSONObject = new JSONObject();
        try {
            jSONObject.put("name", "APP_IMAGE");
            JSONObject jSONObject2 = new JSONObject();
            jSONObject2.put("sequenceNumber", i);
            jSONObject2.put("appName", str);
            jSONObject2.put("contentType", str2);
            jSONObject2.put("path", str3);
            jSONObject.put("data", jSONObject2);
        } catch (JSONException e) {
            e.printStackTrace();
        }
        A.a().sendPanAppManagerJsNotification("javascript:onNotification(" + jSONObject.toString() + ")");
    }

    public void a(boolean z) {
        interrupt();
        this.f262a = z;
    }
}
