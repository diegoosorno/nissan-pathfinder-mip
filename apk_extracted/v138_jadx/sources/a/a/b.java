package a.a;

import a.e;
import a.n;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.PushbackInputStream;
import java.net.DatagramPacket;
import java.net.Socket;

/* loaded from: classes.dex */
public class b implements a {

    /* renamed from: a, reason: collision with root package name */
    static final byte[] f0a = {5, 0};

    /* renamed from: b, reason: collision with root package name */
    InputStream f1b;
    OutputStream c;

    public b() {
        this.f1b = null;
        this.c = null;
    }

    public b(InputStream inputStream, OutputStream outputStream) {
        this.f1b = inputStream;
        this.c = outputStream;
    }

    @Override // a.a.a
    public a a(Socket socket) {
        PushbackInputStream pushbackInputStream = new PushbackInputStream(socket.getInputStream());
        OutputStream outputStream = socket.getOutputStream();
        int read = pushbackInputStream.read();
        if (read == 5) {
            if (!a(pushbackInputStream, outputStream, 0)) {
                return null;
            }
        } else {
            if (read != 4) {
                return null;
            }
            pushbackInputStream.unread(read);
        }
        return new b(pushbackInputStream, outputStream);
    }

    @Override // a.a.a
    public InputStream a() {
        return this.f1b;
    }

    @Override // a.a.a
    public OutputStream b() {
        return this.c;
    }

    @Override // a.a.a
    public n c() {
        return null;
    }

    @Override // a.a.a
    public boolean a(e eVar) {
        return true;
    }

    @Override // a.a.a
    public boolean a(DatagramPacket datagramPacket, boolean z) {
        return true;
    }

    @Override // a.a.a
    public void d() {
    }

    public static boolean a(InputStream inputStream, OutputStream outputStream, int i) {
        boolean z = true;
        int read = inputStream.read();
        if (read <= 0) {
            return false;
        }
        byte[] bArr = new byte[read];
        byte[] bArr2 = {5, -1};
        int i2 = 0;
        while (i2 < read) {
            i2 += inputStream.read(bArr, i2, read - i2);
        }
        int i3 = 0;
        while (true) {
            if (i3 >= read) {
                z = false;
                break;
            }
            if (bArr[i3] != i) {
                i3++;
            } else {
                bArr2[1] = (byte) i;
                break;
            }
        }
        outputStream.write(bArr2);
        return z;
    }
}
