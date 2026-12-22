package com.airbiquity.h;

import android.os.Parcel;
import android.os.Parcelable;

/* loaded from: classes.dex */
public class b implements Parcelable {
    public final String d;
    public final String e;

    /* renamed from: a, reason: collision with root package name */
    public static final b f356a = new b("Content-Type", "application/json");

    /* renamed from: b, reason: collision with root package name */
    public static final b f357b = new b("Content-Type", "application/octet-stream");
    public static final b c = new b("Content-Type", "text/plain");
    public static final Parcelable.Creator<b> CREATOR = new Parcelable.Creator<b>() { // from class: com.airbiquity.h.b.1
        @Override // android.os.Parcelable.Creator
        /* renamed from: a, reason: merged with bridge method [inline-methods] */
        public b createFromParcel(Parcel parcel) {
            return new b(parcel);
        }

        @Override // android.os.Parcelable.Creator
        /* renamed from: a, reason: merged with bridge method [inline-methods] */
        public b[] newArray(int i) {
            return new b[i];
        }
    };

    public b(String str, String str2) {
        this.d = str;
        this.e = str2;
    }

    @Override // android.os.Parcelable
    public int describeContents() {
        return 0;
    }

    @Override // android.os.Parcelable
    public void writeToParcel(Parcel parcel, int i) {
        parcel.writeString(this.d);
        parcel.writeString(this.e);
    }

    private b(Parcel parcel) {
        this.d = parcel.readString();
        this.e = parcel.readString();
    }

    public String toString() {
        return this.d + ":" + this.e;
    }
}
