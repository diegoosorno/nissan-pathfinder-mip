package b;

/* loaded from: classes.dex */
public class f extends j {
    @Override // b.j
    public final void a(float[] fArr, int i, a aVar) {
        for (int i2 = 0; i2 < i; i2++) {
            fArr[i2] = (0.3125f * i2) + 0.75f;
        }
        a(fArr, k, aVar, 0.0039062f, i, 0);
        a(fArr, l, aVar, 0.0019531f, i, 0);
    }
}
