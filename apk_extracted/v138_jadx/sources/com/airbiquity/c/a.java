package com.airbiquity.c;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.util.Log;
import com.airbiquity.hap.MetaApp;
import java.util.ArrayList;

/* loaded from: classes.dex */
public class a {

    /* renamed from: a, reason: collision with root package name */
    private static final String[] f263a = {"_id"};

    /* renamed from: b, reason: collision with root package name */
    private SQLiteDatabase f264b;
    private C0007a c;

    public a(Context context) {
        this.c = new C0007a(context);
        this.f264b = this.c.getWritableDatabase();
    }

    private ContentValues b(MetaApp metaApp) {
        ContentValues contentValues = new ContentValues();
        contentValues.put("_id", Long.valueOf(metaApp.id));
        contentValues.put("appName", metaApp.name);
        contentValues.put(MetaApp.ID_APP_NAME_DISP, metaApp.nameDisp);
        contentValues.put(MetaApp.ID_COMPANY, metaApp.company);
        contentValues.put(MetaApp.ID_APP_DOWN_URLS, metaApp.urlDownApp);
        contentValues.put(MetaApp.ID_ICON_DOWN_URL, metaApp.urlDownIcon);
        contentValues.put(MetaApp.ID_DISCRIPTION, metaApp.discript);
        contentValues.put(MetaApp.ID_TYPE, Integer.valueOf(metaApp.type));
        contentValues.put(MetaApp.ID_PACKAGE_NAME, metaApp.packageName);
        contentValues.put(MetaApp.ID_HAS_NOMADIC, Boolean.valueOf(metaApp.hasNomadic));
        contentValues.put(MetaApp.ID_NEED_LOGIN, Boolean.valueOf(metaApp.needLogin));
        contentValues.put(MetaApp.ID_IS_ON, Boolean.valueOf(metaApp.isOn));
        return contentValues;
    }

    public void a(MetaApp metaApp) {
        MetaApp b2 = b(metaApp.id);
        ContentValues b3 = b(metaApp);
        if (b2 == null) {
            this.f264b.replace("apps", null, b3);
        } else {
            this.f264b.update("apps", b3, "_id = " + metaApp.id, null);
        }
    }

    public void a(long j, boolean z) {
        int i = z ? 1 : 0;
        ContentValues contentValues = new ContentValues();
        contentValues.put(MetaApp.ID_IS_ON, Integer.valueOf(i));
        this.f264b.update("apps", contentValues, "_id = " + j, null);
    }

    public void a(long j) {
        this.f264b.delete("apps", "_id=?", new String[]{"" + j});
    }

    public Cursor a() {
        return this.f264b.query("apps", null, null, null, null, null, null);
    }

    public Cursor b() {
        return this.f264b.query("apps", null, "is_on > 0", null, null, null, null);
    }

    private Cursor c(long j) {
        return this.f264b.query("apps", null, "_id = " + j, null, null, null, null);
    }

    public ArrayList<MetaApp> c() {
        Cursor a2 = a();
        ArrayList<MetaApp> arrayList = new ArrayList<>(a2.getCount());
        while (a2.moveToNext()) {
            arrayList.add(b(a2));
        }
        a2.close();
        return arrayList;
    }

    public MetaApp b(long j) {
        Cursor c = c(j);
        MetaApp metaApp = null;
        if (c.moveToFirst()) {
            metaApp = b(c);
        }
        c.close();
        return metaApp;
    }

    public int d() {
        Cursor query = this.f264b.query("apps", f263a, null, null, null, null, null);
        int count = query.getCount();
        query.close();
        return count;
    }

    public static int a(Cursor cursor) {
        return cursor.getInt(cursor.getColumnIndex("_id"));
    }

    public static MetaApp b(Cursor cursor) {
        return new MetaApp(cursor.getLong(cursor.getColumnIndex("_id")), cursor.getString(cursor.getColumnIndex("appName")), cursor.getString(cursor.getColumnIndex(MetaApp.ID_APP_NAME_DISP)), cursor.getString(cursor.getColumnIndex(MetaApp.ID_COMPANY)), cursor.getString(cursor.getColumnIndex(MetaApp.ID_APP_DOWN_URLS)), cursor.getString(cursor.getColumnIndex(MetaApp.ID_ICON_DOWN_URL)), cursor.getString(cursor.getColumnIndex(MetaApp.ID_DISCRIPTION)), cursor.getInt(cursor.getColumnIndex(MetaApp.ID_TYPE)), cursor.getString(cursor.getColumnIndex(MetaApp.ID_PACKAGE_NAME)), cursor.getInt(cursor.getColumnIndex(MetaApp.ID_HAS_NOMADIC)) != 0, cursor.getInt(cursor.getColumnIndex(MetaApp.ID_NEED_LOGIN)) != 0, cursor.getInt(cursor.getColumnIndex(MetaApp.ID_IS_ON)) != 0);
    }

    /* renamed from: com.airbiquity.c.a$a, reason: collision with other inner class name */
    private class C0007a extends SQLiteOpenHelper {
        public C0007a(Context context) {
            super(context, "apps.db", (SQLiteDatabase.CursorFactory) null, 8);
        }

        @Override // android.database.sqlite.SQLiteOpenHelper
        public void onCreate(SQLiteDatabase sQLiteDatabase) {
            a(sQLiteDatabase);
        }

        @Override // android.database.sqlite.SQLiteOpenHelper
        public void onUpgrade(SQLiteDatabase sQLiteDatabase, int i, int i2) {
            Log.w("DbApps", "Database upgrade from old: " + i + " to: " + i2);
            sQLiteDatabase.execSQL("DROP TABLE IF EXISTS apps");
            a(sQLiteDatabase);
        }

        private void a(SQLiteDatabase sQLiteDatabase) {
            sQLiteDatabase.execSQL("CREATE TABLE apps(_id INTEGER PRIMARY KEY, appName TEXT, appDisplayName TEXT, companyName TEXT, downloadUrls TEXT, iconURL TEXT, description TEXT, subscriptionTypeId INTEGER, appStoreCommand TEXT, downloadApp INTEGER, appLogin INTEGER, is_on INTEGER)");
        }
    }
}
