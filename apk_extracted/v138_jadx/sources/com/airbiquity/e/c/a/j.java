package com.airbiquity.e.c.a;

import org.apache.http.Header;

/* loaded from: classes.dex */
public class j {

    protected static class a {

        /* renamed from: a, reason: collision with root package name */
        public final int f289a;

        /* renamed from: b, reason: collision with root package name */
        public final int f290b;

        public a(int i, int i2) {
            this.f289a = i;
            this.f290b = i2;
        }
    }

    /* JADX WARN: Removed duplicated region for block: B:14:0x0063  */
    /* JADX WARN: Removed duplicated region for block: B:18:0x0080  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct add '--show-bad-code' argument
    */
    public static com.airbiquity.e.c.a.r a(byte[] r6, int r7) {
        /*
            r2 = 0
            org.apache.http.params.BasicHttpParams r0 = new org.apache.http.params.BasicHttpParams
            r0.<init>()
            com.airbiquity.e.c.a.t r1 = new com.airbiquity.e.c.a.t
            r1.<init>(r6, r7)
            org.apache.http.impl.io.HttpRequestParser r3 = new org.apache.http.impl.io.HttpRequestParser
            org.apache.http.message.BasicLineParser r4 = org.apache.http.message.BasicLineParser.DEFAULT
            com.airbiquity.e.c.a.q r5 = new com.airbiquity.e.c.a.q
            r5.<init>()
            r3.<init>(r1, r4, r5, r0)
            org.apache.http.HttpMessage r0 = r3.parse()
            org.apache.http.HttpRequest r0 = (org.apache.http.HttpRequest) r0
            boolean r1 = r0 instanceof org.apache.http.HttpEntityEnclosingRequest
            if (r1 == 0) goto L85
            r1 = r0
            org.apache.http.HttpEntityEnclosingRequest r1 = (org.apache.http.HttpEntityEnclosingRequest) r1
            java.lang.String r3 = "Content-Length"
            org.apache.http.Header r3 = r1.getFirstHeader(r3)
            com.airbiquity.e.c.a.j$a r3 = a(r6, r3)
            if (r3 == 0) goto L37
            int r4 = r3.f289a
            int r5 = r3.f290b
            int r4 = r4 + r5
            if (r4 <= r7) goto L38
        L37:
            return r2
        L38:
            org.apache.http.HttpEntity r4 = r1.getEntity()
            if (r4 != 0) goto L73
            int r4 = r3.f290b
            if (r4 <= 0) goto L85
            int r2 = r3.f290b
            byte[] r2 = new byte[r2]
            int r4 = r3.f289a
            r5 = 0
            int r3 = r3.f290b
            java.lang.System.arraycopy(r6, r4, r2, r5, r3)
            org.apache.http.entity.ByteArrayEntity r3 = new org.apache.http.entity.ByteArrayEntity
            r3.<init>(r2)
            r1.setEntity(r3)
            r1 = r2
        L57:
            org.apache.http.RequestLine r3 = r0.getRequestLine()
            java.lang.String r2 = "Content-Type"
            org.apache.http.Header r0 = r0.getFirstHeader(r2)
            if (r0 != 0) goto L80
            java.lang.String r0 = ""
        L65:
            com.airbiquity.e.c.a.r r2 = new com.airbiquity.e.c.a.r
            java.lang.String r4 = r3.getUri()
            java.lang.String r3 = r3.getMethod()
            r2.<init>(r4, r3, r0, r1)
            goto L37
        L73:
            java.io.ByteArrayOutputStream r1 = new java.io.ByteArrayOutputStream
            r1.<init>()
            r4.writeTo(r1)
            byte[] r1 = r1.toByteArray()
            goto L57
        L80:
            java.lang.String r0 = r0.getValue()
            goto L65
        L85:
            r1 = r2
            goto L57
        */
        throw new UnsupportedOperationException("Method not decompiled: com.airbiquity.e.c.a.j.a(byte[], int):com.airbiquity.e.c.a.r");
    }

    protected static a a(byte[] bArr, Header header) {
        int i;
        if (header != null) {
            String value = header.getValue();
            int length = value.length();
            int i2 = 0;
            while (i2 < length && Character.isSpace(value.charAt(i2))) {
                i2++;
            }
            i = Integer.parseInt(value.substring(i2));
        } else {
            i = 0;
        }
        int length2 = bArr.length - 4;
        for (int i3 = 0; i3 < length2; i3++) {
            if (bArr[i3] == 13 && bArr[i3 + 1] == 10 && bArr[i3 + 2] == 13 && bArr[i3 + 3] == 10) {
                int i4 = i3 + 4;
                int length3 = bArr.length - i4;
                if (i > length3) {
                    return null;
                }
                if (i >= length3) {
                    i = length3;
                }
                return new a(i4, i);
            }
        }
        return null;
    }
}
