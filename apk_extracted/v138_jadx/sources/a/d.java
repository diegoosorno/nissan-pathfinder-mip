package a;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.Enumeration;
import java.util.Hashtable;
import java.util.StringTokenizer;
import java.util.Vector;

/* loaded from: classes.dex */
public class d implements Cloneable {
    boolean d = true;

    /* renamed from: b, reason: collision with root package name */
    Vector f5b = new Vector();

    /* renamed from: a, reason: collision with root package name */
    Hashtable f4a = new Hashtable();
    Vector c = new Vector();

    public synchronized boolean a(String str) {
        return a(str, true);
    }

    public synchronized boolean a(String str, boolean z) {
        boolean z2 = false;
        synchronized (this) {
            if (this.f5b.size() != 0) {
                String trim = str.trim();
                if (trim.length() != 0) {
                    if (d(trim)) {
                        z2 = true;
                    } else if (e(trim)) {
                        z2 = true;
                    } else {
                        long b2 = b(trim);
                        if (b2 >= 0) {
                            z2 = a(b2);
                        } else if (z) {
                            try {
                                z2 = a(InetAddress.getByName(trim));
                            } catch (UnknownHostException e) {
                            }
                        }
                    }
                }
            }
        }
        return z2;
    }

    public synchronized boolean a(InetAddress inetAddress) {
        boolean z = true;
        synchronized (this) {
            if (!e(inetAddress.getHostName()) && !d(inetAddress.getHostName())) {
                z = a(b(inetAddress));
            }
        }
        return z;
    }

    public synchronized String[] a() {
        String[] strArr;
        int size = this.f5b.size();
        strArr = new String[size];
        for (int i = 0; i < size; i++) {
            strArr[i] = (String) ((Object[]) this.f5b.elementAt(i))[0];
        }
        return strArr;
    }

    public String toString() {
        String[] a2 = a();
        if (a2.length == 0) {
            return "";
        }
        String str = a2[0];
        for (int i = 1; i < a2.length; i++) {
            str = str + "; " + a2[i];
        }
        return str;
    }

    public Object clone() {
        d dVar = new d();
        dVar.f5b = (Vector) this.f5b.clone();
        dVar.c = (Vector) this.c.clone();
        dVar.f4a = (Hashtable) this.f4a.clone();
        return dVar;
    }

    private synchronized boolean a(long j) {
        boolean z;
        Enumeration elements = this.f5b.elements();
        while (true) {
            if (elements.hasMoreElements()) {
                Object[] objArr = (Object[]) elements.nextElement();
                Long l = objArr[2] == null ? null : (Long) objArr[2];
                Long l2 = objArr[3] == null ? null : (Long) objArr[3];
                if (l != null && l.longValue() <= j && l2.longValue() >= j) {
                    z = true;
                    break;
                }
            } else {
                z = false;
                break;
            }
        }
        return z;
    }

    private boolean d(String str) {
        return this.f4a.containsKey(str);
    }

    private boolean e(String str) {
        Enumeration elements = this.c.elements();
        while (elements.hasMoreElements()) {
            if (str.endsWith((String) elements.nextElement())) {
                return true;
            }
        }
        return false;
    }

    static long b(InetAddress inetAddress) {
        long j = 0;
        if (inetAddress.getAddress().length == 4) {
            int i = 0;
            while (i < 4) {
                long j2 = ((r3[i] & 255) << ((3 - i) * 8)) + j;
                i++;
                j = j2;
            }
        }
        return j;
    }

    long b(String str) {
        int[] c;
        long j = 0;
        if (Character.isDigit(str.charAt(0)) && (c = c(str)) != null) {
            for (int i = 0; i < c.length; i++) {
                j += (c[i] >= 0 ? c[i] : 0) << ((3 - i) * 8);
            }
            return j;
        }
        return -1L;
    }

    static int[] c(String str) {
        int[] iArr = {-1, -1, -1, -1};
        int i = 0;
        StringTokenizer stringTokenizer = new StringTokenizer(str, ".");
        if (stringTokenizer.countTokens() > 4) {
            return null;
        }
        while (stringTokenizer.hasMoreTokens()) {
            int i2 = i + 1;
            try {
                iArr[i] = Integer.parseInt(stringTokenizer.nextToken()) & 255;
                i = i2;
            } catch (NumberFormatException e) {
                return null;
            }
        }
        return iArr;
    }
}
