package b;

/* loaded from: classes.dex */
public class q extends b {
    @Override // b.b
    public final void a(float[] fArr, int i, int i2, a aVar) {
        for (int i3 = 0; i3 < i2; i3++) {
            int i4 = i + i3;
            fArr[i4] = fArr[i4] + ((float) (3.0d * (Math.random() - 0.5d)));
        }
    }
}
