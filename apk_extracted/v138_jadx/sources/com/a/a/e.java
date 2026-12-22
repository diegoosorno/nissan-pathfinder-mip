package com.a.a;

import com.a.a.d.i;
import com.a.a.d.k;
import com.a.a.d.n;
import com.airbiquity.hap.P;
import java.util.Map;

/* loaded from: classes.dex */
public final class e implements g {

    /* renamed from: com.a.a.e$1, reason: invalid class name */
    static /* synthetic */ class AnonymousClass1 {

        /* renamed from: a, reason: collision with root package name */
        static final /* synthetic */ int[] f174a = new int[a.values().length];

        static {
            try {
                f174a[a.EAN_8.ordinal()] = 1;
            } catch (NoSuchFieldError e) {
            }
            try {
                f174a[a.EAN_13.ordinal()] = 2;
            } catch (NoSuchFieldError e2) {
            }
            try {
                f174a[a.UPC_A.ordinal()] = 3;
            } catch (NoSuchFieldError e3) {
            }
            try {
                f174a[a.QR_CODE.ordinal()] = 4;
            } catch (NoSuchFieldError e4) {
            }
            try {
                f174a[a.CODE_39.ordinal()] = 5;
            } catch (NoSuchFieldError e5) {
            }
            try {
                f174a[a.CODE_128.ordinal()] = 6;
            } catch (NoSuchFieldError e6) {
            }
            try {
                f174a[a.ITF.ordinal()] = 7;
            } catch (NoSuchFieldError e7) {
            }
            try {
                f174a[a.PDF_417.ordinal()] = 8;
            } catch (NoSuchFieldError e8) {
            }
            try {
                f174a[a.CODABAR.ordinal()] = 9;
            } catch (NoSuchFieldError e9) {
            }
            try {
                f174a[a.DATA_MATRIX.ordinal()] = 10;
            } catch (NoSuchFieldError e10) {
            }
            try {
                f174a[a.AZTEC.ordinal()] = 11;
            } catch (NoSuchFieldError e11) {
            }
        }
    }

    @Override // com.a.a.g
    public com.a.a.b.b a(String str, a aVar, int i, int i2, Map<c, ?> map) {
        g aVar2;
        switch (AnonymousClass1.f174a[aVar.ordinal()]) {
            case 1:
                aVar2 = new i();
                break;
            case 2:
                aVar2 = new com.a.a.d.h();
                break;
            case 3:
                aVar2 = new n();
                break;
            case 4:
                aVar2 = new com.a.a.f.a();
                break;
            case 5:
                aVar2 = new com.a.a.d.f();
                break;
            case P.PREF_FILE_MIP_VERSION /* 6 */:
                aVar2 = new com.a.a.d.d();
                break;
            case 7:
                aVar2 = new k();
                break;
            case 8:
                aVar2 = new com.a.a.e.a();
                break;
            case 9:
                aVar2 = new com.a.a.d.b();
                break;
            case 10:
                aVar2 = new com.a.a.c.a();
                break;
            case 11:
                aVar2 = new com.a.a.a.a();
                break;
            default:
                throw new IllegalArgumentException("No encoder available for format " + aVar);
        }
        return aVar2.a(str, aVar, i, i2, map);
    }
}
