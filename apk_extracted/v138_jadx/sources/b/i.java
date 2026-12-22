package b;

/* loaded from: classes.dex */
public class i {

    /* renamed from: a, reason: collision with root package name */
    private float[] f114a = new float[42];

    public void a(float[] fArr, float[] fArr2, int i) {
        int i2 = 0;
        int i3 = i / 2;
        for (int i4 = 0; i4 < (i3 * 4) + 2; i4++) {
            this.f114a[i4] = 0.0f;
        }
        float f = 1.0f;
        float f2 = 1.0f;
        int i5 = 0;
        while (true) {
            int i6 = i5;
            if (i6 <= i) {
                int i7 = 0;
                int i8 = 0;
                float f3 = f;
                while (i8 < i3) {
                    int i9 = i8 * 4;
                    int i10 = i9 + 1;
                    int i11 = i10 + 1;
                    i2 = i11 + 1;
                    float f4 = this.f114a[i10] + (f3 - ((2.0f * fArr[i7]) * this.f114a[i9]));
                    float f5 = (f2 - ((2.0f * fArr[i7 + 1]) * this.f114a[i11])) + this.f114a[i2];
                    this.f114a[i10] = this.f114a[i9];
                    this.f114a[i2] = this.f114a[i11];
                    this.f114a[i9] = f3;
                    this.f114a[i11] = f2;
                    i7 += 2;
                    f3 = f4;
                    i8++;
                    f2 = f5;
                }
                fArr2[i6] = (this.f114a[i2 + 1] + f3 + (f2 - this.f114a[i2 + 2])) * 0.5f;
                this.f114a[i2 + 1] = f3;
                this.f114a[i2 + 2] = f2;
                f = 0.0f;
                f2 = 0.0f;
                i5 = i6 + 1;
            } else {
                return;
            }
        }
    }

    public static void a(float[] fArr, int i, float f) {
        if (fArr[0] < f) {
            fArr[0] = f;
        }
        if (fArr[i - 1] > 3.1415927f - f) {
            fArr[i - 1] = 3.1415927f - f;
        }
        for (int i2 = 1; i2 < i - 1; i2++) {
            if (fArr[i2] < fArr[i2 - 1] + f) {
                fArr[i2] = fArr[i2 - 1] + f;
            }
            if (fArr[i2] > fArr[i2 + 1] - f) {
                fArr[i2] = 0.5f * ((fArr[i2] + fArr[i2 + 1]) - f);
            }
        }
    }
}
