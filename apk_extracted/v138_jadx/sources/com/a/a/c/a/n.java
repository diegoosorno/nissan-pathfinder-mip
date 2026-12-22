package com.a.a.c.a;

/* loaded from: classes.dex */
final class n extends c {
    n() {
    }

    @Override // com.a.a.c.a.c
    public int a() {
        return 3;
    }

    @Override // com.a.a.c.a.c, com.a.a.c.a.g
    public void a(h hVar) {
        StringBuilder sb = new StringBuilder();
        while (true) {
            if (!hVar.d()) {
                break;
            }
            char a2 = hVar.a();
            hVar.c++;
            a(a2, sb);
            if (sb.length() % 3 == 0) {
                a(hVar, sb);
                int a3 = j.a(hVar.f151a, hVar.c, a());
                if (a3 != a()) {
                    hVar.b(a3);
                    break;
                }
            }
        }
        b(hVar, sb);
    }

    @Override // com.a.a.c.a.c
    int a(char c, StringBuilder sb) {
        if (c == '\r') {
            sb.append((char) 0);
        } else if (c == '*') {
            sb.append((char) 1);
        } else if (c == '>') {
            sb.append((char) 2);
        } else if (c == ' ') {
            sb.append((char) 3);
        } else if (c >= '0' && c <= '9') {
            sb.append((char) ((c - '0') + 4));
        } else if (c >= 'A' && c <= 'Z') {
            sb.append((char) ((c - 'A') + 14));
        } else {
            j.c(c);
        }
        return 1;
    }

    @Override // com.a.a.c.a.c
    void b(h hVar, StringBuilder sb) {
        hVar.f();
        int b2 = hVar.e.f156b - hVar.b();
        int length = sb.length();
        if (length == 2) {
            hVar.a((char) 254);
            hVar.c -= 2;
            hVar.b(0);
        } else if (length == 1) {
            hVar.c--;
            if (b2 > 1) {
                hVar.a((char) 254);
            }
            hVar.b(0);
        }
    }
}
