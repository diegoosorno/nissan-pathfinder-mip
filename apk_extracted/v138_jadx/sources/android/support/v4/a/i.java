package android.support.v4.a;

import android.os.Parcel;
import android.os.Parcelable;

/* loaded from: classes.dex */
final class i implements Parcelable {
    public static final Parcelable.Creator<i> CREATOR = new Parcelable.Creator<i>() { // from class: android.support.v4.a.i.1
        @Override // android.os.Parcelable.Creator
        /* renamed from: a, reason: merged with bridge method [inline-methods] */
        public i createFromParcel(Parcel parcel) {
            return new i(parcel);
        }

        @Override // android.os.Parcelable.Creator
        /* renamed from: a, reason: merged with bridge method [inline-methods] */
        public i[] newArray(int i) {
            return new i[i];
        }
    };

    /* renamed from: a, reason: collision with root package name */
    k[] f38a;

    /* renamed from: b, reason: collision with root package name */
    int[] f39b;
    c[] c;

    public i() {
    }

    public i(Parcel parcel) {
        this.f38a = (k[]) parcel.createTypedArray(k.CREATOR);
        this.f39b = parcel.createIntArray();
        this.c = (c[]) parcel.createTypedArray(c.CREATOR);
    }

    @Override // android.os.Parcelable
    public int describeContents() {
        return 0;
    }

    @Override // android.os.Parcelable
    public void writeToParcel(Parcel parcel, int i) {
        parcel.writeTypedArray(this.f38a, i);
        parcel.writeIntArray(this.f39b);
        parcel.writeTypedArray(this.c, i);
    }
}
