package com.a.a.c.a;

/* loaded from: classes.dex */
final class b implements g {
    b() {
    }

    public int a() {
        return 5;
    }

    @Override // com.a.a.c.a.g
    public void a(h hVar) {
        StringBuilder sb = new StringBuilder();
        sb.append((char) 0);
        while (true) {
            if (!hVar.d()) {
                break;
            }
            sb.append(hVar.a());
            hVar.c++;
            int a2 = j.a(hVar.f151a, hVar.c, a());
            if (a2 != a()) {
                hVar.b(a2);
                break;
            }
        }
        int length = sb.length() - 1;
        int b2 = hVar.b() + length + 1;
        hVar.c(b2);
        boolean z = hVar.e.f156b - b2 > 0;
        if (hVar.d() || z) {
            if (length <= 249) {
                sb.setCharAt(0, (char) length);
            } else if (length > 249 && length <= 1555) {
                sb.setCharAt(0, (char) ((length / 250) + 249));
                sb.insert(1, (char) (length % 250));
            } else {
                throw new IllegalStateException("Message length not in valid ranges: " + length);
            }
        }
        int length2 = sb.length();
        for (int i = 0; i < length2; i++) {
            hVar.a(a(sb.charAt(i), hVar.b() + 1));
        }
    }

    private static char a(char c, int i) {
        int i2 = ((i * 149) % 255) + 1 + c;
        return i2 <= 255 ? (char) i2 : (char) (i2 - 256);
    }
}
