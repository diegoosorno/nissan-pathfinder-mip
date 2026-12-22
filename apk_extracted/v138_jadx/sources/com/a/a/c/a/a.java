package com.a.a.c.a;

/* loaded from: classes.dex */
final class a implements g {
    a() {
    }

    public int a() {
        return 0;
    }

    @Override // com.a.a.c.a.g
    public void a(h hVar) {
        if (j.a(hVar.f151a, hVar.c) >= 2) {
            hVar.a(a(hVar.f151a.charAt(hVar.c), hVar.f151a.charAt(hVar.c + 1)));
            hVar.c += 2;
            return;
        }
        char a2 = hVar.a();
        int a3 = j.a(hVar.f151a, hVar.c, a());
        if (a3 != a()) {
            switch (a3) {
                case 1:
                    hVar.a((char) 230);
                    hVar.b(1);
                    return;
                case 2:
                    hVar.a((char) 239);
                    hVar.b(2);
                    return;
                case 3:
                    hVar.a((char) 238);
                    hVar.b(3);
                    return;
                case 4:
                    hVar.a((char) 240);
                    hVar.b(4);
                    return;
                case 5:
                    hVar.a((char) 231);
                    hVar.b(5);
                    return;
                default:
                    throw new IllegalStateException("Illegal mode: " + a3);
            }
        }
        if (j.b(a2)) {
            hVar.a((char) 235);
            hVar.a((char) ((a2 - 128) + 1));
            hVar.c++;
        } else {
            hVar.a((char) (a2 + 1));
            hVar.c++;
        }
    }

    private static char a(char c, char c2) {
        if (j.a(c) && j.a(c2)) {
            return (char) (((c - '0') * 10) + (c2 - '0') + 130);
        }
        throw new IllegalArgumentException("not digits: " + c + c2);
    }
}
