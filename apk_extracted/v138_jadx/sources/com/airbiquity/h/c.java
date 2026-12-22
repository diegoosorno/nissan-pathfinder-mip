package com.airbiquity.h;

import android.util.Log;
import com.airbiquity.hap.P;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import javax.net.ssl.HttpsURLConnection;
import javax.net.ssl.SSLContext;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/* loaded from: classes.dex */
public class c {
    public static HttpURLConnection a(URL url) {
        String protocol = url.getProtocol();
        if ("http".equals(protocol)) {
            return (HttpURLConnection) url.openConnection();
        }
        if (!"https".equals(protocol)) {
            throw new IOException("Unsuported protocol: " + protocol);
        }
        com.airbiquity.g.a.a().a(com.airbiquity.g.c.a(url.toString()));
        com.airbiquity.g.a.a().b("1");
        SSLContext sSLContext = SSLContext.getInstance("TLS");
        sSLContext.init(null, com.airbiquity.g.b.b().c(), null);
        HttpsURLConnection httpsURLConnection = (HttpsURLConnection) url.openConnection();
        if (!com.airbiquity.g.d.b(com.airbiquity.g.d.a(url.toString()))) {
            httpsURLConnection.setSSLSocketFactory(sSLContext.getSocketFactory());
        }
        httpsURLConnection.setRequestProperty("Access-Key-Id", "A1r619u1ty!");
        httpsURLConnection.setRequestProperty("App-Token", com.airbiquity.g.a.a().b());
        return httpsURLConnection;
    }

    public static h a() {
        return new h(m.b(), e.a(P.getUserId(), P.getUserPw()), b.f356a);
    }

    public static h b() {
        return new h(m.x(), (String) null, b.f356a);
    }

    public static void a(i iVar) {
        JSONObject jSONObject = new JSONObject(new String(iVar.f361b));
        String optString = jSONObject.optString("mipId", "");
        String optString2 = jSONObject.optString("authToken", "");
        int optInt = jSONObject.optInt("accountTypeId", 0);
        boolean optBoolean = jSONObject.optBoolean("emailSupported", false);
        JSONArray optJSONArray = jSONObject.optJSONArray("roles");
        P.setI(P.KEY_ACC_TYPE, optInt);
        P.setLoginInfo(optString, optString2);
        a(optJSONArray);
        P.setB(P.KEY_COUNTRY_SUPPORT_EMAIL, optBoolean);
    }

    public static void b(i iVar) {
        P.setL(P.KEY_TIME_DIFF, Long.parseLong(new JSONObject(new String(iVar.f361b)).optString("time")) - System.currentTimeMillis());
    }

    private static void a(JSONArray jSONArray) {
        P.setB(P.KEY_CAN_BUY_SUB, false);
        if (jSONArray != null) {
            for (int i = 0; i < jSONArray.length(); i++) {
                JSONArray optJSONArray = jSONArray.getJSONObject(i).optJSONArray("permissions");
                for (int i2 = 0; i2 < optJSONArray.length(); i2++) {
                    if ("PAY_FOR_SUB".equals(optJSONArray.getJSONObject(i2).getString("resourceType"))) {
                        return;
                    }
                }
            }
        }
    }

    public static i a(h hVar) {
        i b2 = b(hVar);
        if (401 == b2.f360a) {
            try {
                b(b(b()));
                a(b(a()));
            } catch (JSONException e) {
                Log.e("HttpUtil", "", e);
            }
            return b(new h(hVar.f358a, hVar.f359b));
        }
        return b2;
    }

    /* JADX WARN: Removed duplicated region for block: B:52:0x00ac  */
    /* JADX WARN: Removed duplicated region for block: B:54:0x00a7 A[EXC_TOP_SPLITTER, SYNTHETIC] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct add '--show-bad-code' argument
    */
    private static com.airbiquity.h.i b(com.airbiquity.h.h r6) {
        /*
            Method dump skipped, instructions count: 235
            To view this dump add '--comments-level debug' option
        */
        throw new UnsupportedOperationException("Method not decompiled: com.airbiquity.h.c.b(com.airbiquity.h.h):com.airbiquity.h.i");
    }

    private static byte[] a(InputStream inputStream) {
        if (inputStream == null) {
            return new byte[0];
        }
        byte[] bArr = new byte[16384];
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        while (true) {
            int read = inputStream.read(bArr, 0, 16384);
            if (-1 != read) {
                byteArrayOutputStream.write(bArr, 0, read);
            } else {
                byte[] byteArray = byteArrayOutputStream.toByteArray();
                byteArrayOutputStream.close();
                return byteArray;
            }
        }
    }
}
