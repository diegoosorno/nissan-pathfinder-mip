package b;

import com.airbiquity.hap.P;

/* loaded from: classes.dex */
public class g {

    /* renamed from: a, reason: collision with root package name */
    private w f113a;

    public g(w wVar) {
        this.f113a = wVar;
    }

    public void a(a aVar) {
        switch (aVar.b(4)) {
            case 0:
                aVar.a(1);
                break;
            case 1:
                aVar.a(1);
                break;
            case 2:
                aVar.a(4);
                break;
            case 3:
                aVar.a(4);
                break;
            case 4:
                aVar.a(4);
                break;
            case 5:
                aVar.a(4);
                break;
            case P.PREF_FILE_MIP_VERSION /* 6 */:
                aVar.a(4);
                break;
            case 7:
                aVar.a(4);
                break;
            case 8:
                aVar.a(8);
                break;
            case 9:
                this.f113a.a(aVar);
                break;
            case 10:
                aVar.a(16);
                break;
            case 11:
                aVar.a(16);
                break;
            case 12:
                aVar.a(32);
                break;
            case 13:
                aVar.a(32);
                break;
            case 14:
                aVar.a(64);
                break;
            case 15:
                aVar.a(64);
                break;
        }
    }

    public void b(a aVar) {
        aVar.a((aVar.b(4) * 8) + 5);
    }
}
