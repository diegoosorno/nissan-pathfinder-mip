package b;

/* loaded from: classes.dex */
public class s extends n {
    public static final int[] aj = {4, 36, 112, 192, 352, -1, -1, -1};
    protected int ak;
    protected float al;
    protected float[] am;
    protected float[] an;
    protected float[] ao;
    protected float[] ap;
    protected float[] aq;
    protected float[] ar;

    public void g() {
        this.y = i();
        this.z = 3;
    }

    public void h() {
        this.y = j();
        this.z = 1;
    }

    protected void a(int i, int i2, int i3, int i4, float f) {
        super.a(i, i2, i3, i4);
        this.ak = i * 2;
        this.al = f;
        this.L = 0.002f;
        this.am = new float[this.ak];
        this.an = new float[this.ak];
        this.ao = new float[this.ak];
        this.ap = new float[i];
        this.aq = new float[64];
        this.ar = new float[64];
    }

    protected static x[] i() {
        f fVar = new f();
        v vVar = new v(40, 10, 4, i, 5, 0);
        v vVar2 = new v(40, 8, 5, j, 7, 1);
        x[] xVarArr = new x[8];
        xVarArr[1] = new x(0, 0, 1, 0, fVar, null, null, 0.75f, 0.75f, -1.0f, 36);
        xVarArr[2] = new x(0, 0, 1, 0, fVar, null, vVar, 0.85f, 0.6f, -1.0f, 112);
        xVarArr[3] = new x(0, 0, 1, 0, fVar, null, vVar2, 0.75f, 0.7f, -1.0f, 192);
        xVarArr[4] = new x(0, 0, 1, 1, fVar, null, vVar2, 0.75f, 0.75f, -1.0f, 352);
        return xVarArr;
    }

    protected static x[] j() {
        x[] xVarArr = new x[8];
        xVarArr[1] = new x(0, 0, 1, 0, new f(), null, null, 0.75f, 0.75f, -1.0f, 2);
        return xVarArr;
    }

    @Override // b.n
    public int a() {
        return this.ak;
    }

    @Override // b.n
    public boolean b() {
        return this.ai != 0;
    }

    @Override // b.n
    public float[] d() {
        float[] fArr = new float[this.ak];
        for (int i = 0; i < this.B; i++) {
            fArr[i * 2] = 2.0f * this.R[this.S + i];
        }
        return fArr;
    }

    @Override // b.n
    public float[] e() {
        return d();
    }
}
