package b;

/* loaded from: classes.dex */
public class r {

    /* renamed from: a, reason: collision with root package name */
    private static int[] f117a = new int[256];

    static {
        for (int i = 0; i < f117a.length; i++) {
            int i2 = i << 24;
            for (int i3 = 0; i3 < 8; i3++) {
                if ((Integer.MIN_VALUE & i2) != 0) {
                    i2 = (i2 << 1) ^ 79764919;
                } else {
                    i2 <<= 1;
                }
            }
            f117a[i] = i2 & (-1);
        }
    }

    public static int a(int i, byte[] bArr, int i2, int i3) {
        int i4 = i2 + i3;
        while (i2 < i4) {
            i = (i << 8) ^ f117a[((i >>> 24) & 255) ^ (bArr[i2] & 255)];
            i2++;
        }
        return i;
    }
}
