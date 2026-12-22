package com.airbiquity.e.c.a;

import org.apache.http.HttpRequest;
import org.apache.http.HttpRequestFactory;
import org.apache.http.MethodNotSupportedException;
import org.apache.http.RequestLine;
import org.apache.http.message.BasicHttpEntityEnclosingRequest;
import org.apache.http.message.BasicHttpRequest;

/* loaded from: classes.dex */
public class q implements HttpRequestFactory {

    /* renamed from: a, reason: collision with root package name */
    private static final String[] f293a = {"GET"};

    /* renamed from: b, reason: collision with root package name */
    private static final String[] f294b = {"POST", "PUT"};
    private static final String[] c = {"HEAD", "OPTIONS", "DELETE", "TRACE", "CONNECT"};

    private static boolean a(String[] strArr, String str) {
        for (String str2 : strArr) {
            if (str2.equalsIgnoreCase(str)) {
                return true;
            }
        }
        return false;
    }

    @Override // org.apache.http.HttpRequestFactory
    public HttpRequest newHttpRequest(RequestLine requestLine) {
        if (requestLine == null) {
            throw new IllegalArgumentException("Request line may not be null");
        }
        String method = requestLine.getMethod();
        if (a(f293a, method)) {
            return new BasicHttpRequest(requestLine);
        }
        if (a(f294b, method)) {
            return new BasicHttpEntityEnclosingRequest(requestLine);
        }
        if (a(c, method)) {
            return new BasicHttpRequest(requestLine);
        }
        throw new MethodNotSupportedException(method + " method not supported");
    }

    @Override // org.apache.http.HttpRequestFactory
    public HttpRequest newHttpRequest(String str, String str2) {
        if (a(f293a, str)) {
            return new BasicHttpRequest(str, str2);
        }
        if (a(f294b, str)) {
            return new BasicHttpEntityEnclosingRequest(str, str2);
        }
        if (a(c, str)) {
            return new BasicHttpRequest(str, str2);
        }
        throw new MethodNotSupportedException(str + " method not supported");
    }
}
