package com.a.a.a;

import com.a.a.b.b;
import com.a.a.c;
import com.a.a.g;
import java.nio.charset.Charset;
import java.util.Map;

/* loaded from: classes.dex */
public final class a implements g {

    /* renamed from: a, reason: collision with root package name */
    private static final Charset f128a = Charset.forName("ISO-8859-1");

    @Override // com.a.a.g
    public b a(String str, com.a.a.a aVar, int i, int i2, Map<c, ?> map) {
        String str2 = (String) map.get(c.CHARACTER_SET);
        Number number = (Number) map.get(c.ERROR_CORRECTION);
        return a(str, aVar, str2 == null ? f128a : Charset.forName(str2), number == null ? 33 : number.intValue());
    }

    private static b a(String str, com.a.a.a aVar, Charset charset, int i) {
        if (aVar != com.a.a.a.AZTEC) {
            throw new IllegalArgumentException("Can only encode AZTEC, but got " + aVar);
        }
        return com.a.a.a.a.b.a(str.getBytes(charset), i).a();
    }
}
