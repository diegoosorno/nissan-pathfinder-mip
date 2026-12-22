package com.a.a.b.a;

/* loaded from: classes.dex */
final class b {

    /* renamed from: a, reason: collision with root package name */
    private final a f139a;

    /* renamed from: b, reason: collision with root package name */
    private final int[] f140b;

    b(a aVar, int[] iArr) {
        int i = 1;
        if (iArr.length == 0) {
            throw new IllegalArgumentException();
        }
        this.f139a = aVar;
        int length = iArr.length;
        if (length > 1 && iArr[0] == 0) {
            while (i < length && iArr[i] == 0) {
                i++;
            }
            if (i == length) {
                this.f140b = aVar.a().f140b;
                return;
            } else {
                this.f140b = new int[length - i];
                System.arraycopy(iArr, i, this.f140b, 0, this.f140b.length);
                return;
            }
        }
        this.f140b = iArr;
    }

    int[] a() {
        return this.f140b;
    }

    int b() {
        return this.f140b.length - 1;
    }

    boolean c() {
        return this.f140b[0] == 0;
    }

    int a(int i) {
        return this.f140b[(this.f140b.length - 1) - i];
    }

    b a(b bVar) {
        if (!this.f139a.equals(bVar.f139a)) {
            throw new IllegalArgumentException("GenericGFPolys do not have same GenericGF field");
        }
        if (!c()) {
            if (bVar.c()) {
                return this;
            }
            int[] iArr = this.f140b;
            int[] iArr2 = bVar.f140b;
            if (iArr.length <= iArr2.length) {
                iArr2 = iArr;
                iArr = iArr2;
            }
            int[] iArr3 = new int[iArr.length];
            int length = iArr.length - iArr2.length;
            System.arraycopy(iArr, 0, iArr3, 0, length);
            for (int i = length; i < iArr.length; i++) {
                iArr3[i] = a.b(iArr2[i - length], iArr[i]);
            }
            return new b(this.f139a, iArr3);
        }
        return bVar;
    }

    b b(b bVar) {
        if (!this.f139a.equals(bVar.f139a)) {
            throw new IllegalArgumentException("GenericGFPolys do not have same GenericGF field");
        }
        if (c() || bVar.c()) {
            return this.f139a.a();
        }
        int[] iArr = this.f140b;
        int length = iArr.length;
        int[] iArr2 = bVar.f140b;
        int length2 = iArr2.length;
        int[] iArr3 = new int[(length + length2) - 1];
        for (int i = 0; i < length; i++) {
            int i2 = iArr[i];
            for (int i3 = 0; i3 < length2; i3++) {
                iArr3[i + i3] = a.b(iArr3[i + i3], this.f139a.c(i2, iArr2[i3]));
            }
        }
        return new b(this.f139a, iArr3);
    }

    b a(int i, int i2) {
        if (i < 0) {
            throw new IllegalArgumentException();
        }
        if (i2 == 0) {
            return this.f139a.a();
        }
        int length = this.f140b.length;
        int[] iArr = new int[length + i];
        for (int i3 = 0; i3 < length; i3++) {
            iArr[i3] = this.f139a.c(this.f140b[i3], i2);
        }
        return new b(this.f139a, iArr);
    }

    b[] c(b bVar) {
        if (!this.f139a.equals(bVar.f139a)) {
            throw new IllegalArgumentException("GenericGFPolys do not have same GenericGF field");
        }
        if (bVar.c()) {
            throw new IllegalArgumentException("Divide by 0");
        }
        b a2 = this.f139a.a();
        int c = this.f139a.c(bVar.a(bVar.b()));
        b bVar2 = a2;
        b bVar3 = this;
        while (bVar3.b() >= bVar.b() && !bVar3.c()) {
            int b2 = bVar3.b() - bVar.b();
            int c2 = this.f139a.c(bVar3.a(bVar3.b()), c);
            b a3 = bVar.a(b2, c2);
            bVar2 = bVar2.a(this.f139a.a(b2, c2));
            bVar3 = bVar3.a(a3);
        }
        return new b[]{bVar2, bVar3};
    }

    public String toString() {
        StringBuilder sb = new StringBuilder(b() * 8);
        for (int b2 = b(); b2 >= 0; b2--) {
            int a2 = a(b2);
            if (a2 != 0) {
                if (a2 < 0) {
                    sb.append(" - ");
                    a2 = -a2;
                } else if (sb.length() > 0) {
                    sb.append(" + ");
                }
                if (b2 == 0 || a2 != 1) {
                    int b3 = this.f139a.b(a2);
                    if (b3 == 0) {
                        sb.append('1');
                    } else if (b3 == 1) {
                        sb.append('a');
                    } else {
                        sb.append("a^");
                        sb.append(b3);
                    }
                }
                if (b2 != 0) {
                    if (b2 == 1) {
                        sb.append('x');
                    } else {
                        sb.append("x^");
                        sb.append(b2);
                    }
                }
            }
        }
        return sb.toString();
    }
}
