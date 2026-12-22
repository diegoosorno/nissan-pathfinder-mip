package com.a.a.c.a;

/* loaded from: classes.dex */
class c implements g {
    c() {
    }

    public int a() {
        return 1;
    }

    @Override // com.a.a.c.a.g
    public void a(h hVar) {
        int a2;
        StringBuilder sb = new StringBuilder();
        while (true) {
            if (!hVar.d()) {
                break;
            }
            char a3 = hVar.a();
            hVar.c++;
            int a4 = a(a3, sb);
            int length = ((sb.length() / 3) * 2) + hVar.b();
            hVar.c(length);
            int i = hVar.e.f156b - length;
            if (!hVar.d()) {
                StringBuilder sb2 = new StringBuilder();
                if (sb.length() % 3 == 2 && (i < 2 || i > 2)) {
                    a4 = a(hVar, sb, sb2, a4);
                }
                while (sb.length() % 3 == 1 && ((a4 <= 3 && i != 1) || a4 > 3)) {
                    a4 = a(hVar, sb, sb2, a4);
                }
            } else if (sb.length() % 3 == 0 && (a2 = j.a(hVar.f151a, hVar.c, a())) != a()) {
                hVar.b(a2);
                break;
            }
        }
        b(hVar, sb);
    }

    private int a(h hVar, StringBuilder sb, StringBuilder sb2, int i) {
        int length = sb.length();
        sb.delete(length - i, length);
        hVar.c--;
        int a2 = a(hVar.a(), sb2);
        hVar.g();
        return a2;
    }

    static void a(h hVar, StringBuilder sb) {
        hVar.a(a(sb, 0));
        sb.delete(0, 3);
    }

    void b(h hVar, StringBuilder sb) {
        int length = (sb.length() / 3) * 2;
        int length2 = sb.length() % 3;
        int b2 = length + hVar.b();
        hVar.c(b2);
        int i = hVar.e.f156b - b2;
        if (length2 == 2) {
            sb.append((char) 0);
            while (sb.length() >= 3) {
                a(hVar, sb);
            }
            if (hVar.d()) {
                hVar.a((char) 254);
            }
        } else if (i == 1 && length2 == 1) {
            while (sb.length() >= 3) {
                a(hVar, sb);
            }
            if (hVar.d()) {
                hVar.a((char) 254);
            }
            hVar.c--;
        } else if (length2 == 0) {
            while (sb.length() >= 3) {
                a(hVar, sb);
            }
            if (i > 0 || hVar.d()) {
                hVar.a((char) 254);
            }
        } else {
            throw new IllegalStateException("Unexpected case. Please report!");
        }
        hVar.b(0);
    }

    int a(char c, StringBuilder sb) {
        if (c == ' ') {
            sb.append((char) 3);
            return 1;
        }
        if (c >= '0' && c <= '9') {
            sb.append((char) ((c - '0') + 4));
            return 1;
        }
        if (c >= 'A' && c <= 'Z') {
            sb.append((char) ((c - 'A') + 14));
            return 1;
        }
        if (c >= 0 && c <= 31) {
            sb.append((char) 0);
            sb.append(c);
            return 2;
        }
        if (c >= '!' && c <= '/') {
            sb.append((char) 1);
            sb.append((char) (c - '!'));
            return 2;
        }
        if (c >= ':' && c <= '@') {
            sb.append((char) 1);
            sb.append((char) ((c - ':') + 15));
            return 2;
        }
        if (c >= '[' && c <= '_') {
            sb.append((char) 1);
            sb.append((char) ((c - '[') + 22));
            return 2;
        }
        if (c >= '`' && c <= 127) {
            sb.append((char) 2);
            sb.append((char) (c - '`'));
            return 2;
        }
        if (c >= 128) {
            sb.append("\u0001\u001e");
            return a((char) (c - 128), sb) + 2;
        }
        throw new IllegalArgumentException("Illegal character: " + c);
    }

    private static String a(CharSequence charSequence, int i) {
        int charAt = (charSequence.charAt(i) * 1600) + (charSequence.charAt(i + 1) * '(') + charSequence.charAt(i + 2) + 1;
        return new String(new char[]{(char) (charAt / 256), (char) (charAt % 256)});
    }
}
