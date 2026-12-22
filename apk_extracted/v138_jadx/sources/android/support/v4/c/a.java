package android.support.v4.c;

import android.os.Build;
import android.os.Parcel;
import android.os.Parcelable;

/* loaded from: classes.dex */
public class a {
    public static <T> Parcelable.Creator<T> a(b<T> bVar) {
        if (Build.VERSION.SDK_INT >= 13) {
            d.a(bVar);
        }
        return new C0001a(bVar);
    }

    /* renamed from: android.support.v4.c.a$a, reason: collision with other inner class name */
    static class C0001a<T> implements Parcelable.Creator<T> {

        /* renamed from: a, reason: collision with root package name */
        final b<T> f48a;

        public C0001a(b<T> bVar) {
            this.f48a = bVar;
        }

        @Override // android.os.Parcelable.Creator
        public T createFromParcel(Parcel parcel) {
            return this.f48a.a(parcel, null);
        }

        @Override // android.os.Parcelable.Creator
        public T[] newArray(int i) {
            return this.f48a.a(i);
        }
    }
}
