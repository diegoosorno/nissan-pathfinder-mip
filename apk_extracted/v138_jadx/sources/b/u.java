package b;

/* loaded from: classes.dex */
public class u {
    private float[] c;
    private short[] d;
    private int e;
    private d g;
    private int h;
    private a f = new a();

    /* renamed from: a, reason: collision with root package name */
    private int f118a = 0;

    /* renamed from: b, reason: collision with root package name */
    private int f119b = 0;

    public boolean a(int i, int i2, int i3, boolean z) {
        switch (i) {
            case 0:
                this.g = new o();
                ((o) this.g).f();
                break;
            case 1:
                this.g = new t();
                ((t) this.g).g();
                break;
            case 2:
                this.g = new t();
                ((t) this.g).h();
                break;
            default:
                return false;
        }
        this.g.a(z);
        this.h = this.g.a();
        this.f118a = i2;
        this.f119b = i3;
        int i4 = i2 * i3;
        this.c = new float[i4 * 2];
        this.d = new short[i4 * 2];
        this.e = 0;
        this.f.a();
        return true;
    }

    public int a(byte[] bArr, int i) {
        if (this.e <= 0) {
            return this.e;
        }
        for (int i2 = 0; i2 < this.e; i2++) {
            int i3 = (i2 << 1) + i;
            bArr[i3] = (byte) (this.d[i2] & 255);
            bArr[i3 + 1] = (byte) ((this.d[i2] >> 8) & 255);
        }
        int i4 = this.e * 2;
        this.e = 0;
        return i4;
    }

    public void a(byte[] bArr, int i, int i2) {
        if (bArr == null) {
            a(true);
        } else {
            this.f.a(bArr, i, i2);
            a(false);
        }
    }

    public void a(boolean z) {
        int i = 0;
        if (z) {
            this.g.a((a) null, this.c);
        } else {
            this.g.a(this.f, this.c);
        }
        if (this.f119b == 2) {
            this.g.a(this.c, this.h);
        }
        for (int i2 = 0; i2 < this.h * this.f119b; i2++) {
            if (this.c[i2] > 32767.0f) {
                this.c[i2] = 32767.0f;
            } else if (this.c[i2] < -32768.0f) {
                this.c[i2] = -32768.0f;
            }
        }
        while (i < this.h * this.f119b) {
            this.d[this.e] = (short) (this.c[i] > 0.0f ? this.c[i] + 0.5d : this.c[i] - 0.5d);
            i++;
            this.e++;
        }
    }
}
