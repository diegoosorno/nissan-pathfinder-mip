package com.airbiquity.b.c;

import android.util.Log;
import android.webkit.ConsoleMessage;
import android.webkit.WebChromeClient;

/* loaded from: classes.dex */
public class a extends WebChromeClient {
    @Override // android.webkit.WebChromeClient
    public boolean onConsoleMessage(ConsoleMessage consoleMessage) {
        String sourceId = consoleMessage.sourceId();
        int lineNumber = consoleMessage.lineNumber();
        String message = consoleMessage.message();
        if (sourceId != null) {
            sourceId = sourceId.substring(sourceId.lastIndexOf("/") + 1);
        }
        switch (AnonymousClass1.f238a[consoleMessage.messageLevel().ordinal()]) {
            case 1:
                Log.d("Javascript", sourceId + " - line: " + lineNumber + " -- " + message);
                break;
            case 2:
                Log.e("Javascript", sourceId + " - line: " + lineNumber + " -- " + message);
                break;
            case 3:
                Log.v("Javascript", sourceId + " - line: " + lineNumber + " -- " + message);
                break;
            case 4:
                Log.i("Javascript", sourceId + " - line: " + lineNumber + " -- " + message);
                break;
            case 5:
                Log.w("Javascript", sourceId + " - line: " + lineNumber + " -- " + message);
                break;
        }
        return true;
    }

    /* renamed from: com.airbiquity.b.c.a$1, reason: invalid class name */
    static /* synthetic */ class AnonymousClass1 {

        /* renamed from: a, reason: collision with root package name */
        static final /* synthetic */ int[] f238a = new int[ConsoleMessage.MessageLevel.values().length];

        static {
            try {
                f238a[ConsoleMessage.MessageLevel.DEBUG.ordinal()] = 1;
            } catch (NoSuchFieldError e) {
            }
            try {
                f238a[ConsoleMessage.MessageLevel.ERROR.ordinal()] = 2;
            } catch (NoSuchFieldError e2) {
            }
            try {
                f238a[ConsoleMessage.MessageLevel.LOG.ordinal()] = 3;
            } catch (NoSuchFieldError e3) {
            }
            try {
                f238a[ConsoleMessage.MessageLevel.TIP.ordinal()] = 4;
            } catch (NoSuchFieldError e4) {
            }
            try {
                f238a[ConsoleMessage.MessageLevel.WARNING.ordinal()] = 5;
            } catch (NoSuchFieldError e5) {
            }
        }
    }
}
