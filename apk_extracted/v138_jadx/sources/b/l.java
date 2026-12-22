package b;

import java.lang.reflect.Array;

/* loaded from: classes.dex */
public class l extends k {

    /* renamed from: b, reason: collision with root package name */
    private int[] f116b;
    private int c;
    private int d;

    /* renamed from: a, reason: collision with root package name */
    private float[] f115a = new float[3];
    private float[][] e = (float[][]) Array.newInstance((Class<?>) Float.TYPE, 3, 128);

    public l(int[] iArr, int i, int i2) {
        this.f116b = iArr;
        this.c = i;
        this.d = i2;
    }

    @Override // b.k
    public final int a(float[] fArr, int i, int i2, float f, int i3, float[] fArr2, a aVar, int i4, int i5, float f2) {
        float f3;
        float f4;
        int b2 = aVar.b(this.d) + i2;
        int b3 = aVar.b(this.c);
        this.f115a[0] = (0.015625f * this.f116b[b3 * 3]) + 0.5f;
        this.f115a[1] = (0.015625f * this.f116b[(b3 * 3) + 1]) + 0.5f;
        this.f115a[2] = (this.f116b[(b3 * 3) + 2] * 0.015625f) + 0.5f;
        if (i4 != 0 && b2 > i5) {
            float abs = Math.abs(this.f115a[1]);
            float f5 = i4 < 4 ? f2 : 0.4f * f2;
            if (f5 > 0.95f) {
                f5 = 0.95f;
            }
            if (this.f115a[0] > 0.0f) {
                f3 = abs + this.f115a[0];
            } else {
                f3 = abs - (0.5f * this.f115a[0]);
            }
            if (this.f115a[2] > 0.0f) {
                f4 = f3 + this.f115a[2];
            } else {
                f4 = f3 - (0.5f * this.f115a[0]);
            }
            if (f4 > f5) {
                float f6 = f5 / f4;
                for (int i6 = 0; i6 < 3; i6++) {
                    float[] fArr3 = this.f115a;
                    fArr3[i6] = fArr3[i6] * f6;
                }
            }
        }
        fArr2[0] = this.f115a[0];
        fArr2[1] = this.f115a[1];
        fArr2[2] = this.f115a[2];
        int i7 = 0;
        while (true) {
            int i8 = i7;
            if (i8 >= 3) {
                break;
            }
            int i9 = (b2 + 1) - i8;
            int i10 = i3 > i9 ? i9 : i3;
            int i11 = i3 > i9 + b2 ? i9 + b2 : i3;
            for (int i12 = 0; i12 < i10; i12++) {
                this.e[i8][i12] = fArr[(i + i12) - i9];
            }
            while (i10 < i11) {
                this.e[i8][i10] = fArr[((i + i10) - i9) - b2];
                i10++;
            }
            while (i11 < i3) {
                this.e[i8][i11] = 0.0f;
                i11++;
            }
            i7 = i8 + 1;
        }
        for (int i13 = 0; i13 < i3; i13++) {
            fArr[i + i13] = (this.f115a[0] * this.e[2][i13]) + (this.f115a[1] * this.e[1][i13]) + (this.f115a[2] * this.e[0][i13]);
        }
        return b2;
    }
}
