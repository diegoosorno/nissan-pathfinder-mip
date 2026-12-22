package b;

/* loaded from: classes.dex */
public class n implements c {
    public static final int[] t = {5, 43, 119, 160, 220, 300, 364, 492, 79, 1, 1, 1, 1, 1, 1, 1};
    public static final float[] u = {-0.35f, 0.05f};
    public static final float[] v = {-2.79475f, -1.81066f, -1.16985f, -0.848119f, -0.58719f, -0.329818f, -0.063266f, 0.282826f};
    protected int A;
    protected int B;
    protected int C;
    protected int D;
    protected int E;
    protected int F;
    protected int G;
    protected int H;
    protected int I;
    protected float J;
    protected float K;
    protected float L;
    protected float M;
    protected float N;
    protected float O;
    protected float[] P;
    protected int Q;
    protected float[] R;
    protected int S;
    protected float[] T;
    protected float[] U;
    protected float[] V;
    protected float[] W;
    protected float[] X;
    protected float[] Y;
    protected float[] Z;
    protected float[] aa;
    protected float[] ab;
    protected float[] ac;
    protected float[] ad;
    protected float ae;
    protected float af;
    protected float ag;
    protected int ah;
    protected int ai;
    protected i w = new i();
    protected e x = new e();
    protected x[] y;
    protected int z;

    public void f() {
        this.y = g();
        this.z = 5;
        a(160, 40, 10, 640);
    }

    protected void a(int i, int i2, int i3, int i4) {
        this.A = 1;
        this.B = i;
        this.E = (i * 3) / 2;
        this.C = i2;
        this.D = i / i2;
        this.F = i3;
        this.G = i4;
        this.H = 17;
        this.I = 144;
        this.N = 0.0f;
        this.O = 0.0f;
        this.J = 0.9f;
        this.K = 0.6f;
        this.L = 0.01f;
        this.M = 1.0001f;
        this.P = new float[i4];
        this.Q = i4 - this.E;
        this.R = new float[i4];
        this.S = i4 - this.E;
        this.T = new float[i];
        this.U = new float[i3 + 1];
        this.V = new float[i3];
        this.W = new float[i3];
        this.X = new float[i3];
        this.Y = new float[i3 + 1];
        this.Z = new float[i3 * 5];
        this.aa = new float[this.D];
        this.ab = new float[i3 + 1];
        this.ac = new float[i3 + 1];
        this.ad = new float[i3 + 1];
        this.ag = 0.0f;
        this.af = 0.0f;
        this.ae = 0.0f;
        this.ah = 0;
        this.ai = 0;
    }

    private static x[] g() {
        l lVar = new l(g, 7, 7);
        l lVar2 = new l(h, 5, 0);
        l lVar3 = new l(h, 5, 7);
        l lVar4 = new l(h, 5, 7);
        m mVar = new m();
        q qVar = new q();
        v vVar = new v(40, 10, 4, f110b, 4, 0);
        v vVar2 = new v(40, 10, 4, c, 5, 0);
        v vVar3 = new v(40, 5, 8, e, 6, 0);
        v vVar4 = new v(40, 8, 5, f, 7, 0);
        v vVar5 = new v(40, 5, 8, d, 8, 0);
        v vVar6 = new v(40, 20, 2, f109a, 5, 0);
        p pVar = new p();
        h hVar = new h();
        x[] xVarArr = new x[16];
        xVarArr[1] = new x(0, 1, 0, 0, hVar, mVar, qVar, 0.7f, 0.7f, -1.0f, 43);
        xVarArr[2] = new x(0, 0, 0, 0, hVar, lVar2, vVar, 0.7f, 0.5f, 0.55f, 119);
        xVarArr[3] = new x(-1, 0, 1, 0, hVar, lVar3, vVar2, 0.7f, 0.55f, 0.45f, 160);
        xVarArr[4] = new x(-1, 0, 1, 0, hVar, lVar4, vVar4, 0.7f, 0.63f, 0.35f, 220);
        xVarArr[5] = new x(-1, 0, 3, 0, pVar, lVar, vVar3, 0.7f, 0.65f, 0.25f, 300);
        xVarArr[6] = new x(-1, 0, 3, 0, pVar, lVar, vVar5, 0.68f, 0.65f, 0.1f, 364);
        xVarArr[7] = new x(-1, 0, 3, 1, pVar, lVar, vVar3, 0.65f, 0.65f, -1.0f, 492);
        xVarArr[8] = new x(0, 1, 0, 0, hVar, mVar, vVar6, 0.7f, 0.5f, 0.65f, 79);
        return xVarArr;
    }

    public int a() {
        return this.B;
    }

    public boolean b() {
        return this.ai != 0;
    }

    public float[] c() {
        return this.aa;
    }

    public float[] d() {
        float[] fArr = new float[this.B];
        System.arraycopy(this.R, this.S, fArr, 0, this.B);
        return fArr;
    }

    public float[] e() {
        return this.T;
    }
}
