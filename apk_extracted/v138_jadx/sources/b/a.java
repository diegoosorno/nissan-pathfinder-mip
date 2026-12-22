package b;

/* loaded from: classes.dex */
public class a {

    /* renamed from: a, reason: collision with root package name */
    private byte[] f107a;

    /* renamed from: b, reason: collision with root package name */
    private int f108b;
    private int c;

    public void a() {
        this.f107a = new byte[1024];
        this.f108b = 0;
        this.c = 0;
    }

    public void a(int i) {
        this.f108b += i >> 3;
        this.c += i & 7;
        if (this.c > 7) {
            this.c -= 8;
            this.f108b++;
        }
    }

    public int b() {
        return ((this.f107a[this.f108b] & 255) >> (7 - this.c)) & 1;
    }

    public void a(byte[] bArr, int i, int i2) {
        for (int i3 = 0; i3 < i2; i3++) {
            this.f107a[i3] = bArr[i + i3];
        }
        this.f108b = 0;
        this.c = 0;
    }

    public int b(int i) {
        int i2 = 0;
        while (i != 0) {
            i2 = (i2 << 1) | (((this.f107a[this.f108b] & 255) >> (7 - this.c)) & 1);
            this.c++;
            if (this.c == 8) {
                this.c = 0;
                this.f108b++;
            }
            i--;
        }
        return i2;
    }
}
