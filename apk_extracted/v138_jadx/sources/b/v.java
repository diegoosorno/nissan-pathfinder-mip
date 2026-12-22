package b;

import java.lang.reflect.Array;

/* loaded from: classes.dex */
public class v extends b {

    /* renamed from: a, reason: collision with root package name */
    private int f120a;

    /* renamed from: b, reason: collision with root package name */
    private int f121b;
    private int c;
    private int[] d;
    private int e;
    private int f;
    private int g;
    private int[] h;
    private int[] i;
    private float[] j;
    private float[] k;
    private float[] l;
    private float[] m;
    private float[][] n;
    private float[][] o;
    private int[][] p;
    private int[][] q;

    public v(int i, int i2, int i3, int[] iArr, int i4, int i5) {
        this.f120a = i;
        this.f121b = i2;
        this.c = i3;
        this.d = iArr;
        this.f = i4;
        this.g = i5;
        this.h = new int[i3];
        this.i = new int[i3];
        this.e = 1 << i4;
        this.n = (float[][]) Array.newInstance((Class<?>) Float.TYPE, 10, i);
        this.o = (float[][]) Array.newInstance((Class<?>) Float.TYPE, 10, i);
        this.q = (int[][]) Array.newInstance((Class<?>) Integer.TYPE, 10, i3);
        this.p = (int[][]) Array.newInstance((Class<?>) Integer.TYPE, 10, i3);
        this.j = new float[i];
        this.k = new float[i];
        this.m = new float[i];
        this.l = new float[this.e];
    }

    @Override // b.b
    public final void a(float[] fArr, int i, int i2, a aVar) {
        for (int i3 = 0; i3 < this.c; i3++) {
            if (this.g != 0) {
                this.i[i3] = aVar.b(1);
            } else {
                this.i[i3] = 0;
            }
            this.h[i3] = aVar.b(this.f);
        }
        for (int i4 = 0; i4 < this.c; i4++) {
            float f = 1.0f;
            if (this.i[i4] != 0) {
                f = -1.0f;
            }
            for (int i5 = 0; i5 < this.f121b; i5++) {
                int i6 = (this.f121b * i4) + i + i5;
                fArr[i6] = fArr[i6] + (0.03125f * f * this.d[(this.h[i4] * this.f121b) + i5]);
            }
        }
    }
}
