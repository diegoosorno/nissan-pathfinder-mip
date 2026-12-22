package b;

/* loaded from: classes.dex */
public class t extends s implements d {
    protected d as;
    protected w at = new w();
    protected boolean au = true;
    private float[] av;

    @Override // b.s
    public void g() {
        this.as = new o();
        ((o) this.as).f();
        this.as.a(this.au);
        super.g();
        a(160, 40, 8, 640, 0.7f);
    }

    @Override // b.s
    public void h() {
        this.as = new t();
        ((t) this.as).g();
        this.as.a(this.au);
        super.h();
        a(320, 80, 8, 1280, 0.5f);
    }

    @Override // b.s
    public void a(int i, int i2, int i3, int i4, float f) {
        super.a(i, i2, i3, i4, f);
        this.S = 0;
        this.av = new float[i2];
    }

    @Override // b.d
    public int a(a aVar, float[] fArr) {
        int a2 = this.as.a(aVar, this.ap);
        if (a2 == 0) {
            boolean b2 = this.as.b();
            if (aVar == null) {
                a(fArr, b2);
                return 0;
            }
            if (aVar.b() != 0) {
                aVar.b(1);
                this.z = aVar.b(3);
            } else {
                this.z = 0;
            }
            for (int i = 0; i < this.B; i++) {
                this.R[i] = 0.0f;
            }
            if (this.y[this.z] == null) {
                if (b2) {
                    a(fArr, true);
                    return 0;
                }
                for (int i2 = 0; i2 < this.B; i2++) {
                    this.R[i2] = 0.0f;
                }
                this.A = 1;
                e.a(this.R, this.S, this.Y, this.am, 0, this.B, this.F, this.Z);
                this.x.a(this.ap, r, this.an, this.ak, 64, this.aq);
                this.x.a(this.am, s, this.ao, this.ak, 64, this.ar);
                for (int i3 = 0; i3 < this.ak; i3++) {
                    fArr[i3] = 2.0f * (this.an[i3] - this.ao[i3]);
                }
                return 0;
            }
            float[] c = this.as.c();
            float[] d = this.as.d();
            float[] e = this.as.e();
            this.y[this.z].e.a(this.V, this.F, aVar);
            if (this.A != 0) {
                for (int i4 = 0; i4 < this.F; i4++) {
                    this.W[i4] = this.V[i4];
                }
            }
            int i5 = 0;
            while (true) {
                int i6 = i5;
                if (i6 >= this.D) {
                    break;
                }
                int i7 = this.C * i6;
                float f = (1.0f + i6) / this.D;
                for (int i8 = 0; i8 < this.F; i8++) {
                    this.X[i8] = ((1.0f - f) * this.W[i8]) + (this.V[i8] * f);
                }
                i.a(this.X, this.F, 0.05f);
                for (int i9 = 0; i9 < this.F; i9++) {
                    this.X[i9] = (float) Math.cos(this.X[i9]);
                }
                this.w.a(this.X, this.Y, this.F);
                if (this.au) {
                    float f2 = this.y[this.z].h;
                    float f3 = this.y[this.z].i;
                    e.a(f2, this.Y, this.ab, this.F);
                    e.a(f3, this.Y, this.ac, this.F);
                    e.a(f2 - f3, this.Y, this.ad, this.F);
                }
                this.aa[i6] = 0.0f;
                float f4 = 1.0f;
                float f5 = 0.0f;
                for (int i10 = 0; i10 <= this.F; i10++) {
                    f5 += this.Y[i10] * f4;
                    f4 = -f4;
                    float[] fArr2 = this.aa;
                    fArr2[i6] = fArr2[i6] + this.Y[i10];
                }
                float abs = Math.abs((1.0f / (Math.abs(f5) + 0.01f)) + 0.01f) / (Math.abs(1.0f / (Math.abs(c[i6]) + 0.01f)) + 0.01f);
                for (int i11 = i7; i11 < this.C + i7; i11++) {
                    this.R[i11] = 0.0f;
                }
                if (this.y[this.z].g == null) {
                    float exp = ((float) Math.exp((aVar.b(5) - 10.0d) / 8.0d)) / abs;
                    for (int i12 = i7; i12 < this.C + i7; i12++) {
                        this.R[i12] = this.al * exp * e[i12];
                    }
                } else {
                    int b3 = aVar.b(4);
                    float f6 = 0.0f;
                    for (int i13 = i7; i13 < this.C + i7; i13++) {
                        f6 += d[i13] * d[i13];
                    }
                    float sqrt = (((float) Math.sqrt(f6 + 1.0f)) * ((float) Math.exp((0.27027026f * b3) - 2.0f))) / abs;
                    this.y[this.z].g.a(this.R, i7, this.C, aVar);
                    for (int i14 = i7; i14 < this.C + i7; i14++) {
                        float[] fArr3 = this.R;
                        fArr3[i14] = fArr3[i14] * sqrt;
                    }
                    if (this.y[this.z].d != 0) {
                        for (int i15 = 0; i15 < this.C; i15++) {
                            this.av[i15] = 0.0f;
                        }
                        this.y[this.z].g.a(this.av, 0, this.C, aVar);
                        for (int i16 = 0; i16 < this.C; i16++) {
                            float[] fArr4 = this.av;
                            fArr4[i16] = fArr4[i16] * 0.4f * sqrt;
                        }
                        for (int i17 = 0; i17 < this.C; i17++) {
                            float[] fArr5 = this.R;
                            int i18 = i7 + i17;
                            fArr5[i18] = fArr5[i18] + this.av[i17];
                        }
                    }
                }
                for (int i19 = i7; i19 < this.C + i7; i19++) {
                    this.am[i19] = this.R[i19];
                }
                if (this.au) {
                    e.a(this.am, i7, this.ac, this.ab, this.C, this.F, this.Z, this.F);
                    e.a(this.am, i7, this.ad, this.Y, this.C, this.F, this.Z, 0);
                } else {
                    for (int i20 = 0; i20 < this.F; i20++) {
                        this.Z[this.F + i20] = 0.0f;
                    }
                    e.a(this.am, i7, this.Y, this.am, i7, this.C, this.F, this.Z);
                }
                i5 = i6 + 1;
            }
            this.x.a(this.ap, r, this.an, this.ak, 64, this.aq);
            this.x.a(this.am, s, this.ao, this.ak, 64, this.ar);
            for (int i21 = 0; i21 < this.ak; i21++) {
                fArr[i21] = 2.0f * (this.an[i21] - this.ao[i21]);
            }
            for (int i22 = 0; i22 < this.F; i22++) {
                this.W[i22] = this.V[i22];
            }
            this.A = 0;
            return 0;
        }
        return a2;
    }

