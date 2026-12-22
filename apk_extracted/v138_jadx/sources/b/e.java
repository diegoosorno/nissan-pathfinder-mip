package b;

/* loaded from: classes.dex */
public class e {

    /* renamed from: a, reason: collision with root package name */
    private int f111a;
    private float c;

    /* renamed from: b, reason: collision with root package name */
    private float[] f112b = new float[3];
    private float[] d = new float[1024];

    public void a() {
        this.f111a = 0;
        float[] fArr = this.f112b;
        float[] fArr2 = this.f112b;
        this.f112b[2] = 0.0f;
        fArr2[1] = 0.0f;
        fArr[0] = 0.0f;
        this.c = 1.0f;
    }

    public static final void a(float f, float[] fArr, float[] fArr2, int i) {
        float f2 = 1.0f;
        for (int i2 = 0; i2 < i + 1; i2++) {
            fArr2[i2] = fArr[i2] * f2;
            f2 *= f;
        }
    }

    public static final void a(float[] fArr, int i, float[] fArr2, float[] fArr3, int i2, int i3, float[] fArr4, int i4) {
        for (int i5 = 0; i5 < i2; i5++) {
            float f = fArr[i + i5];
            fArr[i + i5] = (fArr2[0] * f) + fArr4[i4 + 0];
            float f2 = fArr[i + i5];
            for (int i6 = 0; i6 < i3 - 1; i6++) {
                fArr4[i4 + i6] = (fArr4[(i4 + i6) + 1] + (fArr2[i6 + 1] * f)) - (fArr3[i6 + 1] * f2);
            }
            fArr4[(i4 + i3) - 1] = (f * fArr2[i3]) - (f2 * fArr3[i3]);
        }
    }

    public static final void a(float[] fArr, int i, float[] fArr2, float[] fArr3, float[] fArr4, int i2, int i3, int i4, float[] fArr5, int i5) {
        for (int i6 = 0; i6 < i3; i6++) {
            float f = fArr[i + i6];
            fArr4[i2 + i6] = (fArr2[0] * f) + fArr5[0];
            float f2 = fArr4[i2 + i6];
            for (int i7 = 0; i7 < i4 - 1; i7++) {
                fArr5[i5 + i7] = (fArr5[(i5 + i7) + 1] + (fArr2[i7 + 1] * f)) - (fArr3[i7 + 1] * f2);
            }
            fArr5[(i5 + i4) - 1] = (f * fArr2[i4]) - (f2 * fArr3[i4]);
        }
    }

    public static final void a(float[] fArr, int i, float[] fArr2, float[] fArr3, int i2, int i3, int i4, float[] fArr4) {
        for (int i5 = 0; i5 < i3; i5++) {
            fArr3[i2 + i5] = fArr[i + i5] + fArr4[0];
            for (int i6 = 0; i6 < i4 - 1; i6++) {
                fArr4[i6] = fArr4[i6 + 1] - (fArr2[i6 + 1] * fArr3[i2 + i5]);
            }
            fArr4[i4 - 1] = (-fArr2[i4]) * fArr3[i2 + i5];
        }
    }

    public void a(float[] fArr, float[] fArr2, float[] fArr3, int i, int i2, float[] fArr4) {
        for (int i3 = 0; i3 < i / 2; i3++) {
            this.d[i3 * 2] = fArr[((i / 2) - 1) - i3];
        }
        for (int i4 = 0; i4 < i2 - 1; i4 += 2) {
            this.d[i + i4] = fArr4[i4 + 1];
        }
        int i5 = 0;
        while (true) {
            int i6 = i5;
            if (i6 >= i) {
                break;
            }
            float f = 0.0f;
            float f2 = this.d[(i - 4) - i6];
            float f3 = 0.0f;
            float f4 = 0.0f;
            float f5 = 0.0f;
            for (int i7 = 0; i7 < i2; i7 += 4) {
                float f6 = fArr2[i7];
                float f7 = fArr2[i7 + 1];
                float f8 = this.d[((i - 2) + i7) - i6];
                float f9 = f4 + (f6 * f8);
                float f10 = f3 + (f7 * f8);
                float f11 = f5 + (f6 * f2);
                float f12 = f + (f2 * f7);
                float f13 = fArr2[i7 + 2];
                float f14 = fArr2[i7 + 3];
                f2 = this.d[(i + i7) - i6];
                f4 = f9 + (f13 * f2);
                f3 = f10 + (f14 * f2);
                f5 = f11 + (f13 * f8);
                f = f12 + (f14 * f8);
            }
            fArr3[i6] = f4;
            fArr3[i6 + 1] = f3;
            fArr3[i6 + 2] = f5;
            fArr3[i6 + 3] = f;
            i5 = i6 + 4;
        }
        for (int i8 = 0; i8 < i2 - 1; i8 += 2) {
            fArr4[i8 + 1] = this.d[i8];
        }
    }

    public void a(float[] fArr, int i, float[] fArr2, int i2, int i3, int i4, float[] fArr3, float f) {
        float f2 = 0.0f;
        int i5 = i;
        while (i5 < i + i3) {
            float f3 = (fArr[i5] * fArr[i5]) + f2;
            i5++;
            f2 = f3;
        }
        float abs = Math.abs(fArr3[0] + fArr3[1] + fArr3[2] + this.f112b[0] + this.f112b[1] + this.f112b[2]) * 0.5f;
        float f4 = abs > 1.3f ? (1.3f / abs) * f : f;
        if (abs < 0.5f) {
            f4 *= abs * 2.0f;
        }
        float f5 = 1.0f / i3;
        float f6 = 0.0f;
        int i6 = 0;
        while (i6 < i3) {
            f6 += f5;
            fArr2[i2 + i6] = fArr[i] + (f4 * f6 * ((fArr3[0] * fArr[(i - i4) + 1]) + (fArr3[1] * fArr[i - i4]) + (fArr3[2] * fArr[(i - i4) - 1]))) + ((1.0f - f6) * f4 * ((this.f112b[0] * fArr[(i - this.f111a) + 1]) + (this.f112b[1] * fArr[i - this.f111a]) + (this.f112b[2] * fArr[(i - this.f111a) - 1])));
            i6++;
            i++;
        }
        this.f112b[0] = fArr3[0];
        this.f112b[1] = fArr3[1];
        this.f112b[2] = fArr3[2];
        this.f111a = i4;
        float f7 = 0.0f;
        for (int i7 = i2; i7 < i2 + i3; i7++) {
            f7 += fArr2[i7] * fArr2[i7];
        }
        float sqrt = (float) Math.sqrt(f2 / (f7 + 0.1f));
        if (sqrt < 0.5f) {
            sqrt = 0.5f;
        }
        if (sqrt > 1.0f) {
            sqrt = 1.0f;
        }
        for (int i8 = i2; i8 < i2 + i3; i8++) {
            this.c = (0.96f * this.c) + (0.04f * sqrt);
            fArr2[i8] = fArr2[i8] * this.c;
        }
    }
}
