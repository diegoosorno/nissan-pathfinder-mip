package b;

import java.io.StreamCorruptedException;
import java.util.Random;

/* loaded from: classes.dex */
public class o extends n implements d {
    protected Random aj = new Random();
    protected w ak = new w();
    protected g al = new g(this.ak);
    protected boolean am = true;
    private float[] an;
    private int ao;
    private int ap;
    private float aq;
    private float[] ar;
    private int as;
    private float at;

    @Override // b.n
    public void a(int i, int i2, int i3, int i4) {
        super.a(i, i2, i3, i4);
        this.x.a();
        this.an = new float[40];
        this.ao = 0;
        this.ap = 40;
        this.aq = 0.0f;
        this.ar = new float[3];
        this.as = 0;
        this.at = 0.0f;
    }

    @Override // b.d
    public int a(a aVar, float[] fArr) {
        int b2;
        int i;
        int i2;
        float f;
        float f2;
        int i3;
        float f3;
        int i4;
        float[] fArr2 = new float[3];
        float f4 = 0.0f;
        if (aVar == null && this.ai != 0) {
            this.z = 0;
        } else {
            if (aVar == null) {
                a(fArr);
                return 0;
            }
            do {
                if (aVar.b(1) != 0) {
                    int b3 = aVar.b(3);
                    int i5 = s.aj[b3];
                    if (i5 < 0) {
                        throw new StreamCorruptedException("Invalid sideband mode encountered (1st sideband): " + b3);
                    }
                    aVar.a(i5 - 4);
                    if (aVar.b(1) != 0) {
                        int b4 = aVar.b(3);
                        int i6 = s.aj[b4];
                        if (i6 < 0) {
                            throw new StreamCorruptedException("Invalid sideband mode encountered. (2nd sideband): " + b4);
                        }
                        aVar.a(i6 - 4);
                        if (aVar.b(1) != 0) {
                            throw new StreamCorruptedException("More than two sideband layers found");
                        }
                    }
                }
                b2 = aVar.b(4);
                if (b2 == 15) {
                    return 1;
                }
                if (b2 == 14) {
                    this.al.a(aVar);
                } else if (b2 == 13) {
                    this.al.b(aVar);
                } else if (b2 > 8) {
                    throw new StreamCorruptedException("Invalid mode encountered: " + b2);
                }
            } while (b2 > 8);
            this.z = b2;
        }
        System.arraycopy(this.P, this.B, this.P, 0, this.G - this.B);
        System.arraycopy(this.R, this.B, this.R, 0, this.G - this.B);
        if (this.y[this.z] == null) {
            e.a(0.93f, this.Y, this.U, 10);
            float f5 = 0.0f;
            for (int i7 = 0; i7 < this.B; i7++) {
                f5 += this.T[i7] * this.T[i7];
            }
            float sqrt = (float) Math.sqrt(f5 / this.B);
            for (int i8 = this.S; i8 < this.S + this.B; i8++) {
                this.R[i8] = 3.0f * sqrt * (this.aj.nextFloat() - 0.5f);
            }
            this.A = 1;
            e.a(this.R, this.S, this.U, this.P, this.Q, this.B, this.F, this.Z);
            fArr[0] = this.P[this.Q] + (this.N * this.O);
            for (int i9 = 1; i9 < this.B; i9++) {
                fArr[i9] = this.P[this.Q + i9] + (this.N * fArr[i9 - 1]);
            }
            this.O = fArr[this.B - 1];
            this.ao = 0;
            return 0;
        }
        this.y[this.z].e.a(this.V, this.F, aVar);
        if (this.ao != 0) {
            float f6 = 0.0f;
            for (int i10 = 0; i10 < this.F; i10++) {
                f6 += Math.abs(this.W[i10] - this.V[i10]);
            }
            float exp = (float) (Math.exp(f6 * (-0.2d)) * 0.6d);
            for (int i11 = 0; i11 < this.F * 2; i11++) {
                float[] fArr3 = this.Z;
                fArr3[i11] = fArr3[i11] * exp;
            }
        }
        if (this.A != 0 || this.ao != 0) {
            for (int i12 = 0; i12 < this.F; i12++) {
                this.W[i12] = this.V[i12];
            }
        }
        if (this.y[this.z].f124a == -1) {
            i = 0;
        } else {
            i = this.H + aVar.b(7);
        }
        if (this.y[this.z].f125b != 0) {
            f4 = 0.066667f * aVar.b(4);
        }
        float exp2 = (float) Math.exp(aVar.b(5) / 3.5d);
        if (this.z == 1) {
            if (aVar.b(4) == 15) {
                this.ai = 1;
            } else {
                this.ai = 0;
            }
        }
        if (this.z > 1) {
            this.ai = 0;
        }
        float f7 = 0.0f;
        float f8 = 0.0f;
        int i13 = 40;
        for (int i14 = 0; i14 < this.D; i14++) {
            int i15 = this.C * i14;
            int i16 = this.Q + i15;
            int i17 = this.S + i15;
            float f9 = (1.0f + i14) / this.D;
            for (int i18 = 0; i18 < this.F; i18++) {
                this.X[i18] = ((1.0f - f9) * this.W[i18]) + (this.V[i18] * f9);
            }
            i.a(this.X, this.F, 0.002f);
            for (int i19 = 0; i19 < this.F; i19++) {
                this.X[i19] = (float) Math.cos(this.X[i19]);
            }
            this.w.a(this.X, this.Y, this.F);
            if (this.am) {
                float f10 = this.y[this.z].h;
                float f11 = this.y[this.z].i;
                e.a(f10, this.Y, this.ab, this.F);
                e.a(f11, this.Y, this.ac, this.F);
                e.a((1.0f - ((1.0f - (0.9f * f10)) / (1.0f - (0.9f * f11)))) / 0.9f, this.Y, this.ad, this.F);
            }
            float f12 = 1.0f;
            this.aa[i14] = 0.0f;
            for (int i20 = 0; i20 <= this.F; i20++) {
                float[] fArr4 = this.aa;
                fArr4[i14] = fArr4[i14] + (this.Y[i20] * f12);
                f12 = -f12;
            }
            for (int i21 = 0; i21 < this.C; i21++) {
                this.R[i17 + i21] = 0.0f;
            }
            if (this.y[this.z].f124a != -1) {
                int i22 = this.y[this.z].f124a;
                if (i22 != 0) {
                    i4 = (i - i22) + 1;
                    if (i4 < this.H) {
                        i4 = this.H;
                    }
                    if (i22 + i > this.I) {
                        int i23 = this.I;
                    }
                } else {
                    i4 = i;
                }
                i2 = i4;
            } else {
                i2 = this.H;
                int i24 = this.I;
            }
            int a2 = this.y[this.z].f.a(this.R, i17, i2, f4, this.C, fArr2, aVar, this.ao, i15, this.aq);
            if (this.ao != 0 && exp2 < this.at) {
                float f13 = exp2 / (this.at + 1.0f);
                for (int i25 = 0; i25 < this.C; i25++) {
                    float[] fArr5 = this.R;
                    int i26 = this.S + i25;
                    fArr5[i26] = fArr5[i26] * f13;
                }
            }
            Math.abs(fArr2[0] + fArr2[1] + fArr2[2]);
            float abs = Math.abs(fArr2[1]);
            if (fArr2[0] > 0.0f) {
                f = abs + fArr2[0];
            } else {
                f = (float) (abs - (0.5d * fArr2[0]));
            }
            if (fArr2[2] > 0.0f) {
                f2 = fArr2[2] + f;
            } else {
                f2 = (float) (f - (0.5d * fArr2[0]));
            }
            float f14 = f7 + f2;
            if (f2 > f8) {
                i3 = a2;
            } else {
                f2 = f8;
                i3 = i13;
            }
            int i27 = i14 * this.C;
            for (int i28 = i27; i28 < this.C + i27; i28++) {
                this.T[i28] = 0.0f;
            }
            if (this.y[this.z].c == 3) {
                f3 = (float) (exp2 * Math.exp(v[aVar.b(3)]));
            } else if (this.y[this.z].c == 1) {
                f3 = (float) (exp2 * Math.exp(u[aVar.b(1)]));
            } else {
                f3 = exp2;
            }
            if (this.y[this.z].g != null) {
                this.y[this.z].g.a(this.T, i27, this.C, aVar);
            }
            for (int i29 = i27; i29 < this.C + i27; i29++) {
                float[] fArr6 = this.T;
                fArr6[i29] = fArr6[i29] * f3;
            }
            if (this.z == 1) {
                for (int i30 = 0; i30 < this.C; i30++) {
                    this.R[i17 + i30] = 0.0f;
                }
                while (this.ah < this.C) {
                    if (this.ah >= 0) {
                        this.R[this.ah + i17] = (float) Math.sqrt(1.0f * i);
                    }
                    this.ah += i;
                }
                this.ah -= this.C;
                float f15 = 0.5f + (2.0f * (f4 - 0.6f));
                if (f15 < 0.0f) {
                    f15 = 0.0f;
                }
                if (f15 > 1.0f) {
                    f15 = 1.0f;
                }
                for (int i31 = 0; i31 < this.C; i31++) {
                    float f16 = this.R[i17 + i31];
                    this.R[i17 + i31] = ((((((0.8f * f15) * this.R[i17 + i31]) * exp2) + (((0.6f * f15) * this.ae) * exp2)) + ((0.5f * f15) * this.T[i27 + i31])) - ((0.5f * f15) * this.af)) + ((1.0f - f15) * this.T[i27 + i31]);
                    this.ae = f16;
                    this.af = this.T[i27 + i31];
                    this.ag = (0.95f * this.ag) + (0.05f * this.R[i17 + i31]);
                    float[] fArr7 = this.R;
                    int i32 = i17 + i31;
                    fArr7[i32] = fArr7[i32] - this.ag;
                }
            } else {
                for (int i33 = 0; i33 < this.C; i33++) {
                    float[] fArr8 = this.R;
                    int i34 = i17 + i33;
                    fArr8[i34] = fArr8[i34] + this.T[i27 + i33];
                }
            }
            if (this.y[this.z].d != 0) {
                for (int i35 = 0; i35 < this.C; i35++) {
                    this.an[i35] = 0.0f;
                }
                this.y[this.z].g.a(this.an, 0, this.C, aVar);
                for (int i36 = 0; i36 < this.C; i36++) {
                    this.an[i36] = (float) (r10[i36] * f3 * 0.45454545454545453d);
                }
                for (int i37 = 0; i37 < this.C; i37++) {
                    float[] fArr9 = this.R;
                    int i38 = i17 + i37;
                    fArr9[i38] = fArr9[i38] + this.an[i37];
                }
            }
            for (int i39 = 0; i39 < this.C; i39++) {
                this.P[i16 + i39] = this.R[i17 + i39];
            }
            if (this.am && this.y[this.z].j > 0.0f) {
                this.x.a(this.R, i17, this.P, i16, this.C, a2, fArr2, this.y[this.z].j);
            }
            if (this.am) {
                e.a(this.P, i16, this.ac, this.ab, this.C, this.F, this.Z, this.F);
                e.a(this.P, i16, this.ad, this.Y, this.C, this.F, this.Z, 0);
            } else {
                for (int i40 = 0; i40 < this.F; i40++) {
                    this.Z[this.F + i40] = 0.0f;
                }
                e.a(this.P, i16, this.Y, this.P, i16, this.C, this.F, this.Z);
            }
            f7 = f14;
            f8 = f2;
            i13 = i3;
        }
        fArr[0] = this.P[this.Q] + (this.N * this.O);
        for (int i41 = 1; i41 < this.B; i41++) {
            fArr[i41] = this.P[this.Q + i41] + (this.N * fArr[i41 - 1]);
        }
        this.O = fArr[this.B - 1];
        for (int i42 = 0; i42 < this.F; i42++) {
            this.W[i42] = this.V[i42];
        }
        this.A = 0;
        this.ao = 0;
        this.ap = i13;
        this.aq = 0.25f * f7;
        float[] fArr10 = this.ar;
        int i43 = this.as;
        this.as = i43 + 1;
        fArr10[i43] = this.aq;
        if (this.as > 2) {
            this.as = 0;
        }
        this.at = exp2;
        return 0;
    }

