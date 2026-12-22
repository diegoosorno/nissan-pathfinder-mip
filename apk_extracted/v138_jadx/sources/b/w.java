package b;

/* loaded from: classes.dex */
public class w {

    /* renamed from: a, reason: collision with root package name */
    public static final float[] f122a = {0.25f, 0.315f, 0.397f, 0.5f};

    /* renamed from: b, reason: collision with root package name */
    private float f123b = 1.0f;
    private float c = 0.5f;
    private float d = 1.0f;
    private float e = 1.0f;

    public void a(float[] fArr, int i) {
        float f = 0.0f;
        for (int i2 = i - 1; i2 >= 0; i2--) {
            f += fArr[i2] * fArr[i2];
        }
        float f2 = f / this.c;
        float f3 = f2 - ((this.f123b * f2) / (1.0f + this.f123b));
        float sqrt = (float) Math.sqrt(r2 / (f + 0.01f));
        float sqrt2 = (float) Math.sqrt(f3 / (f + 0.01f));
        for (int i3 = i - 1; i3 >= 0; i3--) {
            float f4 = fArr[i3];
            this.d = (this.d * 0.98f) + (0.02f * sqrt);
            this.e = (this.e * 0.98f) + (0.02f * sqrt2);
            fArr[i3 * 2] = this.d * f4;
            fArr[(i3 * 2) + 1] = f4 * this.e;
        }
    }

    public void a(a aVar) {
        float f = 1.0f;
        if (aVar.b(1) != 0) {
            f = -1.0f;
        }
        this.f123b = (float) Math.exp(aVar.b(5) * f * 0.25d);
        this.c = f122a[aVar.b(2)];
    }
}
