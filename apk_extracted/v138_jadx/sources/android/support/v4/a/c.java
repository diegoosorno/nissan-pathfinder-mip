package android.support.v4.a;

import android.os.Parcel;
import android.os.Parcelable;
import android.support.v4.a.b;
import android.text.TextUtils;
import android.util.Log;
import java.util.ArrayList;

/* loaded from: classes.dex */
final class c implements Parcelable {
    public static final Parcelable.Creator<c> CREATOR = new Parcelable.Creator<c>() { // from class: android.support.v4.a.c.1
        @Override // android.os.Parcelable.Creator
        /* renamed from: a, reason: merged with bridge method [inline-methods] */
        public c createFromParcel(Parcel parcel) {
            return new c(parcel);
        }

        @Override // android.os.Parcelable.Creator
        /* renamed from: a, reason: merged with bridge method [inline-methods] */
        public c[] newArray(int i) {
            return new c[i];
        }
    };

    /* renamed from: a, reason: collision with root package name */
    final int[] f24a;

    /* renamed from: b, reason: collision with root package name */
    final int f25b;
    final int c;
    final String d;
    final int e;
    final int f;
    final CharSequence g;
    final int h;
    final CharSequence i;

    public c(h hVar, b bVar) {
        int i = 0;
        for (b.a aVar = bVar.f21b; aVar != null; aVar = aVar.f22a) {
            if (aVar.i != null) {
                i += aVar.i.size();
            }
        }
        this.f24a = new int[i + (bVar.d * 7)];
        if (!bVar.k) {
            throw new IllegalStateException("Not on back stack");
        }
        int i2 = 0;
        for (b.a aVar2 = bVar.f21b; aVar2 != null; aVar2 = aVar2.f22a) {
            int i3 = i2 + 1;
            this.f24a[i2] = aVar2.c;
            int i4 = i3 + 1;
            this.f24a[i3] = aVar2.d != null ? aVar2.d.mIndex : -1;
            int i5 = i4 + 1;
            this.f24a[i4] = aVar2.e;
            int i6 = i5 + 1;
            this.f24a[i5] = aVar2.f;
            int i7 = i6 + 1;
            this.f24a[i6] = aVar2.g;
            int i8 = i7 + 1;
            this.f24a[i7] = aVar2.h;
            if (aVar2.i != null) {
                int size = aVar2.i.size();
                int i9 = i8 + 1;
                this.f24a[i8] = size;
                int i10 = 0;
                while (i10 < size) {
                    this.f24a[i9] = aVar2.i.get(i10).mIndex;
                    i10++;
                    i9++;
                }
                i2 = i9;
            } else {
                i2 = i8 + 1;
                this.f24a[i8] = 0;
            }
        }
        this.f25b = bVar.i;
        this.c = bVar.j;
        this.d = bVar.m;
        this.e = bVar.o;
        this.f = bVar.p;
        this.g = bVar.q;
        this.h = bVar.r;
        this.i = bVar.s;
    }

    public c(Parcel parcel) {
        this.f24a = parcel.createIntArray();
        this.f25b = parcel.readInt();
        this.c = parcel.readInt();
        this.d = parcel.readString();
        this.e = parcel.readInt();
        this.f = parcel.readInt();
        this.g = (CharSequence) TextUtils.CHAR_SEQUENCE_CREATOR.createFromParcel(parcel);
        this.h = parcel.readInt();
        this.i = (CharSequence) TextUtils.CHAR_SEQUENCE_CREATOR.createFromParcel(parcel);
    }

    public b a(h hVar) {
        b bVar = new b(hVar);
        int i = 0;
        int i2 = 0;
        while (i2 < this.f24a.length) {
            b.a aVar = new b.a();
            int i3 = i2 + 1;
            aVar.c = this.f24a[i2];
            if (h.f33a) {
                Log.v("FragmentManager", "Instantiate " + bVar + " op #" + i + " base fragment #" + this.f24a[i3]);
            }
            int i4 = i3 + 1;
            int i5 = this.f24a[i3];
            if (i5 >= 0) {
                aVar.d = hVar.f.get(i5);
            } else {
                aVar.d = null;
            }
            int i6 = i4 + 1;
            aVar.e = this.f24a[i4];
            int i7 = i6 + 1;
            aVar.f = this.f24a[i6];
            int i8 = i7 + 1;
            aVar.g = this.f24a[i7];
            int i9 = i8 + 1;
            aVar.h = this.f24a[i8];
            int i10 = i9 + 1;
            int i11 = this.f24a[i9];
            if (i11 > 0) {
                aVar.i = new ArrayList<>(i11);
                int i12 = 0;
                while (i12 < i11) {
                    if (h.f33a) {
                        Log.v("FragmentManager", "Instantiate " + bVar + " set remove fragment #" + this.f24a[i10]);
                    }
                    aVar.i.add(hVar.f.get(this.f24a[i10]));
                    i12++;
                    i10++;
                }
            }
            bVar.a(aVar);
            i++;
            i2 = i10;
        }
        bVar.i = this.f25b;
        bVar.j = this.c;
        bVar.m = this.d;
        bVar.o = this.e;
        bVar.k = true;
        bVar.p = this.f;
        bVar.q = this.g;
        bVar.r = this.h;
        bVar.s = this.i;
        bVar.a(1);
        return bVar;
    }

    @Override // android.os.Parcelable
    public int describeContents() {
        return 0;
    }

    @Override // android.os.Parcelable
    public void writeToParcel(Parcel parcel, int i) {
        parcel.writeIntArray(this.f24a);
        parcel.writeInt(this.f25b);
        parcel.writeInt(this.c);
        parcel.writeString(this.d);
        parcel.writeInt(this.e);
        parcel.writeInt(this.f);
        TextUtils.writeToParcel(this.g, parcel, 0);
        parcel.writeInt(this.h);
        TextUtils.writeToParcel(this.i, parcel, 0);
    }
}