    public int a(float[] fArr) {
        float f;
        float f2;
        float exp = (float) Math.exp((-0.04d) * this.ao * this.ao);
        float f3 = this.ar[0] < this.ar[1] ? this.ar[1] < this.ar[2] ? this.ar[1] : this.ar[0] < this.ar[2] ? this.ar[2] : this.ar[0] : this.ar[2] < this.ar[1] ? this.ar[1] : this.ar[2] < this.ar[0] ? this.ar[2] : this.ar[0];
        if (f3 < this.aq) {
            this.aq = f3;
        }
        float f4 = this.aq;
        if (f4 > 0.95f) {
            f4 = 0.95f;
        }
        float f5 = f4 * exp;
        System.arraycopy(this.P, this.B, this.P, 0, this.G - this.B);
        System.arraycopy(this.R, this.B, this.R, 0, this.G - this.B);
        int i = 0;
        while (true) {
            int i2 = i;
            if (i2 >= this.D) {
                break;
            }
            int i3 = this.C * i2;
            int i4 = this.Q + i3;
            int i5 = this.S + i3;
            if (this.am) {
                if (this.y[this.z] != null) {
                    f2 = this.y[this.z].h;
                    f = this.y[this.z].i;
                } else {
                    f = 0.7f;
                    f2 = 0.7f;
                }
                e.a(f2, this.Y, this.ab, this.F);
                e.a(f, this.Y, this.ac, this.F);
                e.a((1.0f - ((1.0f - (0.9f * f2)) / (1.0f - (0.9f * f)))) / 0.9f, this.Y, this.ad, this.F);
            }
            float f6 = 0.0f;
            for (int i6 = 0; i6 < this.B; i6++) {
                f6 += this.T[i6] * this.T[i6];
            }
            float sqrt = (float) Math.sqrt(f6 / this.B);
            for (int i7 = 0; i7 < this.C; i7++) {
                this.R[i5 + i7] = (this.R[(i5 + i7) - this.ap] * f5) + (((float) Math.sqrt(1.0f - f5)) * exp * 3.0f * sqrt * (this.aj.nextFloat() - 0.5f));
            }
            for (int i8 = 0; i8 < this.C; i8++) {
                this.P[i4 + i8] = this.R[i5 + i8];
            }
            if (this.am) {
                e.a(this.P, i4, this.ac, this.ab, this.C, this.F, this.Z, this.F);
                e.a(this.P, i4, this.ad, this.Y, this.C, this.F, this.Z, 0);
            } else {
                for (int i9 = 0; i9 < this.F; i9++) {
                    this.Z[this.F + i9] = 0.0f;
                }
                e.a(this.P, i4, this.Y, this.P, i4, this.C, this.F, this.Z);
            }
            i = i2 + 1;
        }
        fArr[0] = this.P[0] + (this.N * this.O);
        for (int i10 = 1; i10 < this.B; i10++) {
            fArr[i10] = this.P[i10] + (this.N * fArr[i10 - 1]);
        }
        this.O = fArr[this.B - 1];
        this.A = 0;
        this.ao++;
        float[] fArr2 = this.ar;
        int i11 = this.as;
        this.as = i11 + 1;
        fArr2[i11] = f5;
        if (this.as > 2) {
            this.as = 0;
            return 0;
        }
        return 0;
    }

    @Override // b.d
    public void a(float[] fArr, int i) {
        this.ak.a(fArr, i);
    }

    @Override // b.d
    public void a(boolean z) {
        this.am = z;
    }
}
