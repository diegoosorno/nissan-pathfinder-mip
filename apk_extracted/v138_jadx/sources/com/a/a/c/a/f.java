package com.a.a.c.a;

/* loaded from: classes.dex */
final class f implements g {
    f() {
    }

    public int a() {
        return 4;
    }

    @Override // com.a.a.c.a.g
    public void a(h hVar) {
        StringBuilder sb = new StringBuilder();
        while (true) {
            if (!hVar.d()) {
                break;
            }
            a(hVar.a(), sb);
            hVar.c++;
            if (sb.length() >= 4) {
                hVar.a(a(sb, 0));
                sb.delete(0, 4);
                if (j.a(hVar.f151a, hVar.c, a()) != a()) {
                    hVar.b(0);
                    break;
                }
            }
        }
        sb.append((char) 31);
        a(hVar, sb);
    }

    private static void a(h hVar, CharSequence charSequence) {
        try {
            int length = charSequence.length();
            if (length == 0) {
                return;
            }
            if (length == 1) {
                hVar.f();
                int b2 = hVar.e.f156b - hVar.b();
                if (hVar.e() == 0 && b2 <= 2) {
                    return;
                }
            }
            if (length > 4) {
                throw new IllegalStateException("Count must not exceed 4");
            }
            int i = length - 1;
            String a2 = a(charSequence, 0);
            boolean z = (!hVar.d()) && i <= 2;
            if (i <= 2) {
                hVar.c(hVar.b() + i);
                if (hVar.e.f156b - hVar.b() >= 3) {
                    hVar.c(hVar.b() + a2.length());
                    z = false;
                }
            }
            if (z) {
                hVar.g();
                hVar.c -= i;
            } else {
                hVar.a(a2);
            }
        } finally {
            hVar.b(0);
        }
    }

    private static void a(char c, StringBuilder sb) {
        if (c >= ' ' && c <= '?') {
            sb.append(c);
        } else if (c >= '@' && c <= '^') {
            sb.append((char) (c - '@'));
        } else {
            j.c(c);
        }
    }

    private static String a(CharSequence charSequence, int i) {
        int length = charSequence.length() - i;
        if (length == 0) {
            throw new IllegalStateException("StringBuilder must not be empty");
        }
        char charAt = charSequence.charAt(i);
        char charAt2 = length >= 2 ? charSequence.charAt(i + 1) : (char) 0;
        int charAt3 = (length >= 4 ? charSequence.charAt(i + 3) : (char) 0) + ((length >= 3 ? charSequence.charAt(i + 2) : (char) 0) << 6) + (charAt2 << '\f') + (charAt << 18);
        char c = (char) ((charAt3 >> 16) & 255);
        char c2 = (char) ((charAt3 >> 8) & 255);
        char c3 = (char) (charAt3 & 255);
        StringBuilder sb = new StringBuilder(3);
        sb.append(c);
        if (length >= 2) {
            sb.append(c2);
        }
        if (length >= 3) {
            sb.append(c3);
        }
        return sb.toString();
    }
}
