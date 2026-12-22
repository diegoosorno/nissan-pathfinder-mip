package com.airbiquity.g;

/* loaded from: classes.dex */
public class d {

    /* renamed from: a, reason: collision with root package name */
    public static final byte[] f354a = {83, 101, 53, 82, 55, 22, -89, -32, -16, 61, 101, -60, 33, 21, -25, 77, -67, 86, 62, 69, -63, 31, -10, 57, -6, 95, 80, -24, 70, 56, -118, -85, -26, 62, -93, 30, 96, -121, 38, 120, 98, 98, -48, -93, -44, -32, 26, -116, 29, -120, -117, 70, 13, 52, -23, 36, -105, -92, -25, 124};

    /* renamed from: b, reason: collision with root package name */
    public static final byte[] f355b = {48, 45, 93, 7, 84, 66, -15, -72, -69, 71};
    public static final byte[] c = {52, -15, 117, 66, -105, 31, -17, 19, 107, 50, -96, 44, -68, 118, -85, 50, 101, -40, 37};
    public static final byte[] d = {125, -60, -7, -125, 105, -19, 82, 5};
    public static final byte[] e = {-33, 74, 62, 41, 82, -98, -55, -79, -89, 106, -27, 83, -70, -25, 48, 64, 4, -126, 16, -58, -16, -41};
    public static final byte[] f = {50, 32, 123, 34, 86, 67, -19, -74, -65, 122};
    public static final byte[] g = {92, -116, 108, 81, -83, 63, -28, 3, 15, 46, -93, 88, -102, 99, -76, 10, 10, -127, 36, 11, -23, -102, -65, 107, -7, 78, 1, -47, 86, 25, 44, 82, -88, -44, -73, -72, 88, -43, 80, -64, -35};
    public static final byte[] h = {1, 70, 78, -65, 116, -10};
    public static final byte[] i = {-34, -41};
    public static final byte[] j = {48, 32};
    public static final byte[] k = {93, 25, 120, 80, -23, -118, -90, 80, 63, -76, 123, 64, -67, 125, -17, 17, 82, 9, -105, 115, -92, 74, -85, 8, 52, -96, 34, 112, -19, -98, -85, 68, -57, 43, 53, -45, 78, 74, 52, 82, -106, -21, -73, -115, 35, -6, 120, -30};
    public static final byte[] l = {-51, 119, 105, 113, -111, 103, -50};
    public static final byte[] m = {-34, -41};

    public static String a(String str) {
        if (str.toString().indexOf("nissanmip-mipgw.viaaq.com") != -1 || str.toString().indexOf("-mipb2c.viaaq.com") != -1 || str.toString().indexOf("nissanmip-mipgw-pre2.viaaq.net") != -1 || str.toString().indexOf("-mipb2c-pre2.viaaq.net") != -1 || str.toString().indexOf("-mipb2c-pre.viaaq.net") != -1 || str.toString().indexOf("nissanmip-mipgw-pre.viaaq.net") != -1 || str.toString().indexOf("cn-mipb2c.viaaq.cn") != -1 || str.toString().indexOf("cn-mipb2c-pre.viaaq.cn") != -1 || str.toString().indexOf("nissanmip-mipgw.viaaq.cn") != -1 || str.toString().indexOf("nissanmip-mipgw-cn-pre.viaaq.cn") != -1) {
            return "viaaq.com.bks";
        }
        if (str.toString().indexOf("-mipb2c-test2.labviaaq.com") == -1 && str.toString().indexOf("-mipb2c.viaaq.eu") == -1 && str.toString().indexOf("nissanmip-mipgw.viaaq.eu") == -1 && str.toString().indexOf("-mipb2c-pre.viaaq.eu") == -1) {
            return "viaaq.com.root.bks";
        }
        return "viaaq.eu.bks";
    }

    public static boolean b(String str) {
        return !str.equalsIgnoreCase("viaaq.com.root.bks");
    }
}
