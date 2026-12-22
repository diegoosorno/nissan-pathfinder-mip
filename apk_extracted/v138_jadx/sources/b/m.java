package b;

/* loaded from: classes.dex */
public class m extends k {
    @Override // b.k
    public final int a(float[] fArr, int i, int i2, float f, int i3, float[] fArr2, a aVar, int i4, int i5, float f2) {
        if (f > 0.99f) {
            f = 0.99f;
        }
        for (int i6 = 0; i6 < i3; i6++) {
            fArr[i + i6] = fArr[(i + i6) - i2] * f;
        }
        fArr2[2] = 0.0f;
        fArr2[0] = 0.0f;
        fArr2[1] = f;
        return i2;
    }
}
