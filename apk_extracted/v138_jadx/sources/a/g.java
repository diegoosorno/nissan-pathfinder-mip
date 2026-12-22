package a;

import java.io.DataInputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.UnknownHostException;

/* loaded from: classes.dex */
class g extends e {
    static final String[] g = {"Request Granted", "Request Rejected or Failed", "Failed request, can't connect to Identd", "Failed request, bad user name"};
    private byte[] h;
    private int i;

    public g(int i) {
        super(i, null, 0);
        this.f = null;
        this.i = 2;
        this.h = new byte[2];
        this.h[0] = 0;
        this.h[1] = (byte) this.d;
    }

    public g(int i, InetAddress inetAddress, int i2) {
        this(0, i, inetAddress, i2, null);
    }

    public g(int i, int i2, InetAddress inetAddress, int i3, String str) {
        super(i2, inetAddress, i3);
        byte[] bArr;
        this.f = str;
        this.f7b = i;
        this.i = str == null ? 8 : str.length() + 9;
        this.h = new byte[this.i];
        this.h[0] = (byte) i;
        this.h[1] = (byte) this.d;
        this.h[2] = (byte) (i3 >> 8);
        this.h[3] = (byte) i3;
        if (inetAddress != null) {
            bArr = inetAddress.getAddress();
        } else {
            bArr = new byte[]{0, 0, 0, 0};
        }
        System.arraycopy(bArr, 0, this.h, 4, 4);
        if (str != null) {
            byte[] bytes = str.getBytes();
            System.arraycopy(bytes, 0, this.h, 8, bytes.length);
            this.h[this.h.length - 1] = 0;
        }
    }

    public g(InputStream inputStream, boolean z) {
        this.h = null;
        a(inputStream, z);
    }

    public void a(InputStream inputStream, boolean z) {
        String str;
        DataInputStream dataInputStream = new DataInputStream(inputStream);
        this.f7b = dataInputStream.readUnsignedByte();
        this.d = dataInputStream.readUnsignedByte();
        if (z && this.d != 90) {
            if (this.d > 90 && this.d < 93) {
                str = g[this.d - 90];
            } else {
                str = "Unknown Reply Code";
            }
            throw new k(this.d, str);
        }
        this.c = dataInputStream.readUnsignedShort();
        byte[] bArr = new byte[4];
        dataInputStream.readFully(bArr);
        this.f6a = a(bArr);
        this.e = this.f6a.getHostName();
        if (!z) {
            byte[] bArr2 = new byte[256];
            int read = inputStream.read();
            int i = 0;
            while (i < bArr2.length && read > 0) {
                bArr2[i] = (byte) read;
                read = inputStream.read();
                i++;
            }
            this.f = new String(bArr2, 0, i);
        }
    }

    @Override // a.e
    public void a(OutputStream outputStream) {
        if (this.h == null) {
            g gVar = new g(this.f7b, this.d, this.f6a, this.c, this.f);
            this.h = gVar.h;
            this.i = gVar.i;
        }
        outputStream.write(this.h);
    }

    static InetAddress a(byte[] bArr) {
        try {
            return InetAddress.getByName(a(bArr, 0));
        } catch (UnknownHostException e) {
            return null;
        }
    }
}
