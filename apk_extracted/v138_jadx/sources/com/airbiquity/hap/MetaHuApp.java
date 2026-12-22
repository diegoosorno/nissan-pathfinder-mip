package com.airbiquity.hap;

import com.airbiquity.h.d;
import java.util.ArrayList;
import org.json.JSONArray;
import org.json.JSONObject;

/* loaded from: classes.dex */
public class MetaHuApp implements Comparable<MetaHuApp> {
    public static final String ID_ACTION = "action";
    public static final String ID_APP_DOWN_URL = "applicationDownloadURI";
    public static final String ID_APP_NAME = "appName";
    public static final String ID_APP_VER = "appVersion";
    public static final String ID_CRC = "crc";
    public static final String ID_HAS_NOMADIC = "handsetAppProvided";
    public static final String ID_ICON_DOWN_URL = "applicationIconDownloadURI";
    public static final String ID_TYPE = "type";
    public static final String KEY_META = "MetaHuApp.key";
    public final String action;
    public final long crc;
    public final boolean hasNomadic;
    private final JSONObject j;
    public final String name;
    public final String type;
    public final String urlDownApp;
    public final String urlDownIcon;
    public final String ver;

    public MetaHuApp(JSONObject jSONObject) {
        this.j = jSONObject;
        this.name = d.a(this.j, "appName", "");
        this.ver = d.a(this.j, ID_APP_VER, "");
        this.urlDownApp = d.a(this.j, ID_APP_DOWN_URL, "");
        this.urlDownIcon = d.a(this.j, ID_ICON_DOWN_URL, "");
        this.crc = d.a(this.j, ID_CRC, 0L);
        this.type = d.a(this.j, ID_TYPE, "");
        this.action = d.a(this.j, ID_ACTION, "");
        this.hasNomadic = d.a(this.j, ID_HAS_NOMADIC, false);
    }

    public String asString() {
        return this.j.toString();
    }

    public static MetaHuApp valueOf(String str) {
        return new MetaHuApp(new JSONObject(str));
    }

    public static ArrayList<MetaHuApp> parseList(String str) {
        JSONArray jSONArray = new JSONObject(str).getJSONArray("appList");
        ArrayList<MetaHuApp> arrayList = new ArrayList<>(jSONArray.length());
        for (int i = 0; i < jSONArray.length(); i++) {
            arrayList.add(new MetaHuApp(jSONArray.getJSONObject(i)));
        }
        return arrayList;
    }

    @Override // java.lang.Comparable
    public int compareTo(MetaHuApp metaHuApp) {
        return this.name.compareTo(metaHuApp.name);
    }

    public String toString() {
        return this.name;
    }
}
