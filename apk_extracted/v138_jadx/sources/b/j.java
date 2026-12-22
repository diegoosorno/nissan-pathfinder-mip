package b;

/* loaded from: classes.dex */
public abstract class j implements c {
    public abstract void a(float[] fArr, int i, a aVar);

    protected j() {
    }

    protected void a(float[] fArr, int[] iArr, a aVar, float f, int i, int i2) {
        int b2 = aVar.b(6);
        for (int i3 = 0; i3 < i; i3++) {
            int i4 = i3 + i2;
            fArr[i4] = fArr[i4] + (iArr[(b2 * i) + i3] * f);
        }
    }
}