    public int a(float[] fArr, boolean z) {
        int i;
        float f;
        float f2;
        if (z) {
            int i2 = this.z;
            this.z = 1;
            i = i2;
        } else {
            e.a(0.99f, this.Y, this.Y, this.F);
            i = 0;
        }
        this.A = 1;
        this.ab = new float[this.F + 1];
        this.ac = new float[this.F + 1];
        this.ad = new float[this.F + 1];
        if (this.au) {
            if (this.y[this.z] != null) {
                f2 = this.y[this.z].h;
                f = this.y[this.z].i;
            } else {
                f = 0.7f;
                f2 = 0.7f;
            }
            e.a(f2, this.Y, this.ab, this.F);
            e.a(f, this.Y, this.ac, this.F);
            e.a(f2 - f, this.Y, this.ad, this.F);
        }
        if (!z) {
            for (int i3 = 0; i3 < this.B; i3++) {
                this.R[this.S + i3] = (float) (r2[r3] * 0.9d);
            }
        }
        for (int i4 = 0; i4 < this.B; i4++) {
            this.am[i4] = this.R[this.S + i4];
        }
        if (this.au) {
            e.a(this.am, 0, this.ac, this.ab, this.am, 0, this.B, this.F, this.Z, this.F);
            e.a(this.am, 0, this.ad, this.Y, this.am, 0, this.B, this.F, this.Z, 0);
        } else {
            for (int i5 = 0; i5 < this.F; i5++) {
                this.Z[this.F + i5] = 0.0f;
            }
            e.a(this.am, 0, this.Y, this.am, 0, this.B, this.F, this.Z);
        }
        this.x.a(this.ap, r, this.an, this.ak, 64, this.aq);
        this.x.a(this.am, s, this.ao, this.ak, 64, this.ar);
        for (int i6 = 0; i6 < this.ak; i6++) {
            fArr[i6] = 2.0f * (this.an[i6] - this.ao[i6]);
        }
        if (z) {
            this.z = i;
        }
        return 0;
    }

    @Override // b.d
    public void a(float[] fArr, int i) {
        this.at.a(fArr, i);
    }

    @Override // b.d
    public void a(boolean z) {
        this.au = z;
    }
}
